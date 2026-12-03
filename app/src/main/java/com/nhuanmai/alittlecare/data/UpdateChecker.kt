package com.nhuanmai.alittlecare.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private const val TAG = "UpdateChecker"

// Tài liệu Firestore config/app do mình tự sửa trong Firebase Console mỗi khi ra bản mới:
//   latestVersionCode (number): versionCode của bản mới nhất, ví dụ 3
//   apkUrl (string): link tải APK, ví dụ https://github.com/khongphainhuan/ALittleCare/releases/latest/download/ALittleCare.apk
private const val CONFIG_COLLECTION = "config"
private const val CONFIG_DOCUMENT = "app"
private const val FIELD_LATEST_VERSION_CODE = "latestVersionCode"
private const val FIELD_APK_URL = "apkUrl"

// Chỉ mở link tải nằm trong kho GitHub của dự án (phòng khi tài liệu bị ghi nhầm link lạ)
private const val ALLOWED_URL_PREFIX = "https://github.com/khongphainhuan/ALittleCare/"

// Bấm "Để sau" thì 1 ngày sau mới nhắc lại
private const val REMIND_LATER_MS = 24 * 60 * 60 * 1000L
private const val PREFS_NAME = "update_prefs"
private const val KEY_REMIND_LATER_AT = "remind_later_at"

// Bản cập nhật có sẵn: chỉ cần link tải
data class AppUpdate(val apkUrl: String)

// Kiểm tra có bản mới hơn bản đang cài không, và mở link tải APK.
object UpdateChecker {

    // Trả về bản cập nhật nếu có và nên nhắc lúc này; null nếu đang là bản mới nhất,
    // vừa bấm "Để sau", tài liệu thiếu/sai, hoặc lỗi mạng (không làm phiền người dùng).
    suspend fun check(context: Context): AppUpdate? = try {
        val snapshot = FirebaseFirestore.getInstance()
            .collection(CONFIG_COLLECTION).document(CONFIG_DOCUMENT)
            .get().await()
        val latestCode = snapshot.getLong(FIELD_LATEST_VERSION_CODE)
        val apkUrl = snapshot.getString(FIELD_APK_URL)?.takeIf { it.startsWith(ALLOWED_URL_PREFIX) }
        when {
            latestCode == null || apkUrl == null -> null
            latestCode <= currentVersionCode(context) -> null // đang dùng bản mới nhất
            System.currentTimeMillis() < remindLaterAt(context) -> null // vừa bấm "Để sau"
            else -> AppUpdate(apkUrl)
        }
    } catch (e: Exception) {
        Log.w(TAG, "Không kiểm tra được bản cập nhật", e)
        null
    }

    // Bấm "Cập nhật": mở trình duyệt tới link APK, trình duyệt tự tải về
    fun openDownload(context: Context, update: AppUpdate) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Máy không có trình duyệt để tải bản cập nhật", e)
        }
    }

    // Bấm "Để sau": ghi nhớ thời điểm được nhắc lại
    fun remindLater(context: Context) {
        prefs(context).edit()
            .putLong(KEY_REMIND_LATER_AT, System.currentTimeMillis() + REMIND_LATER_MS)
            .apply()
    }

    // versionCode của bản đang cài (khai báo trong app/build.gradle.kts)
    private fun currentVersionCode(context: Context): Long {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return PackageInfoCompat.getLongVersionCode(packageInfo)
    }

    private fun remindLaterAt(context: Context): Long = prefs(context).getLong(KEY_REMIND_LATER_AT, 0L)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
