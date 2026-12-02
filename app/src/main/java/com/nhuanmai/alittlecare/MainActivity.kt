package com.nhuanmai.alittlecare

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.nhuanmai.alittlecare.ui.AppNavigation
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme

// AppCompatActivity (thay cho ComponentActivity) để đổi ngôn ngữ trong app áp dụng được cả trên Android 12 trở xuống
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ALittleCareTheme {
                AppNavigation()
            }
        }
    }
}