package com.nhuanmai.alittlecare.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AppUpdate
import com.nhuanmai.alittlecare.data.UpdateChecker
import com.nhuanmai.alittlecare.alert.MissedCheckInWorker
import com.nhuanmai.alittlecare.announcement.AnnouncementNotifier
import com.nhuanmai.alittlecare.model.CheckInSummary
import com.nhuanmai.alittlecare.reminder.ReminderScheduler
import com.nhuanmai.alittlecare.reminder.ReminderSettings
import com.nhuanmai.alittlecare.reminder.ReminderType
import com.nhuanmai.alittlecare.ui.components.LanguageButton
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import com.nhuanmai.alittlecare.ui.components.WidgetTipBubble
import com.nhuanmai.alittlecare.widget.CheckInWidget
import com.nhuanmai.alittlecare.widget.WidgetPinner
import com.nhuanmai.alittlecare.widget.WidgetTip
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Mốc giờ đổi lời chào
private const val MORNING_START_HOUR = 5
private const val AFTERNOON_START_HOUR = 11
private const val EVENING_START_HOUR = 18

// Kích thước theo thiết kế Figma
private val CHECK_IN_OUTER_SIZE = 236.dp
private val CHECK_IN_BUTTON_SIZE = 196.dp
private val STAT_CARD_HEIGHT = 80.dp

// Hiệu ứng "thở" của nút Tôi vẫn ổn
private const val BREATH_DURATION_MS = 1_600      // một lần phồng lên (hoặc thu lại)
private const val HALO_MIN_SCALE = 0.94f          // vòng xanh nhạt nhỏ nhất
private const val HALO_MAX_SCALE = 1.04f          // vòng xanh nhạt lớn nhất
private const val RIPPLE_DURATION_MS = 2_400      // một làn sóng từ lúc xuất hiện đến khi tan
private const val RIPPLE_START_SCALE = 0.85f      // sóng bắt đầu nấp sau vòng xanh nhạt
private const val RIPPLE_END_SCALE = 1.3f         // sóng lan ra ngoài vòng rồi biến mất
private const val RIPPLE_ALPHA = 0.25f            // độ đậm của sóng

// Hiệu ứng một lần khi vừa check-in thành công
private const val CELEBRATE_DURATION_MS = 600     // sóng lớn bung ra; xong thì mở màn Thành công
private const val BURST_END_SCALE = 1.6f          // sóng lớn lan xa hơn sóng thường
private const val BURST_ALPHA = 0.35f             // sóng lớn đậm hơn sóng thường
private const val BOUNCE_SCALE = 1.08f            // nút nảy lên tới 108% rồi về 100%
private const val BOUNCE_UP_MS = 150

// Khung gợi ý thêm widget: chờ 1,5 giây sau khi vào Trang chủ rồi mới hiện, đặt dưới lời chào
private const val WIDGET_TIP_DELAY_MS = 1_500L
private val WIDGET_TIP_TOP_PADDING = 72.dp

