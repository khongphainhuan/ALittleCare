package com.nhuanmai.alittlecare.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AnalyticsLogger
import com.nhuanmai.alittlecare.model.ChatMessage
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.model.LastCheckIn
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.LocalDate
import java.time.LocalTime

private const val AVATAR_TINT_ALPHA = 0.12f
private const val PILL_ALPHA = 0.12f

// Bong bóng chat rộng tối đa 280dp để câu dài tự xuống dòng
private val BUBBLE_MAX_WIDTH = 280.dp

// Hai tin cách nhau từ chừng này trở lên thì chèn dòng giờ ở giữa
private val TIME_SEPARATOR_GAP: Duration = Duration.ofHours(1)

// Trong vòng chừng này ngày thì ghi "x ngày trước", quá thì ghi ngày tháng
private const val RELATIVE_DAYS_LIMIT = 3L

private val SEPARATOR_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun ChatRoute(
    onBackClick: () -> Unit,
    viewModel: ChatViewModel = viewModel(),
) {
    val context = LocalContext.current
    ChatScreen(
        state = viewModel.uiState,
        myUid = viewModel.myUid,
        onBackClick = onBackClick,
        onCallClick = { phone -> callPhone(context, phone) },
        onDraftChange = viewModel::onDraftChange,
        onSendClick = { viewModel.send() },
        onSuggestionClick = { text -> viewModel.send(text) },
        onRetryClick = viewModel::load,
    )
}

