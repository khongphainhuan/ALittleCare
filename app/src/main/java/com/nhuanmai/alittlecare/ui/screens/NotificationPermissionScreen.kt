package com.nhuanmai.alittlecare.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.nhuanmai.alittlecare.ui.theme.Warning

// Độ đậm của hai vòng tròn vàng phía sau chuông
private const val OUTER_RING_ALPHA = 0.12f
private const val INNER_RING_ALPHA = 0.25f

// Màn 08 chỉ hiện trên Android 13+ (AppNavigation đã kiểm tra), vì máy cũ không cần xin quyền.
// Cho phép hay từ chối thì cũng sang Trang chủ: từ chối thì app vẫn chạy, chỉ không có thông báo nhắc.
@Composable
fun NotificationPermissionRoute(onDone: () -> Unit) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onDone() } // người dùng đã trả lời hộp thoại của hệ thống

    NotificationPermissionScreen(
        onAllowClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
        onLaterClick = onDone,
    )
}

// Màn 08 · Xin quyền thông báo (Figma node 1:218)
@Composable
fun NotificationPermissionScreen(
    onAllowClick: () -> Unit,
    onLaterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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

        // Chuông vàng trong hai vòng tròn vàng nhạt
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(Warning.copy(alpha = OUTER_RING_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Warning.copy(alpha = INNER_RING_ALPHA)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bell),
                    contentDescription = null,
                    tint = Warning,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.permission_body),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = stringResource(R.string.permission_allow),
            onClick = onAllowClick,
        )
        TextButton(onClick = onLaterClick, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.permission_later),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NotificationPermissionScreenPreview() {
    ALittleCareTheme {
        NotificationPermissionScreen(onAllowClick = {}, onLaterClick = {})
    }
}
