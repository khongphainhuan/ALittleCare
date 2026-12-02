package com.nhuanmai.alittlecare.ui.screens

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AnalyticsLogger
import com.nhuanmai.alittlecare.data.ChatRepository
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.ChatMessage
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.ui.Routes
import kotlinx.coroutines.launch

private const val TAG = "ChatViewModel"

// Trạng thái màn Trò chuyện
data class ChatUiState(
    val isLoading: Boolean = true,                  // đang tải → skeleton
    val relative: Connection? = null,               // người đang trò chuyện (tên, ảnh, trạng thái, số điện thoại)
    val messages: List<ChatMessage> = emptyList(),  // cũ → mới
    val draft: String = "",                         // chữ đang gõ
    @StringRes val errorMessageRes: Int? = null,
)

// otherUid lấy từ đường dẫn điều hướng "chat/{uid}" (SavedStateHandle do Navigation tự đưa vào)
class ChatViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val chatRepository = ChatRepository()
    private val relativeRepository = RelativeRepository()

    val otherUid: String = savedStateHandle.get<String>(Routes.ARG_UID).orEmpty()
    val myUid: String = chatRepository.myUid
    private val chatId: String = chatRepository.chatIdWith(otherUid)

    private var registration: ListenerRegistration? = null
    private var lastMarkedMessageId: String? = null

    var uiState by mutableStateOf(ChatUiState())
        private set

    init {
        load()
    }

    fun load() {
        uiState = uiState.copy(isLoading = true, errorMessageRes = null)
        viewModelScope.launch {
            try {
                // Chỉ người đã theo dõi nhau mới nhắn được (Rules cũng kiểm tra lại)
                val relative = relativeRepository.getConnections()
                    .firstOrNull { it.uid == otherUid && it.status == ConnectionStatus.ACCEPTED }
                if (relative == null) {
                    uiState = uiState.copy(isLoading = false, errorMessageRes = R.string.chat_error_not_connected)
                    return@launch
                }
                uiState = uiState.copy(relative = relative)
                chatRepository.ensureChat(otherUid)
                startListening()
            } catch (e: Exception) {
                Log.e(TAG, "Không mở được cuộc trò chuyện", e)
                uiState = uiState.copy(isLoading = false, errorMessageRes = R.string.chat_error_load)
            }
        }
    }

    private fun startListening() {
        registration?.remove()
        registration = chatRepository.listenMessages(
            chatId = chatId,
            onChange = { messages ->
                uiState = uiState.copy(isLoading = false, messages = messages)
                markReadIfNeeded(messages)
            },
            onError = {
                uiState = uiState.copy(isLoading = false, errorMessageRes = R.string.chat_error_load)
            },
        )
    }

    // Đang mở màn này mà người kia nhắn tới thì coi như đã đọc (tắt chấm "tin mới").
    // Chỉ ghi khi có tin mới của người kia, để không tốn lượt ghi mỗi lần danh sách thay đổi.
    private fun markReadIfNeeded(messages: List<ChatMessage>) {
        val lastFromOther = messages.lastOrNull { it.senderUid != myUid } ?: return
        if (lastFromOther.id == lastMarkedMessageId) return
        lastMarkedMessageId = lastFromOther.id
        viewModelScope.launch {
            try {
                chatRepository.markRead(chatId)
            } catch (e: Exception) {
                Log.w(TAG, "Không đánh dấu đã đọc được", e)
            }
        }
    }

    fun onDraftChange(input: String) {
        uiState = uiState.copy(draft = input.take(ChatRepository.MESSAGE_MAX_LENGTH))
    }

    // Gửi chữ đang gõ (hoặc một câu gợi ý). Xoá ô nhập ngay để người dùng gõ tiếp,
    // tin hiện lên nhờ listener; gửi lỗi thì trả chữ lại vào ô nhập và báo lỗi.
    fun send(text: String = uiState.draft) {
        val message = text.trim()
        if (message.isEmpty()) return
        uiState = uiState.copy(draft = if (text == uiState.draft) "" else uiState.draft, errorMessageRes = null)
        viewModelScope.launch {
            try {
                chatRepository.sendMessage(otherUid, message)
                AnalyticsLogger.logMessageSent()
            } catch (e: Exception) {
                Log.e(TAG, "Không gửi được tin nhắn", e)
                uiState = uiState.copy(draft = message, errorMessageRes = R.string.chat_error_send)
            }
        }
    }

    override fun onCleared() {
        registration?.remove()
    }
}
