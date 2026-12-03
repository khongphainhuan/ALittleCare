package com.nhuanmai.alittlecare.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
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
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.CheckInStatus
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.reminder.ReminderSettings
import com.nhuanmai.alittlecare.reminder.ReminderType
import com.nhuanmai.alittlecare.ui.theme.Blue
import com.nhuanmai.alittlecare.ui.theme.BlueLight
import com.nhuanmai.alittlecare.ui.theme.Border
import com.nhuanmai.alittlecare.ui.theme.Danger
import com.nhuanmai.alittlecare.ui.theme.Success
import com.nhuanmai.alittlecare.ui.theme.TextPrimary
import com.nhuanmai.alittlecare.ui.theme.TextSecondary
import com.nhuanmai.alittlecare.ui.theme.Warning
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val TAG = "CheckInWidget"
private const val HOURS_PER_DAY = 24

// Độ nhạt của nền nút tích khi chưa xác nhận
private const val LIGHT_ALPHA = 0.12f

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// Ba cỡ widget. Android chọn cỡ lớn nhất vừa với khung người dùng kéo;
// khung nhỏ hơn cả cỡ TINY thì vẫn dùng TINY.
private val TINY = DpSize(56.dp, 56.dp)     // 1×1: chỉ còn nút tích tròn
private val ROW = DpSize(200.dp, 56.dp)     // 3×1, 4×1: thanh ngang như cũ
private val TALL = DpSize(200.dp, 150.dp)   // kéo cao từ 2 hàng: thêm danh sách người thân

// Chiều cao phần thanh ngang khi nằm trên cùng của cỡ TALL
private val HEADER_HEIGHT = 64.dp

// Ảnh đại diện người thân trong danh sách
private val AVATAR_SIZE = 30.dp

// Các trạng thái widget có thể hiện
private sealed interface WidgetState {
    data object SignedOut : WidgetState                      // chưa đăng nhập → chạm để mở app
    data object Pending : WidgetState                        // chưa xác nhận → chấm vàng
    data class Late(val hoursLeft: Int) : WidgetState        // từ 21:00 chưa xác nhận → chấm đỏ
    data class CheckedIn(val time: LocalTime) : WidgetState  // đã xác nhận → nút tô đầy
}

// Toàn bộ dữ liệu widget cần vẽ.
// relatives = null nghĩa là đọc lỗi (mất mạng lâu, chưa có bản lưu trên máy).
private data class WidgetData(
    val state: WidgetState,
    val relatives: List<Connection>?,
    val today: LocalDate,
)

// Màn 15 · Widget màn hình chính (Figma node 2:467).
// Kéo nhỏ còn nút tích; cỡ thường là thanh ngang 4×1; kéo cao thì thêm danh sách người thân đã ổn hay chưa.
class CheckInWidget : GlanceAppWidget() {

    // Responsive: Android vẽ sẵn cả 3 cỡ, người dùng kéo đến đâu thì hiện cỡ phù hợp ngay, không phải tải lại
    override val sizeMode = SizeMode.Responsive(setOf(TINY, ROW, TALL))

    // Android gọi hàm này mỗi khi cần vẽ lại widget (thêm widget, 30 phút một lần, khi app gọi update)
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadData(context)
        provideContent { WidgetContent(data) }
    }

    private suspend fun loadData(context: Context): WidgetData {
        val today = LocalDate.now()
        if (AuthRepository().currentUser == null) {
            return WidgetData(state = WidgetState.SignedOut, relatives = emptyList(), today = today)
        }
        return WidgetData(state = loadState(context), relatives = loadRelatives(today), today = today)
    }

    // Đọc trạng thái hôm nay của mình (mất mạng thì Firestore trả bản lưu trên máy)
    private suspend fun loadState(context: Context): WidgetState {
        val checkedInAt = try {
            CheckInRepository().getSummary().checkedInTodayAt
        } catch (e: Exception) {
            Log.w(TAG, "Không đọc được trạng thái hôm nay", e)
            null
        }
        val now = LocalTime.now()
        return when {
            checkedInAt != null -> WidgetState.CheckedIn(checkedInAt)
            // Mốc "sắp hết ngày" trùng giờ nhắc buổi tối (người dùng đổi được trong Cài đặt)
            !now.isBefore(ReminderSettings.timeOf(context, ReminderType.EVENING)) -> WidgetState.Late(hoursLeft = HOURS_PER_DAY - now.hour)
            else -> WidgetState.Pending
        }
    }

    // Người thân đã theo dõi nhau, ai cần quan tâm nhất (bỏ lỡ, chưa xác nhận) xếp lên đầu
    private suspend fun loadRelatives(today: LocalDate): List<Connection>? = try {
        RelativeRepository().getConnections()
            .filter { it.status == ConnectionStatus.ACCEPTED }
            .sortedBy { urgencyOrder(it.checkInStatus(today)) }
    } catch (e: Exception) {
        Log.w(TAG, "Không đọc được danh sách người thân", e)
        null
    }
}

