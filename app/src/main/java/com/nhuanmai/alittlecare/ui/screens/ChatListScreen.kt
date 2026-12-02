package com.nhuanmai.alittlecare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.model.ChatSummary
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.model.LastCheckIn
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val SKELETON_ROW_COUNT = 3
private const val AVATAR_TINT_ALPHA = 0.12f
private val CHAT_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val CHAT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

@Composable
fun ChatListRoute(
    onBackClick: () -> Unit,
    onChatClick: (uid: String) -> Unit,
    viewModel: ChatListViewModel = viewModel(),
) {
    ChatListScreen(
        state = viewModel.uiState,
        onBackClick = onBackClick,
        onChatClick = { item -> onChatClick(item.relative.uid) },
        onRetryClick = viewModel::load,
    )
}

// Danh sách trò chuyện (mở từ biểu tượng ở góc trên tab Người thân, giống Locket)
@Composable
fun ChatListScreen(
    state: ChatListUiState,
    onBackClick: () -> Unit,
    onChatClick: (ChatListItem) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val items = state.items

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.common_back),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = stringResource(R.string.chat_list_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )

        when {
            state.isLoading -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(SKELETON_ROW_COUNT) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(72.dp), shape = RoundedCornerShape(16.dp))
                }
            }

            state.relatives == null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                state.errorMessageRes?.let { messageRes ->
                    Text(
                        text = stringResource(messageRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(onClick = onRetryClick) {
                    Text(text = stringResource(R.string.home_retry))
                }
            }

            items.isEmpty() -> Text(
                text = stringResource(R.string.chat_list_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items = items, key = { it.relative.uid }) { item ->
                    ChatRow(item = item, today = today, onClick = { onChatClick(item) })
                }
            }
        }
    }
}

// Một cuộc trò chuyện: ảnh (màu theo tình trạng check-in), tên, tin cuối, giờ, chấm tin mới
@Composable
private fun ChatRow(item: ChatListItem, today: LocalDate, onClick: () -> Unit) {
    val relative = item.relative
    val summary = item.summary
    val color = statusColor(relative.checkInStatus(today))
    val isUnread = summary?.isUnread == true
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PersonAvatar(
            name = displayName(relative),
            photo = relative.photo,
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
                text = previewText(summary),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (isUnread) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            summary?.lastAt?.let { lastAt ->
                Text(
                    text = formatChatTime(lastAt, today),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isUnread) {
                UnreadBadge(count = summary?.unreadCount ?: 0)
            }
        }
    }
}

// "Bạn: ..." nếu tin cuối là của mình; chưa nhắn lần nào thì gợi ý bắt đầu
@Composable
private fun previewText(summary: ChatSummary?): String {
    val lastText = summary?.lastText ?: return stringResource(R.string.chat_list_no_message)
    return if (summary.isLastFromMe) stringResource(R.string.chat_list_from_me, lastText) else lastText
}

// Hôm nay thì hiện giờ (15:44), ngày khác thì hiện ngày (01/12)
internal fun formatChatTime(instant: Instant, today: LocalDate): String {
    val dateTime = instant.atZone(ZoneId.systemDefault())
    return if (dateTime.toLocalDate() == today) {
        dateTime.format(CHAT_TIME_FORMATTER)
    } else {
        dateTime.format(CHAT_DATE_FORMATTER)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ChatListScreenPreview() {
    val today = LocalDate.now()
    val mom = Connection("1", "Mẹ", null, null, ConnectionStatus.ACCEPTED, LastCheckIn(today, LocalTime.of(7, 42)))
    val grandpa = Connection("2", "Ông nội", null, null, ConnectionStatus.ACCEPTED, LastCheckIn(today.minusDays(2), null))
    ALittleCareTheme {
        ChatListScreen(
            state = ChatListUiState(
                isLoading = false,
                relatives = listOf(mom, grandpa),
                summaries = mapOf(
                    "1" to ChatSummary("1", "Con nhớ ăn sáng nhé", isLastFromMe = false, lastAt = Instant.now(), unreadCount = 3),
                ),
            ),
            onBackClick = {},
            onChatClick = {},
            onRetryClick = {},
        )
    }
}
