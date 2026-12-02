package com.nhuanmai.alittlecare.ui.screens

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.ChatRepository
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.ChatSummary
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import kotlinx.coroutines.launch
import java.time.Instant

private const val TAG = "ChatListViewModel"

// Một dòng trong danh sách trò chuyện: người thân + tin cuối (null nếu chưa nhắn lần nào)
data class ChatListItem(
    val relative: Connection,
    val summary: ChatSummary?,
)

data class ChatListUiState(
    val isLoading: Boolean = true,
    val relatives: List<Connection>? = null,              // người đã theo dõi nhau; null khi chưa tải
    val summaries: Map<String, ChatSummary> = emptyMap(), // theo uid người kia
    @StringRes val errorMessageRes: Int? = null,
) {
    // Ai có tin nhắn mới nhất lên đầu; người chưa nhắn lần nào xếp sau, theo tên
    val items: List<ChatListItem>
        get() = relatives.orEmpty()
            .map { ChatListItem(relative = it, summary = summaries[it.uid]) }
            .sortedWith(
                compareByDescending<ChatListItem> { it.summary?.lastAt ?: Instant.EPOCH }
                    .thenBy { it.relative.name.lowercase() },
            )
}

// Danh sách trò chuyện: mỗi người thân đã theo dõi nhau là một dòng (giống Locket)
class ChatListViewModel : ViewModel() {

    private val chatRepository = ChatRepository()
    private val relativeRepository = RelativeRepository()
    private var registration: ListenerRegistration? = null

    var uiState by mutableStateOf(ChatListUiState())
        private set

    init {
        load()
        // Tin cuối và chấm "tin mới" tự cập nhật khi có người nhắn
        registration = chatRepository.listenChats { chats ->
            uiState = uiState.copy(summaries = chats.associateBy { it.otherUid })
        }
    }

    fun load() {
        uiState = uiState.copy(isLoading = uiState.relatives == null, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                val relatives = relativeRepository.getConnections().filter { it.status == ConnectionStatus.ACCEPTED }
                uiState.copy(isLoading = false, relatives = relatives)
            } catch (e: Exception) {
                Log.e(TAG, "Không tải được danh sách trò chuyện", e)
                uiState.copy(isLoading = false, errorMessageRes = R.string.chat_list_error_load)
            }
        }
    }

    override fun onCleared() {
        registration?.remove()
    }
}
