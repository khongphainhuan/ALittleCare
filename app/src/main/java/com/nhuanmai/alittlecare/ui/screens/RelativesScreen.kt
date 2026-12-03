package com.nhuanmai.alittlecare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.model.CheckInStatus
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.model.ConnectionStatus
import com.nhuanmai.alittlecare.model.LastCheckIn
import com.nhuanmai.alittlecare.ui.badgeText
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.PrimaryButton
import com.nhuanmai.alittlecare.ui.components.SecondaryButton
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import com.nhuanmai.alittlecare.ui.theme.Danger
import com.nhuanmai.alittlecare.ui.theme.Success
import com.nhuanmai.alittlecare.ui.theme.TextSecondary
import com.nhuanmai.alittlecare.ui.theme.Warning
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Số dòng skeleton hiện lúc đang tải
private const val SKELETON_ROW_COUNT = 3

// Độ đậm của nền nhạt (ảnh tròn)
private const val TINT_ALPHA = 0.12f

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// Nối giao diện (RelativesScreen) với logic (RelativesViewModel)
@Composable
fun RelativesRoute(
    onInviteClick: () -> Unit,
    onEnterCodeClick: () -> Unit,
    onChatsClick: () -> Unit,
    onPersonClick: (uid: String) -> Unit,
    viewModel: RelativesViewModel = viewModel(),
) {
    // Mỗi lần mở tab (kể cả khi quay lại từ màn Nhập mã) thì tải lại để thấy lời mời mới
    LaunchedEffect(Unit) { viewModel.loadConnections() }

    // Chấm "tin mới" trên biểu tượng trò chuyện: chỉ lắng nghe khi đang ở tab này
    DisposableEffect(Unit) {
        viewModel.startListeningChats()
        onDispose { viewModel.stopListeningChats() }
    }

    val state = viewModel.uiState
    RelativesScreen(
        state = state,
        onAcceptClick = viewModel::accept,
        onDeclineClick = viewModel::decline,
        onRemoveClick = viewModel::askRemove,
        onInviteClick = onInviteClick,
        onEnterCodeClick = onEnterCodeClick,
        onChatsClick = onChatsClick,
        onPersonClick = { connection -> onPersonClick(connection.uid) },
        onRetryClick = viewModel::loadConnections,
    )

    // Hộp thoại hỏi lại trước khi huỷ theo dõi
    state.pendingRemoval?.let { connection ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRemove,
            title = { Text(text = stringResource(R.string.relatives_remove_title, displayName(connection))) },
            text = { Text(text = stringResource(R.string.relatives_remove_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRemove) {
                    Text(text = stringResource(R.string.relatives_remove_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRemove) {
                    Text(text = stringResource(R.string.relatives_remove_cancel))
                }
            },
        )
    }
}

// Tab Người thân (Figma 13 + 17, theo kiểu Locket): lời mời chờ mình ở trên, người thân ở dưới.
// Theo dõi là hai chiều: đồng ý lời mời thì hai người cùng thấy tình trạng của nhau.
@Composable
fun RelativesScreen(
    state: RelativesUiState,
    onAcceptClick: (Connection) -> Unit,
    onDeclineClick: (Connection) -> Unit,
    onRemoveClick: (Connection) -> Unit,
    onInviteClick: () -> Unit,
    onEnterCodeClick: () -> Unit,
    onChatsClick: () -> Unit,
    onPersonClick: (Connection) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val connections = state.connections

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Tiêu đề, bên phải là biểu tượng trò chuyện (giống Locket); có tin mới thì hiện chấm đỏ
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.relatives_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            // Biểu tượng trò chuyện trong vòng tròn xanh nhạt (giống nút Gọi ở màn Trò chuyện)
            IconButton(
                onClick = onChatsClick,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                BadgedBox(
                    badge = {
                        if (state.totalUnread > 0) Badge { Text(text = badgeText(state.totalUnread)) }
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chat),
                        contentDescription = stringResource(R.string.chat_list_title),
                    )
                }
            }
        }

        // Lỗi khi thao tác (đồng ý, từ chối...) hiện ngay dưới tiêu đề, danh sách vẫn giữ nguyên
        if (connections != null) {
            state.errorMessageRes?.let { messageRes ->
                Text(
                    text = stringResource(messageRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(SKELETON_ROW_COUNT) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth().height(76.dp), shape = RoundedCornerShape(16.dp))
                    }
                }

                connections == null -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    state.errorMessageRes?.let { messageRes ->
                        Text(
                            text = stringResource(messageRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                    TextButton(onClick = onRetryClick) {
                        Text(text = stringResource(R.string.home_retry))
                    }
                }

                connections.isEmpty() -> Text(
                    text = stringResource(R.string.relatives_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Một LazyColumn chứa cả 2 phần; key = uid để Compose nhận đúng dòng khi danh sách đổi
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.received.isNotEmpty()) {
                        item(key = "header_requests") { SectionHeader(R.string.relatives_section_requests) }
                        items(items = state.received, key = { it.uid }) { connection ->
                            RequestRow(
                                connection = connection,
                                isBusy = state.busyUid == connection.uid,
                                onAcceptClick = { onAcceptClick(connection) },
                                onDeclineClick = { onDeclineClick(connection) },
                            )
                        }
                    }
                    if (state.others.isNotEmpty()) {
                        item(key = "header_relatives") { SectionHeader(R.string.relatives_section_people) }
                        items(items = state.others, key = { it.uid }) { connection ->
                            PersonRow(
                                connection = connection,
                                today = today,
                                isBusy = state.busyUid == connection.uid,
                                unreadCount = state.unreadCounts[connection.uid] ?: 0,
                                onClick = { onPersonClick(connection) },
                                // Lời mời đã gửi thì huỷ luôn; người đã kết nối thì hỏi lại trước
                                onRemoveClick = {
                                    if (connection.status == ConnectionStatus.SENT) {
                                        onDeclineClick(connection)
                                    } else {
                                        onRemoveClick(connection)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        PrimaryButton(
            text = stringResource(R.string.relatives_invite_button),
            onClick = onInviteClick,
        )
        SecondaryButton(
            text = stringResource(R.string.relatives_enter_code_button),
            onClick = onEnterCodeClick,
        )
    }
}

@Composable
private fun SectionHeader(textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// Lời mời chờ mình: tên + "muốn theo dõi bạn" + 2 nút Đồng ý / Từ chối
@Composable
private fun RequestRow(
    connection: Connection,
    isBusy: Boolean,
    onAcceptClick: () -> Unit,
    onDeclineClick: () -> Unit,
) {
    CardRow(borderColor = MaterialTheme.colorScheme.primary) {
        PersonAvatar(name = displayName(connection), photo = connection.photo)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                NameText(connection = connection)
                Text(
                    text = stringResource(R.string.relatives_request_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    text = stringResource(R.string.relatives_accept),
                    isFilled = true,
                    enabled = !isBusy,
                    onClick = onAcceptClick,
                )
                PillButton(
                    text = stringResource(R.string.relatives_decline),
                    isFilled = false,
                    enabled = !isBusy,
                    onClick = onDeclineClick,
                )
            }
        }
    }
}

// Người đã kết nối (chấm trạng thái) hoặc lời mời đã gửi ("Chờ xác nhận"), kèm nút ✕
@Composable
private fun PersonRow(
    connection: Connection,
    today: LocalDate,
    isBusy: Boolean,
    unreadCount: Int,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    val isPending = connection.status == ConnectionStatus.SENT
    val checkInStatus = connection.checkInStatus(today)
    val color = if (isPending) TextSecondary else statusColor(checkInStatus)

    CardRow(
        borderColor = if (!isPending && checkInStatus == CheckInStatus.MISSED) color else MaterialTheme.colorScheme.outline,
        onClick = if (isPending) null else onClick, // người đã theo dõi nhau: chạm để mở trò chuyện
    ) {
        PersonAvatar(
            name = displayName(connection),
            photo = connection.photo,
            backgroundColor = color.copy(alpha = TINT_ALPHA),
            contentColor = color,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NameText(connection = connection)
            if (isPending) {
                Text(
                    text = stringResource(R.string.relatives_status_pending),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Warning,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Warning.copy(alpha = TINT_ALPHA))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            } else {
                // Viên thuốc màu: chữ đậm trên nền cùng màu pha nhạt (giống widget)
                Text(
                    text = statusText(connection, checkInStatus, today),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(color.copy(alpha = TINT_ALPHA))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        // Số tin nhắn chưa đọc từ người này: số đỏ cuối dòng, quá 9 thì hiện "9+"
        if (unreadCount > 0) {
            UnreadBadge(count = unreadCount)
        }
        IconButton(onClick = onRemoveClick, enabled = !isBusy) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(
                    if (isPending) R.string.relatives_cancel_request else R.string.relatives_remove_confirm,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Huy hiệu đỏ tròn có số tin chưa đọc (dùng chung với danh sách trò chuyện)
@Composable
internal fun UnreadBadge(count: Int) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = badgeText(count),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onError,
        )
    }
}

// Tên + nhãn quan hệ nếu có, ví dụ "Mai Nhun · Mẹ"
@Composable
private fun NameText(connection: Connection) {
    val name = displayName(connection)
    Text(
        text = connection.label?.let { "$name · $it" } ?: name,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

// Khung thẻ trắng bo góc dùng chung cho các dòng.
// content thuộc RowScope để các phần bên trong dùng được Modifier.weight
@Composable
private fun CardRow(
    borderColor: Color,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        content()
    }
}

// Nút nhỏ dạng viên thuốc (Đồng ý = nền xanh, Từ chối = viền)
@Composable
private fun PillButton(text: String, isFilled: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = if (isFilled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.primary, shape = CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
internal fun displayName(connection: Connection): String =
    connection.name.ifBlank { stringResource(R.string.relative_default_name) }

// Màu theo tình trạng (kiểu đèn giao thông, giống widget):
// xanh lá = ổn, vàng = hôm nay chưa xác nhận, đỏ = đã bỏ lỡ, xám = chưa có dữ liệu
internal fun statusColor(status: CheckInStatus): Color = when (status) {
    CheckInStatus.OK -> Success
    CheckInStatus.PENDING -> Warning
    CheckInStatus.MISSED -> Danger
    CheckInStatus.NO_DATA -> TextSecondary
}

@Composable
internal fun statusText(connection: Connection, status: CheckInStatus, today: LocalDate): String =
    when (status) {
        CheckInStatus.OK -> {
            val time = connection.lastCheckIn?.time
            if (time != null) {
                stringResource(R.string.following_status_ok_at, time.format(TIME_FORMATTER))
            } else {
                stringResource(R.string.following_status_ok)
            }
        }
        CheckInStatus.PENDING -> stringResource(R.string.following_status_pending)
        CheckInStatus.MISSED -> {
            val days = connection.missedDays(today)
            if (days <= 1) {
                stringResource(R.string.following_status_missed_one)
            } else {
                stringResource(R.string.following_status_missed_many, days)
            }
        }
        CheckInStatus.NO_DATA -> stringResource(R.string.following_status_no_data)
    }

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RelativesScreenPreview() {
    val today = LocalDate.now()
    ALittleCareTheme {
        RelativesScreen(
            state = RelativesUiState(
                isLoading = false,
                connections = listOf(
                    Connection("1", "Hà", "bạn thân", null, ConnectionStatus.RECEIVED, lastCheckIn = null),
                    Connection("2", "Mẹ", null, null, ConnectionStatus.ACCEPTED, LastCheckIn(today, LocalTime.of(7, 42))),
                    Connection("3", "Ông nội", null, null, ConnectionStatus.ACCEPTED, LastCheckIn(today.minusDays(2), null)),
                    Connection("4", "Lan", null, null, ConnectionStatus.SENT, lastCheckIn = null),
                ),
            ),
            onAcceptClick = {},
            onDeclineClick = {},
            onRemoveClick = {},
            onInviteClick = {},
            onEnterCodeClick = {},
            onChatsClick = {},
            onPersonClick = {},
            onRetryClick = {},
        )
    }
}
