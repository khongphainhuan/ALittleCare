package com.nhuanmai.alittlecare.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.ui.components.PrimaryButton
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Hiệu ứng khi mở màn
private const val CONTENT_DELAY_MS = 200L       // chờ dấu tích bật ra một chút rồi mới hiện chữ
private const val CONTENT_FADE_MS = 400         // chữ và thẻ hiện dần trong 0,4 giây
private val CONTENT_SLIDE = 16.dp               // chữ trượt từ dưới lên một đoạn ngắn khi hiện

// Màn 10 · Check-in thành công (Figma node 2:117).
// Nhận sẵn số liệu từ Trang chủ qua tham số điều hướng nên không cần ViewModel, không phải tải lại.
// Bấm Back cũng giống bấm "Về trang chủ".
@Composable
fun CheckInSuccessScreen(
    streakDays: Int,
    relativeCount: Int,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onHomeClick)

    // Dấu tích bật ra từ nhỏ đến to (nảy nhẹ), sau đó chữ và thẻ hiện dần, trượt nhẹ lên
    val badgeScale = remember { Animatable(0f) }
    val contentProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            )
        }
        delay(CONTENT_DELAY_MS)
        contentProgress.animateTo(1f, tween(durationMillis = CONTENT_FADE_MS))
    }
    val slidePx = with(LocalDensity.current) { CONTENT_SLIDE.toPx() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(modifier = Modifier.weight(1f))

        // Dấu tích trong vòng tròn xanh nhạt
        Box(
            modifier = Modifier
                .size(152.dp)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape, spotColor = MaterialTheme.colorScheme.primary)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        // Tiêu đề, dòng mô tả và thẻ chuỗi ngày: hiện dần cùng nhau
        Column(
            modifier = Modifier.graphicsLayer {
                alpha = contentProgress.value
                translationY = (1f - contentProgress.value) * slidePx
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(if (relativeCount > 0) R.string.success_title else R.string.success_title_alone),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            // Chưa có người thân thì gợi ý mời, có rồi thì cho biết bao nhiêu người sẽ thấy
            Text(
                text = if (relativeCount > 0) {
                    stringResource(R.string.success_relatives, relativeCount)
                } else {
                    stringResource(R.string.success_no_relatives)
                },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            // Thẻ chuỗi ngày liên tiếp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.success_streak, streakDays),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.success_streak_hint),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = stringResource(R.string.success_home),
            onClick = onHomeClick,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun CheckInSuccessScreenPreview() {
    ALittleCareTheme {
        CheckInSuccessScreen(streakDays = 13, relativeCount = 3, onHomeClick = {})
    }
}
