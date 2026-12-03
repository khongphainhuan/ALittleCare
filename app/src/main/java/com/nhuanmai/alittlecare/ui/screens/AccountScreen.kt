package com.nhuanmai.alittlecare.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.model.Profile
import com.nhuanmai.alittlecare.reminder.ReminderType
import com.nhuanmai.alittlecare.ui.components.LanguageButton
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.SecondaryButton
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import com.nhuanmai.alittlecare.ui.theme.Danger
import com.nhuanmai.alittlecare.ui.theme.Success
import com.nhuanmai.alittlecare.widget.WidgetPinner
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// Nối giao diện (AccountScreen) với logic (AccountViewModel)
@Composable
fun AccountRoute(
    onProfileClick: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: AccountViewModel = viewModel(),
) {
    val context = LocalContext.current

    // Mỗi lần mở tab (kể cả khi quay lại từ màn Hồ sơ) thì tải lại tên, ảnh và giờ nhắc
    LaunchedEffect(Unit) {
        viewModel.loadProfile()
        viewModel.loadReminderTimes(context)
    }

    // Đăng xuất xong thì báo ra ngoài để quay về màn Đăng nhập
    LaunchedEffect(viewModel.isSignedOut) {
        if (viewModel.isSignedOut) onSignedOut()
    }

    // Đã có widget chưa: kiểm tra lại mỗi khi quay về app (sau hộp thoại ghim widget của hệ thống)
    var isWidgetAdded by remember { mutableStateOf(WidgetPinner.isAdded(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isWidgetAdded = WidgetPinner.isAdded(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AccountScreen(
        profile = viewModel.profile,
        isWidgetAdded = isWidgetAdded,
        canPinWidget = remember { WidgetPinner.canPin(context) },
        onAddWidgetClick = { WidgetPinner.requestPin(context) },
        reminderTimes = viewModel.reminderTimes,
        reminderErrorRes = viewModel.reminderErrorRes,
        onReminderTimeChange = { type, time -> viewModel.setReminderTime(context, type, time) },
        onProfileClick = onProfileClick,
        onSignOutClick = { viewModel.signOut(context) },
        onDeleteAccountClick = viewModel::openDeleteDialog,
        deleteErrorRes = viewModel.deleteErrorRes,
    )

    // Hỏi lại 2 lần trước khi xoá: cảnh báo mất dữ liệu → "Bạn chắc chắn chứ?"
    when (viewModel.deleteStep) {
        DeleteStep.WARNING -> DeleteDialog(
            title = stringResource(R.string.account_delete_title),
            text = stringResource(R.string.account_delete_text),
            confirmText = stringResource(R.string.account_delete_next),
            dismissText = stringResource(R.string.profile_cancel),
            onConfirm = viewModel::askDeleteConfirmation,
            onDismiss = viewModel::closeDeleteDialog,
        )
        DeleteStep.CONFIRM -> DeleteDialog(
            title = stringResource(R.string.account_delete_sure_title),
            text = stringResource(R.string.account_delete_sure_text),
            confirmText = stringResource(R.string.account_delete_confirm),
            dismissText = stringResource(R.string.account_delete_no),
            onConfirm = { viewModel.deleteAccount(context) },
            onDismiss = viewModel::closeDeleteDialog,
        )
        DeleteStep.NONE -> Unit
    }

    // Đang xoá: hộp thoại chờ, không đóng được, để người dùng không thoát giữa chừng
    if (viewModel.isDeleting) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = stringResource(R.string.account_deleting))
                }
            },
        )
    }
}

