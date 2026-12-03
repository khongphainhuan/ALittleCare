package com.nhuanmai.alittlecare.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

// Firestore cho ghi tối đa 500 thao tác mỗi batch; để dư một chút cho an toàn
private const val BATCH_LIMIT = 450

// Tên trường dùng ở đây (khớp với RelativeRepository, ChatRepository)
private const val FIELD_INVITE_CODE = "inviteCode"
private const val FIELD_MEMBERS = "members"

// Xoá toàn bộ dữ liệu của mình trên Firestore, rồi xoá tài khoản Firebase Auth.
// Thứ tự xoá:
//   1. Mã mời đang dùng      → người khác không nhập mã cũ để gửi lời mời được nữa
//   2. Kết nối (cả 2 phía)   → người thân không còn thấy mình trong danh sách
//   3. Trò chuyện + tin nhắn → biến mất khỏi màn Tin nhắn của người thân
//   4. Lịch sử xác nhận
//   5. Hồ sơ users/{uid}
//   6. Tài khoản đăng nhập (cuối cùng: còn tài khoản thì Rules mới cho xoá các bước trên)
// Mỗi bước xoá xong là mất hẳn, nên nếu lỗi giữa chừng thì bấm lại vẫn xoá tiếp được phần còn lại.
class AccountRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun currentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")

    suspend fun deleteAccount() {
        val user = currentUser()
        val uid = user.uid
        val myDoc = firestore.collection("users").document(uid)

        // 1. Mã mời
        val inviteCode = myDoc.get().await().getString(FIELD_INVITE_CODE)
        if (inviteCode != null) {
            firestore.collection("inviteCodes").document(inviteCode).delete().await()
        }

        // 2. Kết nối: bản của mình và bản bên người kia
        val connections = myDoc.collection("connections").get().await().documents
        deleteAll(
            connections.flatMap { connection ->
                listOf(
                    connection.reference,
                    firestore.collection("users").document(connection.id)
                        .collection("connections").document(uid),
                )
            },
        )

        // 3. Trò chuyện: xoá hết tin nhắn trước (Rules đọc "members" của cuộc trò chuyện để cho phép), rồi mới xoá cuộc trò chuyện
        val chats = firestore.collection("chats").whereArrayContains(FIELD_MEMBERS, uid).get().await().documents
        for (chat in chats) {
            val messages = chat.reference.collection("messages").get().await().documents
            deleteAll(messages.map { it.reference })
            chat.reference.delete().await()
        }

        // 4. Lịch sử xác nhận
        deleteAll(myDoc.collection("checkIns").get().await().documents.map { it.reference })

        // 5. Hồ sơ
        myDoc.delete().await()

        // 6. Tài khoản đăng nhập (cần vừa đăng nhập lại gần đây: AuthRepository.reauthenticate)
        user.delete().await()
    }

    // Xoá nhiều tài liệu, chia thành từng nhóm vừa giới hạn của batch
    private suspend fun deleteAll(references: List<DocumentReference>) {
        references.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }
}