// Android tìm widget qua receiver này (khai báo trong AndroidManifest.xml)
class CheckInWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CheckInWidget()
}

// Chọn bố cục theo cỡ Android đang vẽ
@Composable
private fun WidgetContent(data: WidgetData) {
    val size = LocalSize.current
    when {
        size.height >= TALL.height && size.width >= TALL.width -> TallWidget(data)
        size.width >= ROW.width -> RowWidget(state = data.state)
        else -> TinyWidget(state = data.state)
    }
}

// Cỡ 1×1: chỉ có nút tích tròn trên nền trắng (chưa đăng nhập thì là trái tim, chạm để mở app)
@Composable
private fun TinyWidget(state: WidgetState) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(Color.White)
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center,
    ) {
        if (state == WidgetState.SignedOut) {
            Image(
                provider = ImageProvider(R.drawable.ic_heart),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(Blue)),
                modifier = GlanceModifier.size(26.dp),
            )
        } else {
            CheckButton(state = state, accentColor = accentOf(state), size = 44.dp)
        }
    }
}

// Cỡ thanh ngang (như trước): chữ bên trái, nút tích bên phải
@Composable
private fun RowWidget(state: WidgetState) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(40.dp)
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        StatusRow(state = state)
    }
}

// Cỡ cao: thanh trạng thái của mình ở trên, danh sách người thân bên dưới
@Composable
private fun TallWidget(data: WidgetData) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = GlanceModifier.fillMaxWidth().height(HEADER_HEIGHT),
            contentAlignment = Alignment.CenterStart,
        ) {
            StatusRow(state = data.state)
        }
        if (data.state == WidgetState.SignedOut) return@Column

        // Đường kẻ mảnh ngăn cách
        Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(Border)) {}
        Spacer(modifier = GlanceModifier.height(8.dp))
        Text(
            text = context.getString(R.string.widget_relatives_title),
            style = TextStyle(color = ColorProvider(TextSecondary), fontSize = 12.sp, fontWeight = FontWeight.Medium),
        )
        Spacer(modifier = GlanceModifier.height(6.dp))

        val relatives = data.relatives
        when {
            relatives == null -> HintText(context.getString(R.string.widget_relatives_error))
            relatives.isEmpty() -> HintText(context.getString(R.string.widget_relatives_empty))
            // Danh sách dài thì cuộn được ngay trên màn hình chính
            // defaultWeight = chiếm đúng phần còn lại bên dưới, không tràn lên trên đè tiêu đề
            else -> LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(relatives) { relative ->
                    RelativeRow(relative = relative, today = data.today)
                }
            }
        }
    }
}

// Chấm trạng thái + tên app + câu chính + dòng phụ, nút tích bên phải
@Composable
private fun StatusRow(state: WidgetState) {
    val context = LocalContext.current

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
            .fillMaxWidth()
            .clickable(actionStartActivity<MainActivity>()), // chạm vào chữ thì mở app
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            // Dòng nhỏ: chấm màu + tên ngắn của app
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(color = dotColor)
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
            CheckButton(state = state, accentColor = accentOf(state), size = 52.dp)
        }
    }
}

