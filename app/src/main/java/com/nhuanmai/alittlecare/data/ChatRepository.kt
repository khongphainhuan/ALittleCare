package com.nhuanmai.alittlecare.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.nhuanmai.alittlecare.model.ChatMessage
import com.nhuanmai.alittlecare.model.ChatSummary
import kotlinx.coroutines.tasks.await
import java.time.Instant

private const val TAG = "ChatRepository"

// Tên trường trong Firestore
private const val FIELD_MEMBERS = "members"
private const val FIELD_LAST_TEXT = "lastText"
private const val FIELD_LAST_SENDER = "lastSenderUid"
private const val FIELD_LAST_AT = "lastAt"
private const val FIELD_READ_AT = "readAt"
private const val FIELD_UNREAD = "unread"
private const val FIELD_SENDER = "senderUid"
private const val FIELD_TEXT = "text"
private const val FIELD_SENT_AT = "sentAt"

// Chỉ tải 200 tin gần nhất của mỗi cuộc trò chuyện (đủ cho app hỏi thăm, tiết kiệm lượt đọc)
private const val MAX_MESSAGES = 200L

// Nơi duy nhất trong app làm việc với tin nhắn trên Firestore.
// chats/{uidA_uidB}                → { members: [uidA, uidB], lastText, lastSenderUid, lastAt,
//                                      readAt: { uid: thời điểm }, unread: { uid: số tin chưa đọc } }
// chats/{uidA_uidB}/messages/{id}  → { senderUid, text, sentAt }
// Mã cuộc trò chuyện = 2 uid xếp theo thứ tự chữ cái nối bằng "_", nên hai người luôn ra cùng một mã.
// Firestore Rules: chỉ 2 thành viên đọc được, và chỉ người đã theo dõi nhau mới nhắn được.
//
// Giới hạn của gói Spark: không có máy chủ gửi thông báo đẩy, nên tin mới chỉ hiện khi người nhận mở app.
class ChatRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun currentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Chưa đăng nhập")

    val myUid: String get() = currentUser().uid

    private fun membersWith(otherUid: String): List<String> = listOf(myUid, otherUid).sorted()

    fun chatIdWith(otherUid: String): String = membersWith(otherUid).joinToString("_")

    private fun chatDoc(chatId: String): DocumentReference = firestore.collection("chats").document(chatId)

    // Tạo cuộc trò chuyện nếu chưa có (chỉ ghi danh sách 2 thành viên); có rồi thì giữ nguyên.
    // Phải có tài liệu này trước thì Rules mới cho đọc tin nhắn bên trong.
    suspend fun ensureChat(otherUid: String) {
        chatDoc(chatIdWith(otherUid))
            .set(mapOf(FIELD_MEMBERS to membersWith(otherUid)), SetOptions.merge())
            .await()
    }

    // Lắng nghe tin nhắn (cũ → mới). Tin mình vừa gửi hiện ngay, kể cả khi đang mất mạng.
    fun listenMessages(
        chatId: String,
        onChange: (List<ChatMessage>) -> Unit,
        onError: (Exception) -> Unit,
    ): ListenerRegistration =
        chatDoc(chatId).collection("messages")
            .orderBy(FIELD_SENT_AT, Query.Direction.ASCENDING)
            .limitToLast(MAX_MESSAGES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Không theo dõi được tin nhắn", error)
                    onError(error)
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents.orEmpty().mapNotNull { document ->
                    val sender = document.getString(FIELD_SENDER) ?: return@mapNotNull null
                    val text = document.getString(FIELD_TEXT) ?: return@mapNotNull null
                    ChatMessage(
                        id = document.id,
                        senderUid = sender,
                        text = text,
                        sentAt = document.instantOf(FIELD_SENT_AT),
                    )
                }
                onChange(messages)
            }

    // Gửi tin: ghi tin nhắn và cập nhật "tin cuối" của cuộc trò chuyện trong một lần (batch)
    suspend fun sendMessage(otherUid: String, text: String) {
        val chat = chatDoc(chatIdWith(otherUid))
        val now = FieldValue.serverTimestamp()
        firestore.batch()
            .set(
                chat,
                mapOf(
                    FIELD_MEMBERS to membersWith(otherUid),
                    FIELD_LAST_TEXT to text,
                    FIELD_LAST_SENDER to myUid,
                    FIELD_LAST_AT to now,
                    FIELD_READ_AT to mapOf(myUid to now), // tin mình gửi thì coi như mình đã đọc
                    // Đếm tin chưa đọc của người kia: cộng 1 ngay trên máy chủ (increment), không cần đọc trước
                    FIELD_UNREAD to mapOf(otherUid to FieldValue.increment(1)),
                ),
                SetOptions.merge(),
            )
            .set(
                chat.collection("messages").document(),
                mapOf(FIELD_SENDER to myUid, FIELD_TEXT to text, FIELD_SENT_AT to now),
            )
            .commit()
            .await()
    }

    // Đánh dấu mình đã đọc đến bây giờ: số tin chưa đọc của mình về 0 (tắt huy hiệu đỏ)
    suspend fun markRead(chatId: String) {
        chatDoc(chatId)
            .set(
                mapOf(
                    FIELD_READ_AT to mapOf(myUid to FieldValue.serverTimestamp()),
                    FIELD_UNREAD to mapOf(myUid to 0),
                ),
                SetOptions.merge(),
            )
            .await()
    }

    // Lắng nghe mọi cuộc trò chuyện của mình (danh sách chat, chấm tin mới trên biểu tượng)
    fun listenChats(onChange: (List<ChatSummary>) -> Unit): ListenerRegistration {
        val me = myUid
        return firestore.collection("chats")
            .whereArrayContains(FIELD_MEMBERS, me)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Không theo dõi được danh sách trò chuyện", error)
                    return@addSnapshotListener
                }
                val chats = snapshot?.documents.orEmpty().mapNotNull { document ->
                    @Suppress("UNCHECKED_CAST")
                    val members = document.get(FIELD_MEMBERS) as? List<String> ?: return@mapNotNull null
                    val otherUid = members.firstOrNull { it != me } ?: return@mapNotNull null
                    val lastSender = document.getString(FIELD_LAST_SENDER)
                    val lastAt = document.instantOf(FIELD_LAST_AT)
                    ChatSummary(
                        otherUid = otherUid,
                        lastText = document.getString(FIELD_LAST_TEXT),
                        isLastFromMe = lastSender == me,
                        lastAt = lastAt,
                        unreadCount = document.getLong("$FIELD_UNREAD.$me")?.toInt()?.coerceAtLeast(0) ?: 0,
                    )
                }
                onChange(chats)
            }
    }

    // Đọc thời điểm; giờ máy chủ chưa ghi xong thì lấy giờ ước tính trên máy
    private fun DocumentSnapshot.instantOf(field: String): Instant? =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.toInstant()

    companion object {
        // Một tin nhắn tối đa 1000 ký tự (Firestore Rules cũng chặn ở mức này)
        const val MESSAGE_MAX_LENGTH = 1000
    }
}
