package com.nhuanmai.alittlecare.widget

import android.content.Context
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.CheckInRepository
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "CheckInAction"

// Chờ máy chủ tối đa 10 giây; mất mạng thì Firestore vẫn lưu trên máy và tự gửi sau
private const val SYNC_TIMEOUT_MS = 10_000L

// Bấm nút tích trên widget: xác nhận "Tôi vẫn ổn" mà không cần mở app, rồi vẽ lại widget
class CheckInAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        if (AuthRepository().currentUser == null) return // nút chỉ hiện khi đã đăng nhập

        try {
            withTimeoutOrNull(SYNC_TIMEOUT_MS) { CheckInRepository().checkInToday() }
        } catch (e: Exception) {
            Log.e(TAG, "Không xác nhận được từ widget", e)
        }
        CheckInWidget().update(context, glanceId)
    }
}
