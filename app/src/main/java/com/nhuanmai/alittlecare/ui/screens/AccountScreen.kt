package com.nhuanmai.alittlecare.ui.screens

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

    // Mỗi lần mở tab (kể cả khi quay lại từ màn Hồ sơ) thì tải lại tên và ảnh
    LaunchedEffect(Unit) { viewModel.loadProfile() }

    // Đăng xuất xong thì báo ra ngoài để quay về màn Đăng nhập
    LaunchedEffect(viewModel.isSignedOut) {
        if (viewModel.isSignedOut) onSignedOut()
    }

    AccountScreen(
        profile = viewModel.profile,
        onProfileClick = onProfileClick,
        onSignOutClick = { viewModel.signOut(context) },
    )
}

// Tab Cài đặt (bản Mức 1): thông tin tài khoản, giờ nhắc hiện tại, Đăng xuất.
// Chỉnh giờ nhắc, mốc báo và Tạm vắng (màn 14 đầy đủ) để dành Mức 2.
@Composable
fun AccountScreen(
    profile: Profile,
    onProfileClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = profile.name.ifBlank { stringResource(R.string.home_default_name) }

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

        // Thẻ giờ nhắc (chỉ xem)
        CardRow {
            Column {
                Text(
                    text = stringResource(R.string.account_reminder_label),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(
                        R.string.account_reminder_value,
                        ReminderType.MORNING.time.format(TIME_FORMATTER),
                        ReminderType.EVENING.time.format(TIME_FORMATTER),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        SecondaryButton(
            text = stringResource(R.string.home_sign_out),
            onClick = onSignOutClick,
        )
    }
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
            onProfileClick = {},
            onSignOutClick = {},
        )
    }
}
