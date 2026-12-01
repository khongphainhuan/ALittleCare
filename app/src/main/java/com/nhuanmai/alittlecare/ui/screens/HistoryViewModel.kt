package com.nhuanmai.alittlecare.ui.screens

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.CheckInRepository
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private const val TAG = "HistoryViewModel"

// Trạng thái màn Lịch sử
data class HistoryUiState(
    val isLoading: Boolean = true,                    // đang tải → skeleton
    val checkedInDates: Set<LocalDate>? = null,       // null khi chưa tải xong hoặc lỗi
    val month: YearMonth = YearMonth.now(),           // tháng đang xem
    @StringRes val errorMessageRes: Int? = null,
) {
    // Ngày xác nhận đầu tiên (trong 1 năm gần nhất); null nếu chưa xác nhận lần nào
    val firstDate: LocalDate? get() = checkedInDates?.minOrNull()

    // Chỉ lùi được đến tháng có lần xác nhận đầu tiên, không tiến quá tháng hiện tại
    val canGoPrevious: Boolean get() = firstDate?.let { month > YearMonth.from(it) } ?: false
    val canGoNext: Boolean get() = month < YearMonth.now()
}

class HistoryViewModel : ViewModel() {

    private val checkInRepository = CheckInRepository()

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
                uiState.copy(isLoading = false, checkedInDates = checkInRepository.getCheckedInDates())
            } catch (e: Exception) {
                Log.e(TAG, "Không tải được lịch sử", e)
                uiState.copy(isLoading = false, errorMessageRes = R.string.history_error_load)
            }
        }
    }

    fun previousMonth() {
        if (uiState.canGoPrevious) uiState = uiState.copy(month = uiState.month.minusMonths(1))
    }

    fun nextMonth() {
        if (uiState.canGoNext) uiState = uiState.copy(month = uiState.month.plusMonths(1))
    }
}
