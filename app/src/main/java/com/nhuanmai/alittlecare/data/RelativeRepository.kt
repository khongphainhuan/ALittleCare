package com.nhuanmai.alittlecare.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.model.InviteCode
import com.nhuanmai.alittlecare.model.InviteOwner
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date

private const val TAG = "RelativeRepository"

// Mã mời có hiệu lực 7 ngày
private const val INVITE_VALID_DAYS = 7L

// Mã ngẫu nhiên trùng mã có sẵn thì thử lại, tối đa 3 lần
private const val MAX_CREATE_ATTEMPTS = 3

// Tên trường trong Firestore, đặt một chỗ để không gõ sai
private const val FIELD_OWNER_UID = "ownerUid"
private const val FIELD_OWNER_NAME = "ownerName"
private const val FIELD_OWNER_PHOTO = "ownerPhoto"
private const val FIELD_PHOTO = "photo"
private const val FIELD_EXPIRES_AT = "expiresAt"
private const val FIELD_INVITE_CODE = "inviteCode"
private const val FIELD_INVITE_EXPIRES_AT = "inviteExpiresAt"
private const val FIELD_NAME = "name"
private const val FIELD_LABEL = "label"
private const val FIELD_STATUS = "status"
private const val FIELD_CREATED_AT = "createdAt"

