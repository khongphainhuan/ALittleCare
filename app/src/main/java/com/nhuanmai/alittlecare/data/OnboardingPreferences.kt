package com.nhuanmai.alittlecare.data

import android.content.Context

private const val PREFS_NAME = "onboarding"
private const val KEY_INTRO_SEEN = "intro_seen"

// Lưu trên máy: người dùng đã xem 3 màn Giới thiệu chưa.
// Chỉ là một cờ true/false nên dùng SharedPreferences là đủ, không cần Firestore.
// Gỡ app hoặc xoá dữ liệu app thì cờ mất, Giới thiệu sẽ hiện lại (đúng mong muốn).
object OnboardingPreferences {

    fun hasSeenIntro(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_INTRO_SEEN, false)

    fun markIntroSeen(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INTRO_SEEN, true)
            .apply()
    }
}