// Số ngẫu nhiên đủ lớn rồi lấy phần dư theo số câu động viên, để thêm hay bớt câu trong strings.xml không phải sửa code
private const val ENCOURAGEMENT_POOL_SIZE = 1_000

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// Nối giao diện (HomeScreen) với logic (HomeViewModel)
@Composable
fun HomeRoute(
    onRelativesClick: () -> Unit,
    onCheckedIn: (streakDays: Int, relativeCount: Int) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state = viewModel.uiState

    // Vào Trang chủ (đã đăng nhập): lên lịch nhắc và cảnh báo, sẵn sàng nhận tin chung.
    // Quyền thông báo đã xin ở màn 08 ngay sau khi đăng nhập; từ chối thì các thông báo tự bỏ qua.
    LaunchedEffect(Unit) {
        ReminderScheduler.scheduleAll(context)
        MissedCheckInWorker.schedule(context)
        AnnouncementNotifier.setUp(context)
    }

    // Vừa check-in thành công: để nút chạy hiệu ứng "đã gửi" xong rồi mới mở màn 10 Thành công (một lần)
    LaunchedEffect(state.justCheckedIn) {
        val summary = state.summary
        if (state.justCheckedIn && summary != null) {
            delay(CELEBRATE_DURATION_MS.toLong())
            viewModel.onCheckInSuccessShown()
            onCheckedIn(summary.streakDays, state.followerCount)
        }
    }

    // Trạng thái hôm nay thay đổi (mở app, vừa bấm "Tôi vẫn ổn") thì vẽ lại widget cho khớp
    LaunchedEffect(state.summary) {
        CheckInWidget().updateAll(context)
    }

    // Lâu lâu (3 ngày một lần, khi chưa có widget) hiện khung chat gợi ý thêm widget, sau khi vào màn 1,5 giây
    var showWidgetTip by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (WidgetTip.shouldShow(context)) {
            delay(WIDGET_TIP_DELAY_MS)
            WidgetTip.markShown(context)
            showWidgetTip = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            displayName = viewModel.displayName,
            state = state,
            onCheckInClick = viewModel::checkIn,
            onRetryClick = viewModel::loadSummary,
            onRelativesClick = onRelativesClick,
            morningReminderTime = ReminderSettings.timeOf(context, ReminderType.MORNING), // giờ người dùng đã chọn
        )
        // Khung gợi ý nổi phía trên, ngay dưới lời chào (chỗ trống giữa lời chào và câu hỏi)
        WidgetTipBubble(
            visible = showWidgetTip,
            canPin = remember { WidgetPinner.canPin(context) },
            onAddClick = {
                WidgetPinner.requestPin(context)
                showWidgetTip = false
            },
            onDismiss = { showWidgetTip = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(start = 24.dp, end = 24.dp, top = WIDGET_TIP_TOP_PADDING),
        )
    }

    // Có bản mới hơn (theo tài liệu config/app trên Firestore) thì hỏi người dùng có muốn tải không
    var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    LaunchedEffect(Unit) {
        availableUpdate = UpdateChecker.check(context)
    }
    availableUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = {
                UpdateChecker.remindLater(context)
                availableUpdate = null
            },
            title = { Text(text = stringResource(R.string.update_title)) },
            text = { Text(text = stringResource(R.string.update_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        UpdateChecker.openDownload(context, update)
                        availableUpdate = null
                    },
                ) {
                    Text(text = stringResource(R.string.update_now), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        UpdateChecker.remindLater(context)
                        availableUpdate = null
                    },
                ) {
                    Text(text = stringResource(R.string.update_later))
                }
            },
        )
    }
}