// Nơi duy nhất trong app làm việc với dữ liệu người thân trên Firestore.
// inviteCodes/{mã}               → { ownerUid, ownerName, expiresAt }   ai biết mã thì đọc được
// users/{uid}                    → { inviteCode, inviteExpiresAt }      mã đang dùng của mình
// users/{uid}/connections/{khác} → { name, label, status, inviteCode, createdAt }
//
// Mỗi kết nối có 2 bản, mỗi người giữ một bản trong chỗ của mình (giống Locket):
//   B gửi lời mời cho A:  users/B/connections/A = "sent",  users/A/connections/B = "received"
//   A đồng ý:             cả hai bản chuyển thành "accepted" → hai người theo dõi nhau
//   Từ chối / huỷ lời mời / huỷ theo dõi: xoá cả hai bản
class RelativeRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val checkInRepository = CheckInRepository()
    private val random = SecureRandom() // ngẫu nhiên khó đoán, hợp cho mã bảo mật

    private fun currentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")

    private fun userDoc(uid: String): DocumentReference =
        firestore.collection("users").document(uid)

    private fun connectionsOf(uid: String): CollectionReference =
        userDoc(uid).collection("connections")

    // ───────────── Mã mời ─────────────

    // Lấy mã mời của mình: còn hạn thì dùng lại, hết hạn hoặc chưa có thì tạo mã mới.
    suspend fun getOrCreateInviteCode(): InviteCode {
        val user = currentUser()
        val myDoc = userDoc(user.uid)

        // Bước 1: còn mã cũ chưa hết hạn thì dùng lại, để mã đã gửi cho người thân vẫn đúng
        val mySnapshot = myDoc.get().await()
        // Tên và ảnh hiện tại của mình, lưu kèm mã mời để người nhập mã thấy ngay mình là ai
        // (lúc đó hai người chưa theo dõi nhau nên họ chưa được đọc hồ sơ của mình)
        val myName = ProfileRepository.nameOf(mySnapshot) ?: (user.displayName ?: "")
        val myPhoto = ProfileRepository.photoOf(mySnapshot)
        val savedCode = mySnapshot.getString(FIELD_INVITE_CODE)
        val savedExpiresAt = mySnapshot.getTimestamp(FIELD_INVITE_EXPIRES_AT)?.toDate()?.toInstant()
        if (savedCode != null && savedExpiresAt != null && savedExpiresAt.isAfter(Instant.now())) {
            refreshInviteOwner(savedCode, myName, myPhoto)
            return InviteCode(code = savedCode, expiresAt = savedExpiresAt)
        }

        // Bước 2: tạo mã mới, kiểm tra chưa ai dùng rồi mới lưu
        val expiresAt = Instant.now().plus(INVITE_VALID_DAYS, ChronoUnit.DAYS)
        val expiresAtTimestamp = Timestamp(Date.from(expiresAt))
        repeat(MAX_CREATE_ATTEMPTS) {
            val code = randomCode()
            val codeDoc = firestore.collection("inviteCodes").document(code)
            if (!codeDoc.get().await().exists()) {
                // Ghi 2 chỗ trong một lần (batch): hoặc cả hai cùng thành công, hoặc không chỗ nào
                firestore.batch()
                    .set(
                        codeDoc,
                        mapOf(
                            FIELD_OWNER_UID to user.uid,
                            FIELD_OWNER_NAME to myName,
                            FIELD_OWNER_PHOTO to myPhoto,
                            FIELD_EXPIRES_AT to expiresAtTimestamp,
                        ),
                    )
                    .set(
                        myDoc,
                        mapOf(
                            FIELD_INVITE_CODE to code,
                            FIELD_INVITE_EXPIRES_AT to expiresAtTimestamp,
                        ),
                        SetOptions.merge(), // chỉ ghi 2 trường này, giữ nguyên các trường khác
                    )
                    .commit()
                    .await()
                return InviteCode(code = code, expiresAt = expiresAt)
            }
        }
        throw IllegalStateException("Không tạo được mã mời sau $MAX_CREATE_ATTEMPTS lần thử")
    }

    // Dùng lại mã cũ: cập nhật tên và ảnh mới nhất lên mã (đổi ảnh sau khi tạo mã thì người nhập mã vẫn thấy ảnh mới).
    // Lỗi (mất mạng, Rules cũ chưa cho sửa) thì bỏ qua: mã vẫn dùng được, chỉ là tên/ảnh có thể cũ.
    private suspend fun refreshInviteOwner(code: String, name: String, photo: String?) {
        try {
            firestore.collection("inviteCodes").document(code)
                .set(mapOf(FIELD_OWNER_NAME to name, FIELD_OWNER_PHOTO to photo), SetOptions.merge())
                .await()
        } catch (e: Exception) {
            Log.w(TAG, "Không cập nhật được tên/ảnh trên mã mời", e)
        }
    }

    // Tra mã mời. Trả về null nếu mã không tồn tại hoặc đã hết hạn.
    suspend fun findInviteOwner(code: String): InviteOwner? {
        val snapshot = firestore.collection("inviteCodes").document(code).get().await()
        val ownerUid = snapshot.getString(FIELD_OWNER_UID) ?: return null // không có mã này
        val expiresAt = snapshot.getTimestamp(FIELD_EXPIRES_AT)?.toDate()?.toInstant() ?: return null
        if (!expiresAt.isAfter(Instant.now())) return null // mã đã hết hạn
        return InviteOwner(
            uid = ownerUid,
            name = snapshot.getString(FIELD_OWNER_NAME) ?: "",
            photo = snapshot.getString(FIELD_OWNER_PHOTO),
        )
    }

    // Mã này có phải của chính mình không (không cho tự theo dõi mình)
    fun isMe(uid: String): Boolean = auth.currentUser?.uid == uid

    // ───────────── Lời mời và danh sách người thân ─────────────

    // Gửi lời mời theo dõi cho chủ mã.
    // Trả về false nếu hai người đã có kết nối (đã gửi, đang chờ, hoặc đã theo dõi nhau).
    // Firestore Rules kiểm tra trên máy chủ: bản "received" chỉ ghi được khi kèm mã mời đúng và còn hạn.
    suspend fun sendRequest(code: String, owner: InviteOwner, label: String?): Boolean {
        val me = currentUser()
        val myCopy = connectionsOf(me.uid).document(owner.uid)
        if (myCopy.get().await().exists()) return false
        // Tên mình đã đổi trong app (màn Hồ sơ) thì dùng tên đó, chưa đổi thì dùng tên Google
        val myProfile = userDoc(me.uid).get().await()
        val myName = ProfileRepository.nameOf(myProfile) ?: (me.displayName ?: "")
        // Ảnh lưu kèm lời mời để hai bên thấy nhau ngay khi đang chờ (chưa được đọc hồ sơ của nhau)
        val myPhoto = ProfileRepository.photoOf(myProfile)

        val theirCopy = connectionsOf(owner.uid).document(me.uid)
        firestore.batch()
            .set(
                myCopy,
                mapOf(
                    FIELD_NAME to owner.name,
                    FIELD_PHOTO to owner.photo,
                    FIELD_STATUS to ConnectionStatus.SENT.firestoreValue,
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                ),
            )
            .set(
                theirCopy,
                mapOf(
                    FIELD_NAME to myName,
                    FIELD_PHOTO to myPhoto,
                    FIELD_LABEL to label, // null nếu để trống
                    FIELD_STATUS to ConnectionStatus.RECEIVED.firestoreValue,
                    FIELD_INVITE_CODE to code,
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                ),
            )
            .commit()
            .await()
        return true
    }

    // Đồng ý lời mời: chuyển cả hai bản sang "accepted"
    suspend fun accept(otherUid: String) {
        val myUid = currentUser().uid
        val accepted = mapOf(FIELD_STATUS to ConnectionStatus.ACCEPTED.firestoreValue)
        firestore.batch()
            .update(connectionsOf(myUid).document(otherUid), accepted)
            .update(connectionsOf(otherUid).document(myUid), accepted)
            .commit()
            .await()
    }

    // Từ chối lời mời, huỷ lời mời đã gửi, hoặc huỷ theo dõi: xoá cả hai bản
    suspend fun remove(otherUid: String) {
        val myUid = currentUser().uid
        firestore.batch()
            .delete(connectionsOf(myUid).document(otherUid))
            .delete(connectionsOf(otherUid).document(myUid))
            .commit()
            .await()
    }

    // Tất cả kết nối của mình, xếp theo tên. Người đã theo dõi nhau thì đọc thêm hồ sơ (tên mới, ảnh)
    // và lần xác nhận gần nhất. Đọc cùng lúc bằng async để không phải chờ lần lượt từng người.
    suspend fun getConnections(): List<Connection> = coroutineScope {
        val documents = connectionsOf(currentUser().uid).get().await().documents
        documents
            .mapNotNull { document ->
                // Bỏ qua tài liệu có trạng thái lạ (dữ liệu hỏng)
                val status = ConnectionStatus.fromFirestore(document.getString(FIELD_STATUS)) ?: return@mapNotNull null
                val storedName = document.getString(FIELD_NAME) ?: ""
                val label = document.getString(FIELD_LABEL)?.takeIf { it.isNotBlank() }
                async {
                    if (status == ConnectionStatus.ACCEPTED) {
                        val profile = userDoc(document.id).get().await()
                        Connection(
                            uid = document.id,
                            name = ProfileRepository.nameOf(profile) ?: storedName,
                            label = label,
                            photo = ProfileRepository.photoOf(profile),
                            status = status,
                            lastCheckIn = checkInRepository.getLastCheckIn(document.id),
                            phone = ProfileRepository.phoneOf(profile),
                            givenName = ProfileRepository.givenNameOf(profile),
                        )
                    } else {
                        // Chưa đồng ý thì chưa được đọc hồ sơ của nhau, dùng tên và ảnh lưu lúc gửi lời mời
                        Connection(
                            uid = document.id,
                            name = storedName,
                            label = label,
                            photo = document.getString(FIELD_PHOTO),
                            status = status,
                            lastCheckIn = null,
                        )
                    }
                }
            }
            .awaitAll()
            .sortedBy { it.name.lowercase() }
    }

    // Số người đã theo dõi nhau (thẻ ở Trang chủ)
    suspend fun countConnected(): Int =
        connectionsOf(currentUser().uid)
            .whereEqualTo(FIELD_STATUS, ConnectionStatus.ACCEPTED.firestoreValue)
            .get()
            .await()
            .size()

    // Theo dõi số lời mời đang chờ mình, cập nhật ngay khi có lời mời mới (huy hiệu trên tab Người thân).
    // Trả về đăng ký để bên gọi huỷ khi không cần nữa (đăng xuất, đóng app).
    fun listenReceivedCount(onChange: (Int) -> Unit): ListenerRegistration =
        connectionsOf(currentUser().uid)
            .whereEqualTo(FIELD_STATUS, ConnectionStatus.RECEIVED.firestoreValue)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Không theo dõi được lời mời", error)
                    return@addSnapshotListener
                }
                onChange(snapshot?.size() ?: 0)
            }

    // Ghép 6 ký tự ngẫu nhiên trong INVITE_ALPHABET
    private fun randomCode(): String =
        (1..INVITE_CODE_LENGTH)
            .map { INVITE_ALPHABET[random.nextInt(INVITE_ALPHABET.length)] }
            .joinToString("")

    companion object {
        // Mã mời gồm 6 ký tự (màn Nhập mã cũng dùng để kiểm tra độ dài)
        const val INVITE_CODE_LENGTH = 6

        // Bỏ các ký tự dễ đọc nhầm: số 0 và chữ O, số 1 và chữ I, L
        const val INVITE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

        // Ô "Bạn là gì của người này?" tối đa 20 ký tự
        const val LABEL_MAX_LENGTH = 20
    }
}
