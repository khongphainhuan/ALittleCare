package com.nhuanmai.alittlecare.model

import java.time.Instant

// Mã mời để người thân theo dõi mình
data class InviteCode(
    val code: String,      // 6 ký tự, ví dụ "BA7K2Q"
    val expiresAt: Instant, // hết hạn lúc này; sau đó phải tạo mã mới
)
