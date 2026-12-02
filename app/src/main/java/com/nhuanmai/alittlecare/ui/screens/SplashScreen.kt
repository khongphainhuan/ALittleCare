package com.nhuanmai.alittlecare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.OnboardingPreferences
import com.nhuanmai.alittlecare.ui.components.LanguageButton
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import kotlinx.coroutines.delay

// Thời gian hiện Splash: đủ để đọc tên app, không bắt người dùng chờ lâu.
// Lần đầu mở app thì lâu hơn một chút để người dùng kịp thấy nút đổi ngôn ngữ ở góc trên.
private const val SPLASH_DURATION_MS = 1_200L
private const val SPLASH_FIRST_TIME_DURATION_MS = 2_500L

// Dòng chú thích ở đáy màn mờ hơn chữ chính
private const val FOOTNOTE_ALPHA = 0.75f

// Nền nút ngôn ngữ trên Splash: trắng rất mờ
private const val LANGUAGE_BUTTON_ALPHA = 0.18f

// Hiện Splash một lúc rồi báo cho điều hướng chuyển màn.
// Chọn màn tiếp theo (Giới thiệu / Đăng nhập / Trang chủ) là việc của AppNavigation.
@Composable
fun SplashRoute(onFinished: () -> Unit) {
    val context = LocalContext.current
    val duration = remember {
        if (OnboardingPreferences.hasSeenIntro(context)) SPLASH_DURATION_MS else SPLASH_FIRST_TIME_DURATION_MS
    }
    // Đang mở menu ngôn ngữ thì dừng đếm giờ; đóng menu thì đếm lại từ đầu.
    // Chọn ngôn ngữ khác thì Android vẽ lại màn hình, Splash cũng đếm lại.
    var isLanguageMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isLanguageMenuOpen) {
        if (!isLanguageMenuOpen) {
            delay(duration)
            onFinished()
        }
    }
    SplashScreen(onLanguageMenuOpenChange = { isLanguageMenuOpen = it })
}

// Màn 01 · Splash (Figma node 1:17), thêm dòng nhỏ ở đáy báo app đang phát triển
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    onLanguageMenuOpenChange: (Boolean) -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            // Vòng tròn trắng, trái tim màu chính ở giữa
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_heart),
                    contentDescription = null, // hình trang trí
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }

        // Nút đổi ngôn ngữ ở góc trên bên phải: chữ trắng trên nền trắng mờ cho hợp nền xanh
        LanguageButton(
            contentColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = LANGUAGE_BUTTON_ALPHA),
            onMenuOpenChange = onLanguageMenuOpenChange,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
        )

        // Dòng nhỏ ở đáy màn: báo đây là bản thử nghiệm, app vẫn đang phát triển
        Text(
            text = stringResource(R.string.splash_in_development),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = FOOTNOTE_ALPHA),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
        )
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun SplashScreenPreview() {
    ALittleCareTheme {
        SplashScreen()
    }
}
