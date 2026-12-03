package com.nhuanmai.alittlecare.ui.screens

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.alert.MissedCheckInWorker
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.nhuanmai.alittlecare.data.AccountRepository
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.WrongGoogleAccountException
import com.nhuanmai.alittlecare.data.ProfileRepository
import com.nhuanmai.alittlecare.model.Profile
import com.nhuanmai.alittlecare.reminder.ReminderScheduler
import com.nhuanmai.alittlecare.reminder.ReminderSettings
import com.nhuanmai.alittlecare.reminder.ReminderType
import com.nhuanmai.alittlecare.widget.CheckInWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.time.LocalTime

private const val TAG = "AccountViewModel"

// Các bước hỏi lại trước khi xoá tài khoản
enum class DeleteStep {
    NONE,    // không hiện hộp thoại nào
    WARNING, // hộp thoại 1: cảnh báo sẽ mất những gì
    CONFIRM, // hộp thoại 2: "Bạn chắc chắn chứ?"
}

class AccountViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val profileRepository = ProfileRepository()
    private val accountRepository = AccountRepository()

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

    // Giờ nhắc đang dùng của từng loại (sáng, tối); đọc lại mỗi lần mở tab
    var reminderTimes by mutableStateOf(ReminderType.entries.associateWith { it.defaultTime })
        private set

    // Lỗi khi chọn giờ không hợp lệ; null = không có lỗi
    @get:StringRes
    var reminderErrorRes by mutableStateOf<Int?>(null)
        private set

    fun loadReminderTimes(context: Context) {
        reminderTimes = ReminderType.entries.associateWith { ReminderSettings.timeOf(context, it) }
    }

    // Người dùng chọn giờ mới cho một lần nhắc: kiểm tra, lưu, lên lịch lại thông báo
    fun setReminderTime(context: Context, type: ReminderType, time: LocalTime) {
        val newTimes = reminderTimes + (type to time)
        val morning = newTimes[ReminderType.MORNING] ?: ReminderType.MORNING.defaultTime
        val evening = newTimes[ReminderType.EVENING] ?: ReminderType.EVENING.defaultTime
        // Nhắc tối là mốc "sắp hết ngày" nên phải muộn hơn nhắc sáng, nếu không hai lần nhắc lẫn lộn
        if (!morning.isBefore(evening)) {
            reminderErrorRes = R.string.account_reminder_error_order
            return
        }
        reminderErrorRes = null
        ReminderSettings.setTime(context, type, time)
        ReminderScheduler.schedule(context, type) // thông báo sẽ đến theo giờ mới từ lần tới
        reminderTimes = newTimes
        // Giờ tối đổi thì mốc widget chuyển đỏ cũng đổi, vẽ lại widget cho khớp
        if (type == ReminderType.EVENING) {
            viewModelScope.launch { CheckInWidget().updateAll(context) }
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
            finishSignOut(context)
        }
    }

    // Dọn dẹp trên máy rồi báo ra ngoài để quay về màn Đăng nhập (dùng chung cho Đăng xuất và Xoá tài khoản)
    private suspend fun finishSignOut(context: Context) {
        ReminderScheduler.cancelAll(context) // không nhắc nữa
        MissedCheckInWorker.cancel(context)  // và không kiểm tra người thân nữa
        authRepository.signOut(context)
        CheckInWidget().updateAll(context)   // widget chuyển sang "Đăng nhập để bắt đầu"
        isSignedOut = true
    }

    // ───── Xoá tài khoản ─────

    var deleteStep by mutableStateOf(DeleteStep.NONE) // đang ở hộp thoại hỏi lại nào
        private set
    var isDeleting by mutableStateOf(false)         // đang xoá → hộp thoại chờ, không bấm gì được
        private set
    @get:StringRes
    var deleteErrorRes by mutableStateOf<Int?>(null)
        private set

    // Bấm nút đỏ "Xoá tài khoản" → hộp thoại cảnh báo
    fun openDeleteDialog() {
        deleteErrorRes = null
        deleteStep = DeleteStep.WARNING
    }

    // Bấm "Xoá" ở hộp thoại cảnh báo → hỏi lại lần nữa cho chắc
    fun askDeleteConfirmation() {
        deleteStep = DeleteStep.CONFIRM
    }

    // Bấm "Huỷ"/"Không" hoặc chạm ra ngoài ở bất kỳ hộp thoại nào → thôi, không xoá
    fun closeDeleteDialog() {
        deleteStep = DeleteStep.NONE
    }

    // Bước 1: chọn lại tài khoản Google (Firebase yêu cầu); huỷ ở đây thì chưa có gì bị xoá.
    // Bước 2: xoá dữ liệu và tài khoản. Bước 3: dọn dẹp như đăng xuất.
    fun deleteAccount(context: Context) {
        if (isDeleting) return
        deleteStep = DeleteStep.NONE
        deleteErrorRes = null
        viewModelScope.launch {
            try {
                authRepository.reauthenticate(context)
                isDeleting = true
                accountRepository.deleteAccount()
                finishSignOut(context)
            } catch (e: GetCredentialCancellationException) {
                // Người dùng tự đóng hộp chọn tài khoản: coi như đổi ý, không báo lỗi
            } catch (e: WrongGoogleAccountException) {
                deleteErrorRes = R.string.account_delete_error_wrong_account
            } catch (e: Exception) {
                Log.e(TAG, "Không xoá được tài khoản", e)
                deleteErrorRes = R.string.account_delete_error
            } finally {
                isDeleting = false
            }
        }
    }
}
