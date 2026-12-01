package com.nhuanmai.alittlecare.alert

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.CheckInStatus
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.reminder.ReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val TAG = "MissedCheckInWorker"

// Giờ kiểm tra mỗi ngày: 10:00 (không bao giờ báo người thân lúc nửa đêm)
private val CHECK_TIME: LocalTime = LocalTime.of(10, 0)
private const val REPEAT_INTERVAL_DAYS = 1L
private const val WORK_NAME = "missed_check_in_alert"

// Chạy nền trên máy NGƯỜI THÂN mỗi ngày lúc 10:00: đọc tình trạng những người mình theo dõi,
// ai đã bỏ lỡ trọn ít nhất 1 ngày thì hiện thông báo cảnh báo.
// Theo dõi là hai chiều, nên máy nào cũng kiểm tra những người đã kết nối với mình.
// Cách này không cần Cloud Functions (gói Blaze), chạy được trên gói Spark miễn phí.
class MissedCheckInWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Đã đăng xuất thì không kiểm tra
        if (AuthRepository().currentUser == null) return Result.success()

        val people = try {
            RelativeRepository().getConnections().filter { it.status == ConnectionStatus.ACCEPTED }
        } catch (e: Exception) {
            // Mất mạng: để WorkManager thử lại sau một lúc
            Log.w(TAG, "Không đọc được danh sách đang theo dõi", e)
            return Result.retry()
        }

        val today = LocalDate.now()
        people
            .filter { it.checkInStatus(today) == CheckInStatus.MISSED }
            .forEach { person ->
                MissedCheckInNotifier.show(applicationContext, person, person.missedDays(today))
            }
        return Result.success()
    }

    companion object {
        // Lên lịch kiểm tra hằng ngày. Gọi nhiều lần cũng không bị trùng.
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MissedCheckInWorker>(REPEAT_INTERVAL_DAYS, TimeUnit.DAYS)
                .setInitialDelay(ReminderScheduler.millisUntilNext(CHECK_TIME), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        // Huỷ lịch (khi đăng xuất)
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
