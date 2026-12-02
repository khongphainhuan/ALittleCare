package com.nhuanmai.alittlecare.ui.screens

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.CheckInRepository
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private const val TAG = "HistoryViewModel"

// Lịch sử chỉ xét trong 1 năm gần nhất (khớp với số ngày CheckInRepository tải về)
private const val HISTORY_DAYS = 365L

// Trạng thái màn Lịch sử
data class HistoryUiState(
    val isLoading: Boolean = true,                    // đang tải → skeleton
    val checkedInDates: Set<LocalDate>? = null,       // null khi chưa tải xong hoặc lỗi
    val month: YearMonth = YearMonth.now(),           // tháng đang xem
    val accountCreatedDate: LocalDate? = null,        // ngày tạo tài khoản (đăng nhập lần đầu)
    @StringRes val errorMessageRes: Int? = null,
) {
    // Ngày bắt đầu dùng app: ngày tạo tài khoản, hoặc ngày check-in đầu tiên nếu sớm hơn.
    // Từ ngày này trở đi, ngày nào không check-in là bỏ lỡ (kể cả khi chưa check-in lần nào).
    // Không lùi quá 1 năm vì app chỉ tải check-in của 1 năm gần nhất.
    // null nếu chưa biết (chưa tải xong).
    val firstDate: LocalDate?
        get() {
            val start = listOfNotNull(accountCreatedDate, checkedInDates?.minOrNull()).minOrNull() ?: return null
            return maxOf(start, LocalDate.now().minusDays(HISTORY_DAYS))
        }

    // Chỉ lùi được đến tháng bắt đầu dùng app, không tiến quá tháng hiện tại
    val canGoPrevious: Boolean get() = firstDate?.let { month > YearMonth.from(it) } ?: false
    val canGoNext: Boolean get() = month < YearMonth.now()
}

class HistoryViewModel : ViewModel() {

    private val checkInRepository = CheckInRepository()
    private val authRepository = AuthRepository()

    var uiState by mutableStateOf(HistoryUiState())
        private set

    init {
        loadHistory()
    }

    // Tải các ngày đã xác nhận (khi mở màn và khi bấm "Thử lại")
    fun loadHistory() {
        uiState = uiState.copy(isLoading = true, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                uiState.copy(
                    isLoading = false,
                    checkedInDates = checkInRepository.getCheckedInDates(),
                    accountCreatedDate = accountCreatedDate(),
                )
            } catch (e: Exception) {
                Log.e(TAG, "Không tải được lịch sử", e)
                uiState.copy(isLoading = false, errorMessageRes = R.string.history_error_load)
            }
        }
    }

    // Ngày tạo tài khoản theo giờ trên máy; Firebase lưu dạng mili giây.
    // metadata có thể null (hiếm), khi đó chỉ dựa vào ngày check-in đầu tiên.
    private fun accountCreatedDate(): LocalDate? =
        authRepository.currentUser?.metadata?.creationTimestamp?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        }

    fun previousMonth() {
        if (uiState.canGoPrevious) uiState = uiState.copy(month = uiState.month.minusMonths(1))
    }

    fun nextMonth() {
        if (uiState.canGoNext) uiState = uiState.copy(month = uiState.month.plusMonths(1))
    }
}