// Mở trình quay số của điện thoại với số có sẵn: người dùng tự bấm gọi, app không cần xin quyền gọi điện
private fun callPhone(context: Context, phone: String?) {
    if (phone == null) {
        Toast.makeText(context, R.string.chat_no_phone, Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        AnalyticsLogger.logCallRelative()
    } catch (e: ActivityNotFoundException) {
        // Máy tính bảng không có ứng dụng gọi điện
        Toast.makeText(context, R.string.chat_no_dialer, Toast.LENGTH_SHORT).show()
    }
}

// Màn Trò chuyện với một người thân: thanh trên có ảnh, tên, tình trạng hôm nay và nút gọi điện;
// giữa là tin nhắn (mới nhất ở dưới); dưới cùng là ô nhập và nút gửi.
@Composable
fun ChatScreen(
    state: ChatUiState,
    myUid: String,
    onBackClick: () -> Unit,
    onCallClick: (phone: String?) -> Unit,
    onDraftChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val relative = state.relative

    // safeDrawingPadding gồm cả bàn phím: khi gõ, ô nhập được đẩy lên trên bàn phím
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        ChatTopBar(relative = relative, today = today, onBackClick = onBackClick, onCallClick = onCallClick)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            when {
                state.isLoading -> Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
                ) {
                    SkeletonBox(modifier = Modifier.widthIn(max = 200.dp).fillMaxWidth().height(40.dp), shape = RoundedCornerShape(18.dp))
                    SkeletonBox(
                        modifier = Modifier.align(Alignment.End).widthIn(max = 160.dp).fillMaxWidth().height(40.dp),
                        shape = RoundedCornerShape(18.dp),
                    )
                    SkeletonBox(modifier = Modifier.widthIn(max = 240.dp).fillMaxWidth().height(40.dp), shape = RoundedCornerShape(18.dp))
                }

                relative == null || (state.errorMessageRes != null && state.messages.isEmpty()) -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    state.errorMessageRes?.let { messageRes ->
                        Text(
                            text = stringResource(messageRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (relative != null || state.errorMessageRes != R.string.chat_error_not_connected) {
                        TextButton(onClick = onRetryClick) {
                            Text(text = stringResource(R.string.home_retry))
                        }
                    }
                }

                state.messages.isEmpty() -> EmptyChat(name = displayName(relative), onSuggestionClick = onSuggestionClick)

                // reverseLayout: tin mới nhất nằm sát ô nhập, danh sách tự bám đáy khi có tin mới.
                // Vì danh sách lật ngược nên duyệt từ tin mới nhất về tin cũ nhất, và dòng giờ
                // được thêm SAU tin nhắn trong code thì mới hiện PHÍA TRÊN tin nhắn trên màn hình.
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val messages = state.messages // xếp từ cũ đến mới
                    for (index in messages.indices.reversed()) {
                        val message = messages[index]
                        item(key = message.id) {
                            MessageBubble(message = message, isMine = message.senderUid == myUid)
                        }
                        if (needsTimeSeparator(previous = messages.getOrNull(index - 1), message = message)) {
                            item(key = "time_${message.id}") {
                                TimeSeparator(sentAt = message.sentAt ?: Instant.now(), today = today)
                            }
                        }
                    }
                }
            }
        }

        // Lỗi gửi tin hiện ngay trên ô nhập, tin nhắn cũ vẫn giữ nguyên
        if (state.errorMessageRes != null && state.messages.isNotEmpty()) {
            Text(
                text = stringResource(state.errorMessageRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        if (relative != null) {
            MessageInput(draft = state.draft, onDraftChange = onDraftChange, onSendClick = onSendClick)
        }
    }
}

// Thanh trên: nút quay lại, ảnh + tên + tình trạng hôm nay (viên thuốc màu), nút gọi điện
@Composable
private fun ChatTopBar(
    relative: Connection?,
    today: LocalDate,
    onBackClick: () -> Unit,
    onCallClick: (phone: String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.common_back),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (relative == null) {
            SkeletonBox(modifier = Modifier.weight(1f).height(40.dp), shape = RoundedCornerShape(12.dp))
            return@Row
        }
        val status = relative.checkInStatus(today)
        val color = statusColor(status)
        PersonAvatar(
            name = displayName(relative),
            photo = relative.photo,
            size = 40.dp,
            backgroundColor = color.copy(alpha = AVATAR_TINT_ALPHA),
            contentColor = color,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = displayName(relative),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = statusText(relative, status, today),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(color.copy(alpha = PILL_ALPHA))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        // Nút gọi: nền xanh nhạt; người kia chưa thêm số thì nút mờ đi và báo khi chạm
        IconButton(
            onClick = { onCallClick(relative.phone) },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (relative.phone != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_call),
                contentDescription = stringResource(R.string.chat_call),
            )
        }
    }
}

// Một tin nhắn: của mình nằm bên phải nền xanh, của người kia bên trái nền trắng viền xám
@Composable
private fun MessageBubble(message: ChatMessage, isMine: Boolean) {
    val shape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .widthIn(max = BUBBLE_MAX_WIDTH)
                .clip(shape)
                .background(if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                .then(
                    if (isMine) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape),
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

// Có cần dòng giờ phía trên tin này không: tin đầu tiên, sang ngày khác, hoặc cách tin trước từ 1 giờ trở lên
// (giờ nằm ở dòng này nên từng bong bóng không cần ghi giờ nữa, giống Locket)
private fun needsTimeSeparator(previous: ChatMessage?, message: ChatMessage): Boolean {
    if (previous == null) return true
    val previousAt = previous.sentAt ?: return false
    val sentAt = message.sentAt ?: return false // tin vừa gửi, máy chủ chưa ghi giờ: coi như liền mạch
    val zone = ZoneId.systemDefault()
    val isOtherDay = previousAt.atZone(zone).toLocalDate() != sentAt.atZone(zone).toLocalDate()
    return isOtherDay || Duration.between(previousAt, sentAt) >= TIME_SEPARATOR_GAP
}

// Dòng giờ ở giữa, chữ nhỏ màu xám:
//   hôm nay → "17:53 Hôm nay", hôm qua → "17:53 Hôm qua", 2–3 ngày → "17:53 · 2 ngày trước",
//   lâu hơn → "17:53 12 Th10" (khác năm thì thêm năm)
@Composable
private fun TimeSeparator(sentAt: Instant, today: LocalDate) {
    val locale = LocalConfiguration.current.locales[0]
    val dateTime = sentAt.atZone(ZoneId.systemDefault())
    val time = dateTime.format(SEPARATOR_TIME_FORMATTER)
    val daysAgo = ChronoUnit.DAYS.between(dateTime.toLocalDate(), today)
    val text = when {
        daysAgo <= 0L -> stringResource(R.string.chat_time_today, time)
        daysAgo == 1L -> stringResource(R.string.chat_time_yesterday, time)
        daysAgo <= RELATIVE_DAYS_LIMIT -> stringResource(R.string.chat_time_days_ago, time, daysAgo.toInt())
        dateTime.year == today.year ->
            dateTime.format(DateTimeFormatter.ofPattern(stringResource(R.string.chat_time_date_pattern), locale))
        else ->
            dateTime.format(DateTimeFormatter.ofPattern(stringResource(R.string.chat_time_date_year_pattern), locale))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp),
    )
}

// Chưa có tin nhắn: lời mời bắt đầu + vài câu hỏi thăm gợi sẵn, chạm là gửi luôn
@Composable
private fun EmptyChat(name: String, onSuggestionClick: (String) -> Unit) {
    val suggestions = listOf(
        stringResource(R.string.chat_suggestion_1),
        stringResource(R.string.chat_suggestion_2),
        stringResource(R.string.chat_suggestion_3),
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.chat_empty, name),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        suggestions.forEach { suggestion ->
            Text(
                text = suggestion,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { onSuggestionClick(suggestion) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

// Ô nhập tin nhắn (tối đa 4 dòng) và nút gửi tròn
@Composable
private fun MessageInput(draft: String, onDraftChange: (String) -> Unit, onSendClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            placeholder = { Text(text = stringResource(R.string.chat_input_placeholder)) },
            maxLines = 4,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onSendClick,
            enabled = draft.isNotBlank(),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_send),
                contentDescription = stringResource(R.string.chat_send),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ChatScreenPreview() {
    val today = LocalDate.now()
    ALittleCareTheme {
        ChatScreen(
            state = ChatUiState(
                isLoading = false,
                relative = Connection(
                    uid = "mom",
                    name = "Mẹ",
                    label = null,
                    photo = null,
                    status = ConnectionStatus.ACCEPTED,
                    lastCheckIn = LastCheckIn(today, LocalTime.of(7, 42)),
                    phone = "0901234567",
                ),
                messages = listOf(
                    ChatMessage("1", "mom", "Con ăn sáng chưa?", Instant.now()),
                    ChatMessage("2", "me", "Con ăn rồi mẹ ạ, hôm nay con vẫn ổn", Instant.now()),
                ),
            ),
            myUid = "me",
            onBackClick = {},
            onCallClick = {},
            onDraftChange = {},
            onSendClick = {},
            onSuggestionClick = {},
            onRetryClick = {},
        )
    }
}
