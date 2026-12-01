package com.nhuanmai.alittlecare.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.model.InviteCode
import com.nhuanmai.alittlecare.ui.components.PrimaryButton
import com.nhuanmai.alittlecare.ui.components.SecondaryButton
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val EXPIRY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

// Nối giao diện (InviteScreen) với logic (InviteViewModel)
@Composable
fun InviteRoute(
    onBackClick: () -> Unit,
    viewModel: InviteViewModel = viewModel(),
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    // Trạng thái chỉ của giao diện (đã bấm sao chép chưa), không cần đưa vào ViewModel
    var isCopied by remember { mutableStateOf(false) }

    InviteScreen(
        state = viewModel.uiState,
        isCopied = isCopied,
        onBackClick = onBackClick,
        onShareClick = { code -> shareInviteCode(context, code) },
        onCopyClick = { code ->
            clipboardManager.setText(AnnotatedString(code))
            isCopied = true
        },
        onRetryClick = viewModel::loadInviteCode,
    )
}

// Màn 07 · Mời người thân (Figma node 1:193)
@Composable
fun InviteScreen(
    state: InviteUiState,
    isCopied: Boolean,
    onBackClick: () -> Unit,
    onShareClick: (String) -> Unit,
    onCopyClick: (String) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inviteCode = state.inviteCode

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.common_back),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = stringResource(R.string.invite_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.invite_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Thẻ hiện mã: đang tải → skeleton; lỗi → báo lỗi + Thử lại; có mã → hiện mã
        InviteCodeCard(state = state, onRetryClick = onRetryClick)

        Spacer(modifier = Modifier.weight(1f))

        // Chỉ hiện 2 nút khi đã có mã; smart cast: trong khối này inviteCode chắc chắn khác null
        if (inviteCode != null) {
            PrimaryButton(
                text = stringResource(R.string.invite_share_button),
                onClick = { onShareClick(inviteCode.code) },
            )
            SecondaryButton(
                text = stringResource(
                    if (isCopied) R.string.invite_copied else R.string.invite_copy_button,
                ),
                onClick = { onCopyClick(inviteCode.code) },
            )
        }
    }
}

// Thẻ trắng ở giữa màn hình chứa mã mời
@Composable
private fun InviteCodeCard(
    state: InviteUiState,
    onRetryClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val inviteCode = state.inviteCode

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.invite_code_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when {
            // Đang tải: khối xám đúng chỗ mã và dòng hạn dùng
            state.isLoading -> {
                SkeletonBox(modifier = Modifier.width(200.dp).height(44.dp))
                SkeletonBox(modifier = Modifier.width(140.dp).height(14.dp))
            }

            // Có mã: hiện mã chữ to, giãn cách rộng cho dễ đọc
            inviteCode != null -> {
                Text(
                    text = inviteCode.code,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 8.sp,
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.invite_expires_at, formatExpiry(inviteCode.expiresAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Lỗi: báo lỗi và cho thử lại
            else -> {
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
        }
    }
}

// Đổi thời điểm hết hạn thành ngày theo múi giờ của máy, ví dụ "19/11/2026"
private fun formatExpiry(expiresAt: Instant): String =
    expiresAt.atZone(ZoneId.systemDefault()).format(EXPIRY_FORMATTER)

// Mở bảng chia sẻ của Android (Zalo, Tin nhắn, Messenger...) với lời nhắn có sẵn mã
private fun shareInviteCode(context: Context, code: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.invite_share_message, code))
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun InviteScreenPreview() {
    ALittleCareTheme {
        InviteScreen(
            state = InviteUiState(
                isLoading = false,
                inviteCode = InviteCode(code = "BA7K2Q", expiresAt = Instant.now().plus(7, ChronoUnit.DAYS)),
            ),
            isCopied = false,
            onBackClick = {},
            onShareClick = {},
            onCopyClick = {},
            onRetryClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun InviteScreenLoadingPreview() {
    ALittleCareTheme {
        InviteScreen(
            state = InviteUiState(), // isLoading = true → hiện skeleton
            isCopied = false,
            onBackClick = {},
            onShareClick = {},
            onCopyClick = {},
            onRetryClick = {},
        )
    }
}
