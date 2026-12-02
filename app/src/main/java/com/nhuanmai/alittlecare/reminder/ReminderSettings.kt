package com.nhuanmai.alittlecare.reminder

import android.content.Context
import java.time.LocalTime

private const val PREFS_NAME = "reminder_settings"

// Lưu giờ nhắc người dùng đã chọn, ngay trên máy.
// Giờ nhắc chỉ có ý nghĩa với chính điện thoại này (WorkManager chạy trên máy), nên không cần lưu lên Firestore.
// Lưu dạng "số phút tính từ 0h" (ví dụ 08:30 → 510) cho gọn: một con số Int.
object ReminderSettings {

    // Giờ nhắc đang dùng; chưa đổi lần nào thì là giờ mặc định
    fun timeOf(context: Context, type: ReminderType): LocalTime {
        val minuteOfDay = prefs(context).getInt(keyOf(type), NOT_SET)
        return if (minuteOfDay == NOT_SET) {
            type.defaultTime
        } else {
            LocalTime.of(minuteOfDay / MINUTES_PER_HOUR, minuteOfDay % MINUTES_PER_HOUR)
        }
    }

    fun setTime(context: Context, type: ReminderType, time: LocalTime) {
        prefs(context).edit()
            .putInt(keyOf(type), time.hour * MINUTES_PER_HOUR + time.minute)
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun keyOf(type: ReminderType) = "time_${type.name.lowercase()}"

    private const val NOT_SET = -1
    private const val MINUTES_PER_HOUR = 60
}
