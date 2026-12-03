package com.nhuanmai.alittlecare.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import java.time.LocalDate

// Ghim widget ra màn hình chính bằng một chạm (Android 8+ có sẵn API requestPinAppWidget):
// hệ thống tự hỏi "Thêm widget vào màn hình chính?", người dùng không phải tự tìm trong danh sách widget.
object WidgetPinner {

    private fun provider(context: Context) = ComponentName(context, CheckInWidgetReceiver::class.java)

    // Đã có ít nhất một widget Little Care thật sự nằm trên màn hình chính chưa.
    // getAppWidgetIds còn trả cả "mã ma": widget đã bị xoá nhưng launcher (hay gặp trên Samsung)
    // chưa báo cho Android trả mã lại. Widget thật luôn được launcher ghi kích thước vào options,
    // còn mã ma thì không, nên chỉ đếm những mã có chiều rộng > 0.
    fun isAdded(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.getAppWidgetIds(provider(context)).any { id ->
            manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) > 0
        }
    }

    // Một số launcher (hiếm) không cho app tự ghim widget; khi đó hiện hướng dẫn thêm thủ công
    fun canPin(context: Context): Boolean =
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    // Mở hộp thoại ghim widget của hệ thống. Trả về false nếu launcher không hỗ trợ.
    fun requestPin(context: Context): Boolean =
        canPin(context) && AppWidgetManager.getInstance(context).requestPinAppWidget(provider(context), null, null)
}

// Khung gợi ý "Bạn có thể thêm widget..." ở Trang chủ: lâu lâu mới hiện, không làm phiền.
// Chỉ hiện khi chưa có widget, và cách lần hiện trước ít nhất 3 ngày. Ngày hiện lần cuối lưu trên máy.
object WidgetTip {

    private const val PREFS_NAME = "widget_tip"
    private const val KEY_LAST_SHOWN_DAY = "last_shown_epoch_day"
    private const val NOT_SHOWN = -1L
    private const val INTERVAL_DAYS = 3L

    fun shouldShow(context: Context): Boolean {
        if (WidgetPinner.isAdded(context)) return false
        val lastShownDay = prefs(context).getLong(KEY_LAST_SHOWN_DAY, NOT_SHOWN)
        return lastShownDay == NOT_SHOWN || LocalDate.now().toEpochDay() - lastShownDay >= INTERVAL_DAYS
    }

    fun markShown(context: Context) {
        prefs(context).edit().putLong(KEY_LAST_SHOWN_DAY, LocalDate.now().toEpochDay()).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
