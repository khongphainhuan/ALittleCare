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
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import kotlinx.coroutines.launch

private const val TAG = "RelativesViewModel"

// Trạng thái tab Người thân
data class RelativesUiState(
    val connections: List<Connection>? = null,   // null khi chưa tải lần nào hoặc lỗi lần đầu
    val isLoading: Boolean = true,               // đang tải lần đầu → skeleton
    val busyUid: String? = null,                 // đang Đồng ý / Từ chối / Huỷ với người này → khoá nút
    val pendingRemoval: Connection? = null,      // đang hỏi "Huỷ theo dõi?" → hiện hộp thoại
    @StringRes val errorMessageRes: Int? = null,
) {
    // Chia danh sách thành 2 phần: lời mời chờ mình (ở trên) và những người còn lại (ở dưới)
    val received: List<Connection> get() = connections.orEmptyList().filter { it.status == ConnectionStatus.RECEIVED }
    val others: List<Connection> get() = connections.orEmptyList().filter { it.status != ConnectionStatus.RECEIVED }
}

private fun List<Connection>?.orEmptyList(): List<Connection> = this ?: emptyList()

class RelativesViewModel : ViewModel() {

    private val relativeRepository = RelativeRepository()

    var uiState by mutableStateOf(RelativesUiState())
        private set

    // Tải danh sách. Gọi mỗi lần mở tab (để thấy lời mời mới) và khi bấm "Thử lại".
    // Đã có dữ liệu thì tải lại ngầm, không hiện skeleton nữa để màn hình không bị nháy.
    fun loadConnections() {
        uiState = uiState.copy(isLoading = uiState.connections == null, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                uiState.copy(isLoading = false, connections = relativeRepository.getConnections())
            } catch (e: Exception) {
                Log.e(TAG, "Không tải được người thân", e)
                uiState.copy(isLoading = false, errorMessageRes = R.string.relatives_error_load)
            }
        }
    }

    fun accept(connection: Connection) = runAction(connection) {
        relativeRepository.accept(connection.uid)
        AnalyticsLogger.logFollowAccepted()
    }

    // Từ chối lời mời hoặc huỷ lời mời mình đã gửi: không cần hỏi lại
    fun decline(connection: Connection) = runAction(connection) {
        relativeRepository.remove(connection.uid)
    }

    // Huỷ theo dõi người đã kết nối: hỏi lại trước cho chắc
    fun askRemove(connection: Connection) {
        uiState = uiState.copy(pendingRemoval = connection)
    }

    fun dismissRemove() {
        uiState = uiState.copy(pendingRemoval = null)
    }

    fun confirmRemove() {
        val connection = uiState.pendingRemoval ?: return
        uiState = uiState.copy(pendingRemoval = null)
        runAction(connection) { relativeRepository.remove(connection.uid) }
    }

    // Chạy một thao tác với một người: khoá nút của người đó, xong thì tải lại danh sách
    private fun runAction(connection: Connection, action: suspend () -> Unit) {
        if (uiState.busyUid != null) return // đang xử lý thao tác khác
        uiState = uiState.copy(busyUid = connection.uid, errorMessageRes = null)
        viewModelScope.launch {
            try {
                action()
                uiState = uiState.copy(busyUid = null)
                loadConnections()
            } catch (e: Exception) {
                Log.e(TAG, "Thao tác với người thân không thành công", e)
                uiState = uiState.copy(busyUid = null, errorMessageRes = R.string.relatives_error_action)
            }
        }
    }
}
