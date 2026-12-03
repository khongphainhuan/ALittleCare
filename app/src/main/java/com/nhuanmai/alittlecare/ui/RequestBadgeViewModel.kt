package com.nhuanmai.alittlecare.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.ListenerRegistration
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.ChatRepository
import com.nhuanmai.alittlecare.data.RelativeRepository

// Đếm số lời mời đang chờ mình và tổng số tin chưa đọc, để hiện huy hiệu trên tab Người thân.
// Dùng snapshot listener của Firestore: có lời mời / tin mới là số tự đổi, không cần tải lại.
class RequestBadgeViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val relativeRepository = RelativeRepository()
    private val chatRepository = ChatRepository()

    private var registration: ListenerRegistration? = null
    private var chatRegistration: ListenerRegistration? = null
    private var listeningUid: String? = null

    var requestCount by mutableIntStateOf(0)
        private set

    // Tổng số tin chưa đọc của mọi cuộc trò chuyện
    var unreadCount by mutableIntStateOf(0)
        private set

    // Bắt đầu theo dõi (khi đang ở các tab chính, tức là đã đăng nhập).
    // Gọi nhiều lần không sao; đổi tài khoản thì tự đăng ký lại cho tài khoản mới.
    fun startListening() {
        val uid = authRepository.currentUser?.uid
        if (uid == null) {
            stopListening()
            return
        }
        if (uid == listeningUid) return
        stopListening()
        listeningUid = uid
        registration = relativeRepository.listenReceivedCount { count -> requestCount = count }
        chatRegistration = chatRepository.listenChats { chats -> unreadCount = chats.sumOf { it.unreadCount } }
    }

    // Dừng theo dõi (đăng xuất, ra khỏi các tab chính)
    fun stopListening() {
        registration?.remove()
        registration = null
        chatRegistration?.remove()
        chatRegistration = null
        listeningUid = null
        requestCount = 0
        unreadCount = 0
    }

    override fun onCleared() {
        stopListening()
    }
}
