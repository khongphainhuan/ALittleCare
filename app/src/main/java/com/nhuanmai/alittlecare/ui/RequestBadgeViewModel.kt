package com.nhuanmai.alittlecare.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.ListenerRegistration
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.RelativeRepository

// Đếm số lời mời theo dõi đang chờ mình, để hiện huy hiệu trên tab Người thân.
// Dùng snapshot listener của Firestore: có lời mời mới là số tự tăng, không cần tải lại.
class RequestBadgeViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val relativeRepository = RelativeRepository()

    private var registration: ListenerRegistration? = null
    private var listeningUid: String? = null

    var requestCount by mutableIntStateOf(0)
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
    }

    // Dừng theo dõi (đăng xuất, ra khỏi các tab chính)
    fun stopListening() {
        registration?.remove()
        registration = null
        listeningUid = null
        requestCount = 0
    }

    override fun onCleared() {
        stopListening()
    }
}
