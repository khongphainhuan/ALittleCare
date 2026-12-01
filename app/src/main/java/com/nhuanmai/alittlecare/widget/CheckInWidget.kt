package com.nhuanmai.alittlecare.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.nhuanmai.alittlecare.MainActivity
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AuthRepository
import com.nhuanmai.alittlecare.data.CheckInRepository
import com.nhuanmai.alittlecare.reminder.ReminderType
import com.nhuanmai.alittlecare.ui.theme.Blue
import com.nhuanmai.alittlecare.ui.theme.BlueLight
import com.nhuanmai.alittlecare.ui.theme.Danger
import com.nhuanmai.alittlecare.ui.theme.TextPrimary
import com.nhuanmai.alittlecare.ui.theme.TextSecondary
import com.nhuanmai.alittlecare.ui.theme.Warning
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val TAG = "CheckInWidget"
private const val HOURS_PER_DAY = 24

// Độ nhạt của nền nút tích khi chưa xác nhận
private const val LIGHT_ALPHA = 0.12f

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// Các trạng thái widget có thể hiện
private sealed interface WidgetState {
    data object SignedOut : WidgetState                      // chưa đăng nhập → chạm để mở app
    data object Pending : WidgetState                        // chưa xác nhận → chấm vàng
    data class Late(val hoursLeft: Int) : WidgetState        // từ 21:00 chưa xác nhận → chấm đỏ
    data class CheckedIn(val time: LocalTime) : WidgetState  // đã xác nhận → nút tô đầy
}

// Màn 15 · Widget màn hình chính (Figma node 2:467): thanh ngang 4×1
// gồm chấm trạng thái, câu hỏi và nút tích tròn bấm được ngay trên màn hình chính.
class CheckInWidget : GlanceAppWidget() {

    // Android gọi hàm này mỗi khi cần vẽ lại widget (thêm widget, 30 phút một lần, khi app gọi update)
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadState()
        provideContent { WidgetContent(state) }
    }

    // Đọc trạng thái hôm nay từ Firestore (mất mạng thì Firestore trả bản lưu trên máy)
    private suspend fun loadState(): WidgetState {
        if (AuthRepository().currentUser == null) return WidgetState.SignedOut

        val checkedInAt = try {
            CheckInRepository().getSummary().checkedInTodayAt
        } catch (e: Exception) {
            Log.w(TAG, "Không đọc được trạng thái hôm nay", e)
            null
        }
        val now = LocalTime.now()
        return when {
            checkedInAt != null -> WidgetState.CheckedIn(checkedInAt)
            // Mốc "sắp hết ngày" trùng giờ nhắc buổi tối
            !now.isBefore(ReminderType.EVENING.time) -> WidgetState.Late(hoursLeft = HOURS_PER_DAY - now.hour)
            else -> WidgetState.Pending
        }
    }
}

// Android tìm widget qua receiver này (khai báo trong AndroidManifest.xml)
class CheckInWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CheckInWidget()
}

@Composable
private fun WidgetContent(state: WidgetState) {
    val context = LocalContext.current

    // Màu chấm và nội dung theo từng trạng thái
    val dotColor = when (state) {
        WidgetState.SignedOut -> TextSecondary
        WidgetState.Pending -> Warning
        is WidgetState.Late -> Danger
        is WidgetState.CheckedIn -> Blue
    }
    val title = when (state) {
        WidgetState.SignedOut -> context.getString(R.string.widget_title_signed_out)
        WidgetState.Pending -> context.getString(R.string.widget_title_pending)
        is WidgetState.Late -> context.getString(R.string.widget_title_late)
        is WidgetState.CheckedIn -> context.getString(R.string.widget_title_checked_in)
    }
    val subtitle: String? = when (state) {
        WidgetState.SignedOut, WidgetState.Pending -> null
        is WidgetState.Late -> context.getString(R.string.widget_subtitle_late, state.hoursLeft)
        is WidgetState.CheckedIn -> context.getString(R.string.widget_subtitle_checked_in, state.time.format(TIME_FORMATTER))
    }

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(40.dp)
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .clickable(actionStartActivity<MainActivity>()), // chạm vào chữ thì mở app
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            // Dòng nhỏ: chấm màu + tên ngắn của app
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = GlanceModifier.size(8.dp).cornerRadius(4.dp).background(dotColor)) {}
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = context.getString(R.string.widget_name),
                    style = TextStyle(color = ColorProvider(TextSecondary), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                )
            }
            Text(
                text = title,
                style = TextStyle(color = ColorProvider(TextPrimary), fontSize = 16.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = ColorProvider(if (state is WidgetState.Late) Danger else TextSecondary),
                        fontSize = 12.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
        if (state != WidgetState.SignedOut) {
            CheckButton(state = state, accentColor = if (state is WidgetState.Late) Danger else Blue)
        }
    }
}

// Nút tích tròn: chưa xác nhận = vòng viền + nền nhạt, bấm được; đã xác nhận = tô đầy, không bấm nữa
@Composable
private fun CheckButton(state: WidgetState, accentColor: Color) {
    val isCheckedIn = state is WidgetState.CheckedIn
    // Glance chưa có viền, nên vẽ vòng viền bằng 2 hình tròn lồng nhau
    val outerModifier = GlanceModifier.size(52.dp).cornerRadius(26.dp).background(accentColor)
    Box(
        modifier = if (isCheckedIn) outerModifier else outerModifier.clickable(actionRunCallback<CheckInAction>()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(48.dp)
                .cornerRadius(24.dp)
                .background(if (isCheckedIn) accentColor else lightOf(accentColor)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_check),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(if (isCheckedIn) Color.White else accentColor)),
                modifier = GlanceModifier.size(26.dp),
            )
        }
    }
}

// Màu nhạt trên nền trắng (pha màu nhấn với trắng); xanh dùng đúng màu BlueLight của thiết kế
private fun lightOf(color: Color): Color =
    if (color == Blue) BlueLight else color.copy(alpha = LIGHT_ALPHA).compositeOverWhite()

private fun Color.compositeOverWhite(): Color = Color(
    red = red * alpha + (1 - alpha),
    green = green * alpha + (1 - alpha),
    blue = blue * alpha + (1 - alpha),
)
