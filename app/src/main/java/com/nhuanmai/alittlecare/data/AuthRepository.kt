package com.nhuanmai.alittlecare.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.nhuanmai.alittlecare.R
import kotlinx.coroutines.tasks.await
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.exceptions.ClearCredentialException

// Người dùng chọn một tài khoản Google khác với tài khoản đang đăng nhập (lúc xác nhận lại)
class WrongGoogleAccountException : Exception("Chọn nhầm tài khoản Google")

// Nơi duy nhất trong app làm việc với Firebase Authentication và Google.
class AuthRepository {

    private val auth = FirebaseAuth.getInstance()

    // Người dùng đang đăng nhập, hoặc null nếu chưa đăng nhập.
    // Firebase tự nhớ phiên đăng nhập, mở lại app vẫn còn.
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    // Đăng nhập bằng Google. Lỗi (người dùng huỷ, mất mạng...) được ném ra để ViewModel xử lý.
    suspend fun signInWithGoogle(context: Context): FirebaseUser {
        // Bước 1: mở hộp chọn tài khoản Google, nhận ID token
        val googleCredential = pickGoogleAccount(context)
        val idToken = googleCredential.idToken

        // Bước 2: đưa ID token cho Firebase để đăng nhập vào app
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(firebaseCredential).await()
        val user = result.user ?: throw IllegalStateException("Firebase không trả về người dùng")

        // Bước 3: lần đầu vào app thì lấy sẵn Họ và Tên từ tài khoản Google.
        // Lỗi ở bước này (mất mạng...) không chặn đăng nhập: người dùng vẫn tự đặt tên ở Hồ sơ được.
        try {
            ProfileRepository().saveGoogleNameIfFirstTime(
                googleFamilyName = googleCredential.familyName,
                googleGivenName = googleCredential.givenName,
            )
        } catch (e: Exception) {
            Log.w("AuthRepository", "Không lưu được họ tên từ Google", e)
        }
        return user
    }

    // Xác nhận lại danh tính trước việc quan trọng (xoá tài khoản).
    // Firebase chỉ cho xoá tài khoản khi vừa đăng nhập gần đây, nên mở lại hộp chọn tài khoản Google.
    // Người dùng huỷ hộp chọn → GetCredentialCancellationException; chọn tài khoản khác → WrongGoogleAccountException.
    suspend fun reauthenticate(context: Context) {
        val user = auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")
        val googleCredential = pickGoogleAccount(context)
        // id của thông tin Google chính là email; khác email đang đăng nhập = chọn nhầm tài khoản
        if (!googleCredential.id.equals(user.email, ignoreCase = true)) throw WrongGoogleAccountException()
        user.reauthenticate(GoogleAuthProvider.getCredential(googleCredential.idToken, null)).await()
    }

    // Mở hộp chọn tài khoản Google của Android (Credential Manager), trả về thông tin của tài khoản đã chọn
    private suspend fun pickGoogleAccount(context: Context): GoogleIdTokenCredential {
        val googleOption = GetSignInWithGoogleOption
            .Builder(context.getString(R.string.default_web_client_id))
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()
        val credential = CredentialManager.create(context)
            .getCredential(context, request)
            .credential

        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Không nhận được thông tin đăng nhập Google")
        }
        return GoogleIdTokenCredential.createFrom(credential.data)
    }

    // Đăng xuất khỏi Firebase và xoá lựa chọn tài khoản Google đã nhớ,
    // để lần sau bấm "Tiếp tục với Google" được chọn lại tài khoản.
    suspend fun signOut(context: Context) {
        auth.signOut()
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            // Firebase đã đăng xuất xong; lỗi xoá bộ nhớ tạm này không ảnh hưởng người dùng
            Log.w("AuthRepository", "Không xoá được trạng thái đăng nhập Google", e)
        }
    }
}