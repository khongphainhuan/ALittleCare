package com.nhuanmai.alittlecare.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.OnboardingPreferences
import com.nhuanmai.alittlecare.ui.components.LanguageButton
import com.nhuanmai.alittlecare.ui.components.PrimaryButton
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import com.nhuanmai.alittlecare.ui.theme.Danger
import com.nhuanmai.alittlecare.ui.theme.Warning
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 3

// Độ đậm của nền nhạt sau icon/ảnh (màu nhấn pha loãng)
private const val TINT_BACKGROUND_ALPHA = 0.15f
// Vòng tròn ngoài của hình minh hoạ nhạt hơn vòng trong
private const val OUTER_CIRCLE_ALPHA = 0.6f
// Ba ảnh tròn ở trang 3 chồng lên nhau một đoạn
private val BUBBLE_OVERLAP = (-12).dp

// Màu tím nhạt cho người thứ ba ở trang 3 (chỉ dùng trong màn này)
private val Purple = Color(0xFF7A5BA6)

// Kích thước theo Figma
private val ILLUSTRATION_SIZE = 220.dp
private val DOT_SIZE = 6.dp
private val DOT_ACTIVE_WIDTH = 20.dp

// Lưu "đã xem Giới thiệu" rồi chuyển sang Đăng nhập (dù bấm Bỏ qua hay Bắt đầu)
@Composable
fun IntroRoute(onFinished: () -> Unit) {
    val context = LocalContext.current
    IntroScreen(
        onFinished = {
            OnboardingPreferences.markIntroSeen(context)
            onFinished()
        },
    )
}

// Màn 02–04 · Giới thiệu (Figma node 1:32, 1:57, 1:102): 3 trang vuốt ngang.
// HorizontalPager ở một số phiên bản Compose còn gắn nhãn "thử nghiệm" nên cần OptIn.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == PAGE_COUNT - 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Góc phải trên: nút đổi ngôn ngữ và "Bỏ qua"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LanguageButton()
            TextButton(onClick = onFinished) {
                Text(
                    text = stringResource(R.string.intro_skip),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            when (page) {
                0 -> IntroPageWhy()
                1 -> IntroPageHow()
                else -> IntroPageConnect()
            }
        }

        PageDots(currentPage = pagerState.currentPage)
        Spacer(modifier = Modifier.height(24.dp))

        // Trang cuối: "Bắt đầu" → Đăng nhập. Các trang khác: "Tiếp tục" → trang sau.
        PrimaryButton(
            text = stringResource(if (isLastPage) R.string.intro_start else R.string.intro_next),
            onClick = {
                if (isLastPage) {
                    onFinished()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
        )
    }
}

// Trang 1: vì sao cần app
@Composable
private fun IntroPageWhy() {
    IntroPage(titleRes = R.string.intro1_title, bodyRes = R.string.intro1_body) {
        // Hai vòng tròn lồng nhau, trái tim viền ở giữa
        Box(
            modifier = Modifier
                .size(ILLUSTRATION_SIZE)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = OUTER_CIRCLE_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(ILLUSTRATION_SIZE / 2)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_heart_outline),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }
}

// Trang 2: ba bước hoạt động (tiêu đề ở trên, 3 thẻ bên dưới)
@Composable
private fun IntroPageHow() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        IntroTitle(textRes = R.string.intro2_title)
        IntroBody(textRes = R.string.intro2_body)
        Spacer(modifier = Modifier.height(4.dp))
        StepCard(
            iconRes = R.drawable.ic_check,
            accent = MaterialTheme.colorScheme.primary,
            titleRes = R.string.intro2_step1_title,
            bodyRes = R.string.intro2_step1_body,
        )
        StepCard(
            iconRes = R.drawable.ic_bell,
            accent = Warning,
            titleRes = R.string.intro2_step2_title,
            bodyRes = R.string.intro2_step2_body,
        )
        StepCard(
            iconRes = R.drawable.ic_nav_relatives,
            accent = Danger,
            titleRes = R.string.intro2_step3_title,
            bodyRes = R.string.intro2_step3_body,
        )
    }
}

// Trang 3: kết nối người thân (ba ảnh tròn chồng lên nhau)
@Composable
private fun IntroPageConnect() {
    IntroPage(titleRes = R.string.intro3_title, bodyRes = R.string.intro3_body) {
        Box(
            modifier = Modifier
                .size(ILLUSTRATION_SIZE)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = OUTER_CIRCLE_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(BUBBLE_OVERLAP)) {
                NameBubble(R.string.intro3_person1, MaterialTheme.colorScheme.onPrimaryContainer)
                NameBubble(R.string.intro3_person2, Warning)
                NameBubble(R.string.intro3_person3, Purple)
            }
        }
    }
}

// Khung chung cho trang 1 và 3: hình minh hoạ, tiêu đề, đoạn mô tả
@Composable
private fun IntroPage(
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
    illustration: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        illustration()
        Spacer(modifier = Modifier.height(8.dp))
        IntroTitle(textRes = titleRes)
        IntroBody(textRes = bodyRes)
    }
}

@Composable
private fun IntroTitle(@StringRes textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun IntroBody(@StringRes textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

// Thẻ một bước: icon tròn màu nhấn bên trái, tiêu đề + mô tả bên phải
@Composable
private fun StepCard(
    @DrawableRes iconRes: Int,
    accent: Color,
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = TINT_BACKGROUND_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Ảnh tròn chỉ có chữ (tên người thân mẫu), nền là màu nhấn pha loãng
@Composable
private fun NameBubble(@StringRes nameRes: Int, color: Color) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface) // nền trắng để vòng chồng lên nhau không bị trong suốt
            .background(color.copy(alpha = TINT_BACKGROUND_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(nameRes),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

// Ba chấm chỉ trang: trang hiện tại là thanh dài màu chính
@Composable
private fun PageDots(currentPage: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PAGE_COUNT) { index ->
            val isActive = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isActive) DOT_ACTIVE_WIDTH else DOT_SIZE,
                label = "dotWidth",
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(DOT_SIZE)
                    .clip(CircleShape)
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun IntroScreenPreview() {
    ALittleCareTheme {
        IntroScreen(onFinished = {})
    }
}
