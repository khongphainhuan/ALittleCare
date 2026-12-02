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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.model.Profile
import com.nhuanmai.alittlecare.reminder.ReminderType
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.SecondaryButton
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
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

    AccountScreen(
        profile = viewModel.profile,
        reminderTimes = viewModel.reminderTimes,
        reminderErrorRes = viewModel.reminderErrorRes,
        onReminderTimeChange = { type, time -> viewModel.setReminderTime(context, type, time) },
        onProfileClick = onProfileClick,
        onSignOutClick = { viewModel.signOut(context) },
    )
}

// Tab Cài đặt: thông tin tài khoản, đổi giờ nhắc sáng/tối, Đăng xuất.
// Mốc báo người thân và Tạm vắng (màn 14 đầy đủ) để dành bản sau.
@Composable
fun AccountScreen(
    profile: Profile,
    reminderTimes: Map<ReminderType, LocalTime>,
    @StringRes reminderErrorRes: Int?,
    onReminderTimeChange: (ReminderType, LocalTime) -> Unit,
    onProfileClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = profile.name.ifBlank { stringResource(R.string.home_default_name) }
    // Loại giờ nhắc đang mở hộp chọn giờ; null = không mở
    var editingType by remember { mutableStateOf<ReminderType?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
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

        Spacer(modifier = Modifier.weight(1f))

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
private fun CardRow(onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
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
            reminderTimes = ReminderType.entries.associateWith { it.defaultTime },
            reminderErrorRes = null,
            onReminderTimeChange = { _, _ -> },
            onProfileClick = {},
            onSignOutClick = {},
        )
    }
}
