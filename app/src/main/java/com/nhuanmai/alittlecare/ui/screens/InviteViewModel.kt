package com.nhuanmai.alittlecare.ui.screens

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.InviteCode
import kotlinx.coroutines.launch

private const val TAG = "InviteViewModel"

// Trạng thái màn Mời người thân
data class InviteUiState(
    val isLoading: Boolean = true,            // đang lấy/tạo mã → hiện skeleton
    val inviteCode: InviteCode? = null,       // null khi chưa có mã (đang tải hoặc lỗi)
    @StringRes val errorMessageRes: Int? = null,
)

class InviteViewModel : ViewModel() {

    private val relativeRepository = RelativeRepository()

    var uiState by mutableStateOf(InviteUiState())
        private set

    init {
        loadInviteCode()
    }

    // Lấy mã mời (gọi khi mở màn và khi bấm "Thử lại")
    fun loadInviteCode() {
        uiState = InviteUiState(isLoading = true)
        viewModelScope.launch {
            uiState = try {
                InviteUiState(isLoading = false, inviteCode = relativeRepository.getOrCreateInviteCode())
            } catch (e: Exception) {
                Log.e(TAG, "Không lấy được mã mời", e)
                InviteUiState(isLoading = false, errorMessageRes = R.string.invite_error_load)
            }
        }
    }
}
