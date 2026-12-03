package com.nhuanmai.alittlecare.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

// Lần xác nhận gần nhất của một người
data class LastCheckIn(
    val date: LocalDate,
    val time: LocalTime?, // null nếu máy chủ chưa ghi xong giờ
)

// Trạng thái kết nối giữa mình và một người khác
enum class ConnectionStatus(val firestoreValue: String) {
    SENT("sent"),         // mình đã gửi lời mời, đang chờ họ đồng ý
    RECEIVED("received"), // họ gửi lời mời cho mình, đang chờ mình đồng ý
    ACCEPTED("accepted"), // đã đồng ý: hai người theo dõi nhau
    ;

    companion object {
        // Đọc từ chuỗi lưu trên Firestore; chuỗi lạ thì trả về null
        fun fromFirestore(value: String?): ConnectionStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}

// Tình trạng check-in của người thân, tính theo ngày (hạn xác nhận là 0h mỗi ngày)
enum class CheckInStatus {
    OK,      // hôm nay đã xác nhận → xanh
    PENDING, // hôm qua có, hôm nay chưa (vẫn còn hạn đến 0h) → vàng
    MISSED,  // đã trọn ít nhất 1 ngày không xác nhận → đỏ, báo người thân
    NO_DATA, // chưa xác nhận lần nào (mới cài app) → xám, không báo
}

// Một người thân trong danh sách (đã theo dõi nhau, hoặc lời mời đang chờ)
data class Connection(
    val uid: String,
    val name: String,
    val label: String?,               // "Mẹ", "bạn thân"... do người gửi lời mời ghi; null nếu để trống
    val photo: String?,                // ảnh đại diện Base64 (chỉ có khi ACCEPTED); null = hiện chữ cái đầu
    val status: ConnectionStatus,
    val lastCheckIn: LastCheckIn?,     // chỉ có khi ACCEPTED; null nếu chưa xác nhận lần nào
    val phone: String? = null,         // chỉ có khi ACCEPTED và người đó đã thêm số; dùng cho nút Gọi
    val givenName: String? = null,     // tên gọi (không kèm họ) cho widget; null = người đó chưa tách họ/tên
) {
    fun checkInStatus(today: LocalDate): CheckInStatus {
        val lastDate = lastCheckIn?.date ?: return CheckInStatus.NO_DATA
        return when {
            !lastDate.isBefore(today) -> CheckInStatus.OK
            lastDate == today.minusDays(1) -> CheckInStatus.PENDING
            else -> CheckInStatus.MISSED
        }
    }

    // Số ngày trọn vẹn đã bỏ lỡ. Không tính hôm nay vì hôm nay vẫn còn hạn đến 0h.
    // Ví dụ: lần cuối là hôm kia → bỏ lỡ 1 ngày (hôm qua).
    fun missedDays(today: LocalDate): Int {
        val lastDate = lastCheckIn?.date ?: return 0
        return (ChronoUnit.DAYS.between(lastDate, today) - 1).toInt().coerceAtLeast(0)
    }
}
