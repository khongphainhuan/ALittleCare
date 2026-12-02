package com.nhuanmai.alittlecare.reminder

import androidx.annotation.StringRes
import com.nhuanmai.alittlecare.R
import java.time.LocalTime

// Hai lần nhắc mỗi ngày. defaultTime là giờ mặc định khi người dùng chưa đổi;
// giờ đang dùng thật sự đọc qua ReminderSettings.timeOf(...) (người dùng đổi được trong Cài đặt).
enum class ReminderType(
    val defaultTime: LocalTime,
    val workName: String,          // tên công việc nền, dùng để không lên lịch trùng
    val notificationId: Int,       // mỗi loại một id để thông báo sau thay thế thông báo trước cùng loại
    @StringRes val titleRes: Int,
    @StringRes val textRes: Int,
) {
    MORNING(
        defaultTime = LocalTime.of(8, 0),
        workName = "reminder_morning",
        notificationId = 1,
        titleRes = R.string.reminder_morning_title,
        textRes = R.string.reminder_morning_text,
    ),
    EVENING(
        defaultTime = LocalTime.of(21, 0),
        workName = "reminder_evening",
        notificationId = 2,
        titleRes = R.string.reminder_evening_title,
        textRes = R.string.reminder_evening_text,
    ),
}