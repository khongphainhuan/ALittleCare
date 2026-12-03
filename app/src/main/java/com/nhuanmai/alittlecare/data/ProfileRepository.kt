package com.nhuanmai.alittlecare.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nhuanmai.alittlecare.model.Profile
import kotlinx.coroutines.tasks.await

// Tên trường trong tài liệu users/{uid}
private const val FIELD_NAME = "name"
private const val FIELD_PHOTO = "photo"
private const val FIELD_PHONE = "phone"
private const val FIELD_FAMILY_NAME = "familyName" // họ, không bắt buộc
private const val FIELD_GIVEN_NAME = "givenName"   // tên

// Số điện thoại hợp lệ: có thể bắt đầu bằng +, sau đó 8–15 chữ số (đã bỏ khoảng trắng, dấu chấm, gạch)
private val PHONE_PATTERN = Regex("^\\+?[0-9]{8,15}$")
private val PHONE_SEPARATORS = Regex("[\\s.\\-()]")

// Nhà cung cấp đăng nhập Google trong Firebase Auth
private const val GOOGLE_PROVIDER_ID = "google.com"

// Nơi duy nhất đọc/ghi hồ sơ (tên, ảnh đại diện, số điện thoại).
// users/{uid} → { name, familyName, givenName, photo, phone }
// name = "họ + tên" ghép sẵn, để mọi chỗ cũ (danh sách, chat, mã mời) vẫn đọc như trước.   người thân đã kết nối cũng đọc được (Firestore Rules)
class ProfileRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun currentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")

    // Hồ sơ của mình. Chưa đổi tên trong app thì dùng tên tài khoản Google.
    suspend fun getMyProfile(): Profile {
        val user = currentUser()
        val snapshot = firestore.collection("users").document(user.uid).get().await()
        val name = snapshot.getString(FIELD_NAME)?.takeIf { it.isNotBlank() } ?: (user.displayName ?: "")
        val savedGiven = givenNameOf(snapshot)
        // Tài khoản cũ chưa tách họ/tên: tạm tách theo kiểu Việt (chữ cuối là tên), người dùng sửa lại được
        val (family, given) = if (savedGiven != null) {
            snapshot.getString(FIELD_FAMILY_NAME)?.takeIf { it.isNotBlank() } to savedGiven
        } else {
            splitVietnameseName(name)
        }
        return Profile(
            name = name,
            email = user.email ?: "",
            photo = snapshot.getString(FIELD_PHOTO),
            phone = snapshot.getString(FIELD_PHONE),
            familyName = family,
            givenName = given,
        )
    }

    // Lưu số điện thoại (đã chuẩn hoá); null = xoá số
    suspend fun updatePhone(phone: String?) {
        val user = currentUser()
        firestore.collection("users").document(user.uid)
            .set(mapOf(FIELD_PHONE to (phone ?: FieldValue.delete())), SetOptions.merge())
            .await()
    }

    // Đổi họ tên: lưu họ, tên riêng và bản ghép "họ tên".
    // Bản ghép lưu cả vào Firebase Auth (Trang chủ đọc từ đây) và Firestore (người thân đọc từ đây).
    // Trả về tên đầy đủ đã ghép.
    suspend fun updateName(familyName: String?, givenName: String): String {
        val user = currentUser()
        val fullName = fullNameOf(familyName, givenName)
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(fullName).build()).await()
        firestore.collection("users").document(user.uid)
            .set(
                mapOf(
                    FIELD_NAME to fullName,
                    FIELD_GIVEN_NAME to givenName,
                    FIELD_FAMILY_NAME to (familyName ?: FieldValue.delete()), // để trống họ = xoá
                ),
                SetOptions.merge(),
            )
            .await()
        return fullName
    }

    // Ngay sau khi đăng nhập Google: lần đầu (chưa có tên nào trong app) thì lấy họ và tên từ tài khoản Google.
    // Đã có tên rồi (người dùng tự đổi, hoặc đăng nhập lại) thì giữ nguyên, không ghi đè.
    suspend fun saveGoogleNameIfFirstTime(googleFamilyName: String?, googleGivenName: String?) {
        val given = googleGivenName?.trim()?.takeIf { it.isNotEmpty() } ?: return // Google không có tên → bỏ qua
        val family = googleFamilyName?.trim()?.takeIf { it.isNotEmpty() }
        val snapshot = firestore.collection("users").document(currentUser().uid).get().await()
        if (nameOf(snapshot) != null || givenNameOf(snapshot) != null) return
        updateName(family, given)
    }

    // Lưu ảnh đại diện (chuỗi Base64 đã nén); null = xoá ảnh, quay về chữ cái đầu
    suspend fun updatePhoto(photo: String?) {
        val user = currentUser()
        firestore.collection("users").document(user.uid)
            .set(mapOf(FIELD_PHOTO to (photo ?: FieldValue.delete())), SetOptions.merge())
            .await()
    }

    // Link ảnh đại diện của tài khoản Google (null nếu tài khoản không có ảnh)
    fun googlePhotoUrl(): String? {
        val user = auth.currentUser ?: return null
        val googleInfo = user.providerData.firstOrNull { it.providerId == GOOGLE_PROVIDER_ID }
        return (googleInfo?.photoUrl ?: user.photoUrl)?.toString()
    }

    companion object {
        // Tên và ảnh của người khác, đọc từ tài liệu users/{uid} của họ
        fun nameOf(snapshot: DocumentSnapshot): String? = snapshot.getString(FIELD_NAME)?.takeIf { it.isNotBlank() }
        fun givenNameOf(snapshot: DocumentSnapshot): String? = snapshot.getString(FIELD_GIVEN_NAME)?.takeIf { it.isNotBlank() }
        fun photoOf(snapshot: DocumentSnapshot): String? = snapshot.getString(FIELD_PHOTO)
        fun phoneOf(snapshot: DocumentSnapshot): String? = snapshot.getString(FIELD_PHONE)?.takeIf { it.isNotBlank() }

        // Bỏ khoảng trắng, dấu chấm, gạch ngang, ngoặc: "090 123.4567" → "0901234567".
        // Trả về null nếu không phải số điện thoại hợp lệ.
        fun normalizePhone(input: String): String? =
            input.replace(PHONE_SEPARATORS, "").takeIf { PHONE_PATTERN.matches(it) }

        // Ô nhập số điện thoại tối đa 20 ký tự (tính cả khoảng trắng)
        const val PHONE_INPUT_MAX_LENGTH = 20

        // Ghép theo thứ tự Việt Nam: họ trước, tên sau. Không có họ thì chỉ còn tên.
        fun fullNameOf(familyName: String?, givenName: String): String =
            listOfNotNull(familyName?.takeIf { it.isNotBlank() }, givenName).joinToString(" ")

        // "Mai Thành Nhuận" → ("Mai Thành", "Nhuận"); "Nhuận" → (null, "Nhuận")
        fun splitVietnameseName(fullName: String): Pair<String?, String> {
            val words = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.size <= 1) return null to (words.firstOrNull() ?: "")
            return words.dropLast(1).joinToString(" ") to words.last()
        }

        // Mỗi ô (họ, tên) tối đa 30 ký tự
        const val NAME_MAX_LENGTH = 30
    }
}