// Màn 09 · Trang chủ (Figma node 2:60)
@Composable
fun HomeScreen(
    displayName: String,
    state: HomeUiState,
    onCheckInClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRelativesClick: () -> Unit,
    modifier: Modifier = Modifier,
    morningReminderTime: LocalTime = ReminderType.MORNING.defaultTime,
) {
    // Tài khoản không có tên thì gọi là "bạn"
    val name = displayName.ifBlank { stringResource(R.string.home_default_name) }
    val today = remember { LocalDate.now() }
    val summary = state.summary
    // Ngày theo ngôn ngữ đang chọn: "Thứ Sáu, 23 tháng 10" hoặc "Friday, October 23" (mẫu ngày nằm trong strings.xml)
    val datePattern = stringResource(R.string.home_date_pattern)
    val locale = LocalConfiguration.current.locales[0]
    val formattedDate = remember(datePattern, locale) { today.format(DateTimeFormatter.ofPattern(datePattern, locale)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Lời chào theo buổi + tên, góc phải là nút đổi ngôn ngữ
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(greetingRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            LanguageButton()
        }

        Spacer(modifier = Modifier.weight(1f))

        // Chưa xác nhận: hỏi "Hôm nay bạn vẫn ổn chứ?".
        // Đã xác nhận: thay bằng một câu động viên chọn ngẫu nhiên (đổi mỗi lần mở app, giữ nguyên khi xoay màn hình)
        val isCheckedIn = summary?.checkedInTodayAt != null
        val encouragements = stringArrayResource(R.array.home_encouragements)
        val encouragementIndex = rememberSaveable { Random.nextInt(ENCOURAGEMENT_POOL_SIZE) }
        Text(
            text = if (isCheckedIn) {
                encouragements[encouragementIndex % encouragements.size]
            } else {
                stringResource(R.string.home_question)
            },
            // Câu động viên dài hơn nên chữ nhỏ hơn một chút
            style = if (isCheckedIn) {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            },
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when {
            // Đang tải: skeleton hình tròn đúng chỗ nút
            state.isLoading -> SkeletonBox(
                modifier = Modifier.size(CHECK_IN_OUTER_SIZE),
                shape = CircleShape,
            )

            // Tải lỗi: báo lỗi và cho thử lại
            summary == null -> {
                MessageText(messageRes = state.errorMessageRes, isError = true)
                TextButton(onClick = onRetryClick) {
                    Text(text = stringResource(R.string.home_retry))
                }
            }

            // Có dữ liệu: nút "Tôi vẫn ổn" và dòng thông tin bên dưới
            else -> {
                val checkedInAt = summary.checkedInTodayAt
                CheckInButton(
                    isCheckedIn = checkedInAt != null,
                    isCheckingIn = state.isCheckingIn,
                    celebrate = state.justCheckedIn,
                    onClick = onCheckInClick,
                )
                Text(
                    text = if (checkedInAt != null) {
                        stringResource(R.string.home_checked_in_info, checkedInAt.format(TIME_FORMATTER))
                    } else {
                        stringResource(R.string.home_reminder_info, morningReminderTime.format(TIME_FORMATTER))
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                MessageText(messageRes = state.errorMessageRes, isError = true)
                MessageText(messageRes = state.infoMessageRes, isError = false)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Hai thẻ thống kê
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isLoading) {
                SkeletonBox(
                    modifier = Modifier.weight(1f).height(STAT_CARD_HEIGHT),
                    shape = RoundedCornerShape(16.dp),
                )
                SkeletonBox(
                    modifier = Modifier.weight(1f).height(STAT_CARD_HEIGHT),
                    shape = RoundedCornerShape(16.dp),
                )
            } else if (summary != null) {
                StatCard(
                    value = summary.streakDays.toString(),
                    label = stringResource(R.string.home_streak_label),
                    modifier = Modifier.weight(1f),
                )
                // Chạm vào để mở tab Người thân
                StatCard(
                    value = state.followerCount.toString(),
                    label = stringResource(R.string.home_relatives_label),
                    modifier = Modifier.weight(1f),
                    onClick = onRelativesClick,
                )
            }
        }
    }
}

// Nút tròn lớn "Tôi vẫn ổn": vòng ngoài xanh nhạt, nút trong xanh đậm có bóng.
// Khi chưa xác nhận, nút "thở" để mời người dùng bấm:
//  - vòng xanh nhạt phồng lên, thu lại nhẹ nhàng;
//  - một làn sóng lan ra từ nút rồi mờ dần (giống hiệu ứng ripple/pulse).
// Đã xác nhận hoặc đang gửi thì đứng yên.
// celebrate = true (vừa gửi thành công): chạy hiệu ứng một lần — sóng lớn bung ra, nút nảy lên rồi về chỗ.
@Composable
private fun CheckInButton(
    isCheckedIn: Boolean,
    isCheckingIn: Boolean,
    celebrate: Boolean,
    onClick: () -> Unit,
) {
    // Hiệu ứng "đã gửi": burst đi từ 0 đến 1 (sóng lan ra và tan), bounce là độ phóng của nút
    val burst = remember { Animatable(0f) }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(celebrate) {
        if (!celebrate) return@LaunchedEffect
        launch {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(durationMillis = CELEBRATE_DURATION_MS, easing = FastOutSlowInEasing))
        }
        bounce.animateTo(BOUNCE_SCALE, tween(durationMillis = BOUNCE_UP_MS))
        bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    val isPulsing = !isCheckedIn && !isCheckingIn
    val transition = rememberInfiniteTransition(label = "checkInPulse")
    // Vòng xanh nhạt: to dần rồi nhỏ dần, lặp lại
    val haloScale by transition.animateFloat(
        initialValue = HALO_MIN_SCALE,
        targetValue = HALO_MAX_SCALE,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = BREATH_DURATION_MS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "haloScale",
    )
    // Làn sóng: tiến độ 0 → 1 rồi bắt đầu lại từ đầu
    val rippleProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = RIPPLE_DURATION_MS, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rippleProgress",
    )
    val rippleColor = MaterialTheme.colorScheme.primary.copy(alpha = RIPPLE_ALPHA)

    Box(
        modifier = Modifier.size(CHECK_IN_OUTER_SIZE),
        contentAlignment = Alignment.Center,
    ) {
        if (isPulsing) {
            // Làn sóng: bắt đầu nấp sau vòng xanh nhạt, lan rộng ra ngoài và mờ dần đến khi biến mất
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val scale = RIPPLE_START_SCALE + (RIPPLE_END_SCALE - RIPPLE_START_SCALE) * rippleProgress
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - rippleProgress
                    }
                    .clip(CircleShape)
                    .background(rippleColor),
            )
        }
        if (burst.value > 0f && burst.value < 1f) {
            // Sóng lớn khi vừa gửi xong: đậm hơn, lan xa hơn sóng thường và chỉ chạy một lần
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val scale = 1f + (BURST_END_SCALE - 1f) * burst.value
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - burst.value
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = BURST_ALPHA)),
            )
        }
        // Vòng xanh nhạt quanh nút
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val scale = if (isPulsing) haloScale else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
        )
        Column(
            modifier = Modifier
                .size(CHECK_IN_BUTTON_SIZE)
                .graphicsLayer {
                    scaleX = bounce.value
                    scaleY = bounce.value
                }
                .shadow(elevation = 12.dp, shape = CircleShape, spotColor = MaterialTheme.colorScheme.primary)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(
                    enabled = !isCheckedIn && !isCheckingIn, // đã xác nhận hoặc đang gửi thì không bấm được
                    role = Role.Button,
                    onClick = onClick,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            if (isCheckingIn) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null, // chữ bên dưới đã mô tả nút
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = stringResource(
                        if (isCheckedIn) R.string.home_checked_in_button else R.string.home_check_in_button,
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

// Thẻ thống kê: số lớn ở trên, nhãn nhỏ ở dưới.
// onClick = null nghĩa là thẻ chỉ để xem, không bấm được.
@Composable
private fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Dòng thông báo (lỗi màu đỏ, thông tin màu xám); không có thông báo thì không hiện gì
@Composable
private fun MessageText(
    @StringRes messageRes: Int?,
    isError: Boolean,
) {
    if (messageRes == null) return
    Text(
        text = stringResource(messageRes),
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

// Chọn lời chào theo giờ hiện tại
@StringRes
private fun greetingRes(hour: Int = LocalTime.now().hour): Int = when (hour) {
    in MORNING_START_HOUR until AFTERNOON_START_HOUR -> R.string.home_greeting_morning
    in AFTERNOON_START_HOUR until EVENING_START_HOUR -> R.string.home_greeting_afternoon
    else -> R.string.home_greeting_evening
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HomeScreenPreview() {
    ALittleCareTheme {
        HomeScreen(
            displayName = "Minh",
            state = HomeUiState(
                isLoading = false,
                summary = CheckInSummary(checkedInTodayAt = null, streakDays = 12),
            ),
            onCheckInClick = {},
            onRetryClick = {},
            onRelativesClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HomeScreenLoadingPreview() {
    ALittleCareTheme {
        HomeScreen(
            displayName = "Minh",
            state = HomeUiState(), // isLoading = true → hiện skeleton
            onCheckInClick = {},
            onRetryClick = {},
            onRelativesClick = {},
        )
    }
}