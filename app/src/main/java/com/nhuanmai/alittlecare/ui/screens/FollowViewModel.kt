package com.nhuanmai.alittlecare.ui.screens

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AnalyticsLogger
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.InviteOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val TAG = "FollowViewModel"

// Trạng thái màn Nhập mã mời
data class FollowUiState(
    val code: String = "",                     // mã đang gõ, đã viết hoa và lọc ký tự lạ
    val isLookingUp: Boolean = false,           // đang tra mã → skeleton ở thẻ chủ mã
    val owner: InviteOwner? = null,             // null khi chưa tra xong hoặc mã sai
    val label: String = "",                     // "Bạn là gì của người này?", được để trống
    val isSubmitting: Boolean = false,          // đang gửi "Bắt đầu theo dõi"
    @StringRes val errorMessageRes: Int? = null,
    val isDone: Boolean = false,                // gửi lời mời xong → quay lại tab Người thân
) {
    // Chỉ cần mã đúng là gửi được lời mời; ô quan hệ không bắt buộc
    val canSubmit: Boolean get() = owner != null
}

class FollowViewModel : ViewModel() {

    private val relativeRepository = RelativeRepository()
    private var lookupJob: Job? = null

    var uiState by mutableStateOf(FollowUiState())
        private set

    // Người dùng gõ mã: viết hoa, bỏ ký tự không có trong bảng mã, tối đa 6 ký tự.
    // Đủ 6 ký tự thì tự tra mã, không cần bấm nút.
    fun onCodeChange(input: String) {
        val code = input
            .uppercase()
            .filter { it in RelativeRepository.INVITE_ALPHABET }
            .take(RelativeRepository.INVITE_CODE_LENGTH)
        if (code == uiState.code) return

        lookupJob?.cancel() // đang tra mã cũ thì bỏ
        uiState = uiState.copy(code = code, owner = null, isLookingUp = false, errorMessageRes = null)
        if (code.length == RelativeRepository.INVITE_CODE_LENGTH) lookUp(code)
    }

    // Người dùng gõ ô quan hệ: giới hạn độ dài, không cho xuống dòng
    fun onLabelChange(input: String) {
        uiState = uiState.copy(label = input.replace("\n", "").take(RelativeRepository.LABEL_MAX_LENGTH))
    }

    private fun lookUp(code: String) {
        uiState = uiState.copy(isLookingUp = true)
        lookupJob = viewModelScope.launch {
            uiState = try {
                val owner = relativeRepository.findInviteOwner(code)
                when {
                    owner == null -> uiState.copy(isLookingUp = false, errorMessageRes = R.string.follow_error_invalid)
                    relativeRepository.isMe(owner.uid) ->
                        uiState.copy(isLookingUp = false, errorMessageRes = R.string.follow_error_own_code)
                    else -> uiState.copy(isLookingUp = false, owner = owner)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Không tra được mã mời", e)
                uiState.copy(isLookingUp = false, errorMessageRes = R.string.follow_error_network)
            }
        }
    }

    // Bấm "Gửi lời mời"
    fun sendRequest() {
        val owner = uiState.owner ?: return
        if (uiState.isSubmitting) return
        val label = uiState.label.trim().ifEmpty { null } // để trống thì không lưu nhãn

        uiState = uiState.copy(isSubmitting = true, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                val isSent = relativeRepository.sendRequest(code = uiState.code, owner = owner, label = label)
                if (isSent) {
                    AnalyticsLogger.logFollowRequestSent(hasLabel = label != null)
                    uiState.copy(isSubmitting = false, isDone = true)
                } else {
                    uiState.copy(isSubmitting = false, errorMessageRes = R.string.follow_error_already)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Không gửi được lời mời", e)
                uiState.copy(isSubmitting = false, errorMessageRes = R.string.follow_error_submit)
            }
        }
    }
}
