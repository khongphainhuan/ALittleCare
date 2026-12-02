package com.nhuanmai.alittlecare.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

// Ngôn ngữ của app: Tiếng Việt (mặc định, res/values) và English (res/values-en).
// Đổi bằng AppCompatDelegate.setApplicationLocales: Android vẽ lại màn hình bằng ngôn ngữ mới
// và tự nhớ lựa chọn cho lần mở sau (Android 13+ còn hiện trong Cài đặt của máy).
object AppLanguage {

    const val VIETNAMESE = "vi"
    const val ENGLISH = "en"

    // Ngôn ngữ đang hiển thị. Chưa chọn trong app thì theo ngôn ngữ máy:
    // máy tiếng Anh → English, còn lại → Tiếng Việt (vì res/values là tiếng Việt).
    fun current(): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val language = appLocales[0]?.language ?: Locale.getDefault().language
        return if (language == ENGLISH) ENGLISH else VIETNAMESE
    }

    fun set(languageTag: String) {
        if (languageTag == current()) return
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
    }
}
