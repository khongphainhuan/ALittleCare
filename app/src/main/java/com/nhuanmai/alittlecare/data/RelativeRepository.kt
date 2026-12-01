package com.nhuanmai.alittlecare.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nhuanmai.alittlecare.model.InviteCode
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date

// Mã mời gồm 6 ký tự, có hiệu lực 7 ngày
private const val INVITE_CODE_LENGTH = 6
private const val INVITE_VALID_DAYS = 7L

// Bỏ các ký tự dễ đọc nhầm: số 0 và chữ O, số 1 và chữ I, L
private const val INVITE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

// Mã ngẫu nhiên trùng mã có sẵn thì thử lại, tối đa 3 lần
private const val MAX_CREATE_ATTEMPTS = 3

// Tên trường trong Firestore, đặt một chỗ để không gõ sai
private const val FIELD_OWNER_UID = "ownerUid"
private const val FIELD_OWNER_NAME = "ownerName"
private const val FIELD_EXPIRES_AT = "expiresAt"
private const val FIELD_INVITE_CODE = "inviteCode"
private const val FIELD_INVITE_EXPIRES_AT = "inviteExpiresAt"

// Nơi duy nhất trong app làm việc với dữ liệu người thân trên Firestore.
// inviteCodes/{mã}  → { ownerUid, ownerName, expiresAt }   ai biết mã thì đọc được
// users/{uid}       → { inviteCode, inviteExpiresAt }      mã đang dùng của mình
class RelativeRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val random = SecureRandom() // ngẫu nhiên khó đoán, hợp cho mã bảo mật

    private fun currentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")

    // Lấy mã mời của mình: còn hạn thì dùng lại, hết hạn hoặc chưa có thì tạo mã mới.
    suspend fun getOrCreateInviteCode(): InviteCode {
        val user = currentUser()
        val userDoc = firestore.collection("users").document(user.uid)

        // Bước 1: còn mã cũ chưa hết hạn thì dùng lại, để mã đã gửi cho người thân vẫn đúng
        val userSnapshot = userDoc.get().await()
        val savedCode = userSnapshot.getString(FIELD_INVITE_CODE)
        val savedExpiresAt = userSnapshot.getTimestamp(FIELD_INVITE_EXPIRES_AT)?.toDate()?.toInstant()
        if (savedCode != null && savedExpiresAt != null && savedExpiresAt.isAfter(Instant.now())) {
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
                            FIELD_OWNER_NAME to (user.displayName ?: ""),
                            FIELD_EXPIRES_AT to expiresAtTimestamp,
                        ),
                    )
                    .set(
                        userDoc,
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

    // Ghép 6 ký tự ngẫu nhiên trong INVITE_ALPHABET
    private fun randomCode(): String =
        (1..INVITE_CODE_LENGTH)
            .map { INVITE_ALPHABET[random.nextInt(INVITE_ALPHABET.length)] }
            .joinToString("")
}
