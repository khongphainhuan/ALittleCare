package com.nhuanmai.alittlecare.ui.screens

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.alert.MissedCheckInWorker
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.ProfileRepository
import com.nhuanmai.alittlecare.model.Profile
import com.nhuanmai.alittlecare.reminder.ReminderScheduler
import com.nhuanmai.alittlecare.widget.CheckInWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch

private const val TAG = "AccountViewModel"

class AccountViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val profileRepository = ProfileRepository()

    // Hồ sơ hiện ở thẻ trên cùng. Lúc đầu lấy tạm từ tài khoản Google (không cần chờ mạng),
    // tải xong thì thay bằng tên đã đổi và ảnh đại diện trong app.
    var profile by mutableStateOf(
        Profile(
            name = authRepository.currentUser?.displayName ?: "",
            email = authRepository.currentUser?.email ?: "",
            photo = null,
        ),
    )
        private set

    // Gọi mỗi lần mở tab Cài đặt, để thấy ngay tên/ảnh vừa đổi ở màn Hồ sơ
    fun loadProfile() {
        viewModelScope.launch {
            try {
                profile = profileRepository.getMyProfile()
            } catch (e: Exception) {
                // Lỗi thì giữ thông tin tạm từ tài khoản Google, không cần báo người dùng
                Log.w(TAG, "Không tải được hồ sơ", e)
            }
        }
    }

    var isSigningOut by mutableStateOf(false)
        private set
    var isSignedOut by mutableStateOf(false)
        private set

    fun signOut(context: Context) {
        if (isSigningOut) return
        isSigningOut = true
        viewModelScope.launch {
            ReminderScheduler.cancelAll(context) // đăng xuất thì không nhắc nữa
            MissedCheckInWorker.cancel(context)  // và không kiểm tra người thân nữa
            authRepository.signOut(context)
            CheckInWidget().updateAll(context)   // widget chuyển sang "Đăng nhập để bắt đầu"
            isSignedOut = true
        }
    }
}
