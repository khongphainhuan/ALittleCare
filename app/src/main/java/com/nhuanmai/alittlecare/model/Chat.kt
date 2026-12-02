package com.nhuanmai.alittlecare.model

import java.time.Instant

// Một tin nhắn trong cuộc trò chuyện
data class ChatMessage(
    val id: String,
    val senderUid: String,
    val text: String,
    val sentAt: Instant?, // null trong tích tắc trước khi máy chủ ghi giờ
)

// Tóm tắt một cuộc trò chuyện để hiện trong danh sách (tin cuối, đã đọc chưa)
data class ChatSummary(
    val otherUid: String,
    val lastText: String?,          // null nếu chưa nhắn tin nào
    val isLastFromMe: Boolean,
    val lastAt: Instant?,
    val unreadCount: Int,           // số tin người kia nhắn từ lần cuối mình mở cuộc trò chuyện
) {
    val isUnread: Boolean get() = unreadCount > 0
}
