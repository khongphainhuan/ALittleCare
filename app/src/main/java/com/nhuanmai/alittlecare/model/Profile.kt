package com.nhuanmai.alittlecare.model

// Hồ sơ hiển thị của một người
data class Profile(
    val name: String,          // họ và tên đầy đủ, ví dụ "Mai Thành Nhuận" (người thân thấy tên này)
    val email: String,
    val photo: String?, // ảnh đại diện đã nén, mã hoá Base64; null = chưa có ảnh (hiện chữ cái đầu)
    val phone: String? = null, // số điện thoại để người thân bấm Gọi; null = chưa thêm
    val familyName: String? = null, // họ (và tên đệm), không bắt buộc; null = để trống
    val givenName: String = "",     // tên gọi, ví dụ "Nhuận" (widget chỉ hiện phần này)
)
