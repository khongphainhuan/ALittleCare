package com.nhuanmai.alittlecare.model

// Hồ sơ hiển thị của một người
data class Profile(
    val name: String,
    val email: String,
    val photo: String?, // ảnh đại diện đã nén, mã hoá Base64; null = chưa có ảnh (hiện chữ cái đầu)
)