// Một người thân: ảnh đại diện có vòng màu trạng thái, tên (kèm "Mẹ", "Ba"... nếu có) bên trái, tình trạng bên phải
@Composable
private fun RelativeRow(relative: Connection, today: LocalDate) {
    val context = LocalContext.current
    val status = relative.checkInStatus(today)
    // Widget nhỏ nên chỉ hiện tên gọi ("Nhuận"), người chưa tách họ/tên thì hiện tên đầy đủ như cũ
    val name = (relative.givenName ?: relative.name).ifBlank { context.getString(R.string.relative_default_name) }
    val label = relative.label

    val color = relativeColor(status)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Ảnh đại diện tròn, vòng ngoài là màu trạng thái (thay cho chấm màu)
        Image(
            provider = ImageProvider(
                WidgetAvatar.render(
                    photo = relative.photo,
                    name = name,
                    ringColor = color.toArgb(),
                    fillColor = lightOf(color).toArgb(),
                ),
            ),
            contentDescription = null,
            modifier = GlanceModifier.size(AVATAR_SIZE),
        )
        Spacer(modifier = GlanceModifier.width(10.dp))
        Text(
            text = if (label != null) "$name · $label" else name,
            style = TextStyle(color = ColorProvider(TextPrimary), fontSize = 14.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        // Viên thuốc màu: chữ đậm trên nền cùng màu pha nhạt
        Box(
            modifier = GlanceModifier
                .cornerRadius(10.dp)
                .background(lightOf(color))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = relativeStatusText(context, relative, status, today),
                style = TextStyle(color = ColorProvider(color), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        style = TextStyle(color = ColorProvider(TextSecondary), fontSize = 13.sp),
    )
}

// Chấm tròn nhỏ 8dp
@Composable
private fun Dot(color: Color) {
    Box(modifier = GlanceModifier.size(8.dp).cornerRadius(4.dp).background(color)) {}
}

// Nút tích tròn: chưa xác nhận = vòng viền + nền nhạt, bấm được; đã xác nhận = tô đầy, không bấm nữa
@Composable
private fun CheckButton(state: WidgetState, accentColor: Color, size: Dp) {
    val isCheckedIn = state is WidgetState.CheckedIn
    // Glance chưa có viền, nên vẽ vòng viền bằng 2 hình tròn lồng nhau (vòng trong nhỏ hơn 4dp)
    val outerModifier = GlanceModifier.size(size).cornerRadius(size / 2).background(accentColor)
    val innerSize = size - 4.dp
    Box(
        modifier = if (isCheckedIn) outerModifier else outerModifier.clickable(actionRunCallback<CheckInAction>()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(innerSize)
                .cornerRadius(innerSize / 2)
                .background(if (isCheckedIn) accentColor else lightOf(accentColor)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_check),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(if (isCheckedIn) Color.White else accentColor)),
                modifier = GlanceModifier.size(size / 2),
            )
        }
    }
}

// Màu nút tích: đỏ khi sắp hết ngày, còn lại là xanh
private fun accentOf(state: WidgetState): Color = if (state is WidgetState.Late) Danger else Blue

// Màu trạng thái người thân (kiểu đèn giao thông, giống tab Người thân trong app):
// xanh lá = ổn, vàng = hôm nay chưa xác nhận, đỏ = bỏ lỡ, xám = chưa có dữ liệu.
// Trạng thái của chính mình (nút tích) vẫn giữ màu xanh chủ đạo để không lẫn với người thân.
private fun relativeColor(status: CheckInStatus): Color = when (status) {
    CheckInStatus.OK -> Success
    CheckInStatus.PENDING -> Warning
    CheckInStatus.MISSED -> Danger
    CheckInStatus.NO_DATA -> TextSecondary
}

// Thứ tự ưu tiên khi xếp danh sách: người cần quan tâm nhất lên đầu
private fun urgencyOrder(status: CheckInStatus): Int = when (status) {
    CheckInStatus.MISSED -> 0
    CheckInStatus.PENDING -> 1
    CheckInStatus.NO_DATA -> 2
    CheckInStatus.OK -> 3
}

// Dùng lại đúng câu chữ của tab Người thân trong app cho thống nhất
private fun relativeStatusText(context: Context, relative: Connection, status: CheckInStatus, today: LocalDate): String =
    when (status) {
        CheckInStatus.OK -> {
            val time = relative.lastCheckIn?.time
            if (time != null) {
                context.getString(R.string.following_status_ok_at, time.format(TIME_FORMATTER))
            } else {
                context.getString(R.string.following_status_ok)
            }
        }
        CheckInStatus.PENDING -> context.getString(R.string.widget_status_pending) // bản ngắn cho vừa widget
        CheckInStatus.MISSED -> {
            val days = relative.missedDays(today)
            if (days <= 1) {
                context.getString(R.string.following_status_missed_one)
            } else {
                context.getString(R.string.following_status_missed_many, days)
            }
        }
        CheckInStatus.NO_DATA -> context.getString(R.string.following_status_no_data)
    }

// Màu nhạt trên nền trắng (pha màu nhấn với trắng); xanh dùng đúng màu BlueLight của thiết kế
private fun lightOf(color: Color): Color =
    if (color == Blue) BlueLight else color.copy(alpha = LIGHT_ALPHA).compositeOverWhite()

private fun Color.compositeOverWhite(): Color = Color(
    red = red * alpha + (1 - alpha),
    green = green * alpha + (1 - alpha),
    blue = blue * alpha + (1 - alpha),
)
