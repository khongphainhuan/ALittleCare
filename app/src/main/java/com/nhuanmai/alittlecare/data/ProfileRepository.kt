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

// Nhà cung cấp đăng nhập Google trong Firebase Auth
private const val GOOGLE_PROVIDER_ID = "google.com"

// Nơi duy nhất đọc/ghi hồ sơ (tên, ảnh đại diện).
// users/{uid} → { name, photo }   người thân đã kết nối cũng đọc được (Firestore Rules)
class ProfileRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun currentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")

    // Hồ sơ của mình. Chưa đổi tên trong app thì dùng tên tài khoản Google.
    suspend fun getMyProfile(): Profile {
        val user = currentUser()
        val snapshot = firestore.collection("users").document(user.uid).get().await()
        return Profile(
            name = snapshot.getString(FIELD_NAME)?.takeIf { it.isNotBlank() } ?: (user.displayName ?: ""),
            email = user.email ?: "",
            photo = snapshot.getString(FIELD_PHOTO),
        )
    }

    // Đổi tên: lưu cả vào Firebase Auth (Trang chủ, widget đọc từ đây) và Firestore (người thân đọc từ đây)
    suspend fun updateName(name: String) {
        val user = currentUser()
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
        firestore.collection("users").document(user.uid)
            .set(mapOf(FIELD_NAME to name), SetOptions.merge())
            .await()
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
        fun photoOf(snapshot: DocumentSnapshot): String? = snapshot.getString(FIELD_PHOTO)

        // Ô đổi tên tối đa 30 ký tự
        const val NAME_MAX_LENGTH = 30
    }
}