// Tab Cài đặt: thông tin tài khoản, đổi giờ nhắc sáng/tối, Đăng xuất.
// Mốc báo người thân và Tạm vắng (màn 14 đầy đủ) để dành bản sau.
@Composable
fun AccountScreen(
    profile: Profile,
    isWidgetAdded: Boolean,
    canPinWidget: Boolean,
    onAddWidgetClick: () -> Unit,
    reminderTimes: Map<ReminderType, LocalTime>,
    @StringRes reminderErrorRes: Int?,
    onReminderTimeChange: (ReminderType, LocalTime) -> Unit,
    onProfileClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    @StringRes deleteErrorRes: Int?,
    modifier: Modifier = Modifier,
) {
    val name = profile.name.ifBlank { stringResource(R.string.home_default_name) }
    // Loại giờ nhắc đang mở hộp chọn giờ; null = không mở
    var editingType by remember { mutableStateOf<ReminderType?>(null) }

    // Nhiều thẻ nên cho cuộn được trên máy màn hình nhỏ
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.account_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Thẻ tài khoản: chạm vào để mở màn Hồ sơ (đổi tên, ảnh đại diện)
        CardRow(onClick = onProfileClick) {
            PersonAvatar(name = name, photo = profile.photo)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (profile.email.isNotBlank()) {
                    Text(
                        text = profile.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Thẻ giờ nhắc: mỗi dòng chạm vào để đổi giờ
        ReminderCard(
            reminderTimes = reminderTimes,
            onRowClick = { type -> editingType = type },
        )
        reminderErrorRes?.let { errorRes ->
            Text(
                text = stringResource(errorRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        // Thẻ widget: chưa có thì nút thêm một chạm; đã có thì báo "đã có"
        WidgetCard(isAdded = isWidgetAdded, canPin = canPinWidget, onAddClick = onAddWidgetClick)

        // Thẻ ngôn ngữ: chạm nút quả địa cầu để chọn Tiếng Việt / English
        CardRow {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.account_language_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.account_language_current),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LanguageButton()
        }

        // Thẻ cuối cùng: Xoá tài khoản. Cùng kiểu với các thẻ trên nhưng viền và chữ đỏ (không tô nền)
        CardRow(onClick = onDeleteAccountClick, borderColor = Danger) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.account_delete),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Danger,
                )
                Text(
                    text = stringResource(R.string.account_delete_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Danger,
            )
        }
        deleteErrorRes?.let { errorRes ->
            Text(
                text = stringResource(errorRes),
                style = MaterialTheme.typography.bodySmall,
                color = Danger,
            )
        }

        // Cột cuộn được nên không dùng weight; chừa một khoảng rồi đặt nút Đăng xuất (to nhất, luôn ở cuối)
        Spacer(modifier = Modifier.height(8.dp))

        SecondaryButton(
            text = stringResource(R.string.home_sign_out),
            onClick = onSignOutClick,
        )
    }

    // Hộp chọn giờ (smart cast: chỉ hiện khi đang sửa một loại giờ nhắc)
    editingType?.let { type ->
        ReminderTimeDialog(
            type = type,
            initialTime = reminderTimes[type] ?: type.defaultTime,
            onConfirm = { time ->
                onReminderTimeChange(type, time)
                editingType = null
            },
            onDismiss = { editingType = null },
        )
    }
}

// Hộp thoại hỏi lại khi xoá tài khoản: nút xác nhận chữ đỏ, đậm để thấy rõ đây là việc nguy hiểm
@Composable
private fun DeleteDialog(
    title: String,
    text: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText, color = Danger, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText)
            }
        },
    )
}

// Thẻ widget màn hình chính
@Composable
private fun WidgetCard(isAdded: Boolean, canPin: Boolean, onAddClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.account_widget_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(
                when {
                    isAdded -> R.string.account_widget_added
                    canPin -> R.string.account_widget_text
                    else -> R.string.widget_manual_hint
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = if (isAdded) Success else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!isAdded && canPin) {
            TextButton(onClick = onAddClick, modifier = Modifier.align(Alignment.End)) {
                Text(text = stringResource(R.string.account_widget_add), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// Thẻ giờ nhắc: tiêu đề, rồi hai dòng Sáng / Tối, mỗi dòng có giờ ở bên phải
@Composable
private fun ReminderCard(
    reminderTimes: Map<ReminderType, LocalTime>,
    onRowClick: (ReminderType) -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)) {
            Text(
                text = stringResource(R.string.account_reminder_label),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.account_reminder_deadline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ReminderType.entries.forEach { type ->
            ReminderRow(
                type = type,
                time = reminderTimes[type] ?: type.defaultTime,
                onClick = { onRowClick(type) },
            )
        }
    }
}

// Một dòng giờ nhắc: tên + giải thích bên trái, giờ (chữ xanh đậm) và mũi tên bên phải
@Composable
private fun ReminderRow(type: ReminderType, time: LocalTime, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(reminderLabelRes(type)),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(reminderHintRes(type)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = time.format(TIME_FORMATTER),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Hộp chọn giờ kiểu đồng hồ của Material 3, định dạng 24 giờ
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    type: ReminderType,
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(reminderLabelRes(type))) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(pickerState.hour, pickerState.minute)) }) {
                Text(text = stringResource(R.string.account_reminder_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.profile_cancel))
            }
        },
    )
}

@StringRes
private fun reminderLabelRes(type: ReminderType): Int = when (type) {
    ReminderType.MORNING -> R.string.account_reminder_morning
    ReminderType.EVENING -> R.string.account_reminder_evening
}

@StringRes
private fun reminderHintRes(type: ReminderType): Int = when (type) {
    ReminderType.MORNING -> R.string.account_reminder_morning_hint
    ReminderType.EVENING -> R.string.account_reminder_evening_hint
}

// Khung thẻ trắng viền xám dùng chung trong màn này; onClick = null thì thẻ chỉ để xem.
// content thuộc RowScope để các phần bên trong dùng được Modifier.weight
@Composable
private fun CardRow(
    onClick: (() -> Unit)? = null,
    borderColor: Color = MaterialTheme.colorScheme.outline, // thẻ Xoá tài khoản truyền màu đỏ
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
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        content()
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AccountScreenPreview() {
    ALittleCareTheme {
        AccountScreen(
            profile = Profile(name = "Minh", email = "minh@example.com", photo = null),
            isWidgetAdded = false,
            canPinWidget = true,
            onAddWidgetClick = {},
            reminderTimes = ReminderType.entries.associateWith { it.defaultTime },
            reminderErrorRes = null,
            onReminderTimeChange = { _, _ -> },
            onProfileClick = {},
            onSignOutClick = {},
            onDeleteAccountClick = {},
            deleteErrorRes = null,
        )
    }
}
