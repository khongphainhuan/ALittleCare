package com.nhuanmai.alittlecare.model

import java.time.Instant

// Mã mời để người thân theo dõi mình
data class InviteCode(
    val code: String,      // 6 ký tự, ví dụ "BA7K2Q"
    val expiresAt: Instant, // hết hạn lúc này; sau đó phải tạo mã mới
)

// Chủ của một mã mời, tìm được khi người thân nhập mã
data class InviteOwner(
    val uid: String,
    val name: String, // có thể rỗng nếu tài khoản Google không đặt tên
    val photo: String? = null, // ảnh đại diện (Base64) chủ mã lưu kèm mã mời; null = chưa có ảnh
)
