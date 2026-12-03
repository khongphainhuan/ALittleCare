package com.nhuanmai.alittlecare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.RelativeRepository
import com.nhuanmai.alittlecare.model.InviteOwner
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.PrimaryButton
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme

// Kích thước ô mã theo Figma
private val CODE_BOX_WIDTH = 44.dp
private val CODE_BOX_HEIGHT = 52.dp

// Nối giao diện (FollowScreen) với logic (FollowViewModel)
@Composable
fun FollowRoute(
    onBackClick: () -> Unit,
    onFollowed: () -> Unit,
    viewModel: FollowViewModel = viewModel(),
) {
    val state = viewModel.uiState

    // Gửi lời mời xong thì báo ra ngoài để quay lại tab Người thân
    LaunchedEffect(state.isDone) {
        if (state.isDone) onFollowed()
    }

    FollowScreen(
        state = state,
        onBackClick = onBackClick,
        onCodeChange = viewModel::onCodeChange,
        onLabelChange = viewModel::onLabelChange,
        onSendClick = viewModel::sendRequest,
    )
}

// Màn 16 · Nhập mã mời (Figma node 2:501)
@Composable
fun FollowScreen(
    state: FollowUiState,
    onBackClick: () -> Unit,
    onCodeChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owner = state.owner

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
            text = stringResource(R.string.follow_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.follow_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CodeInput(code = state.code, onCodeChange = onCodeChange)

        when {
            // Đang tra mã: khung xám đúng hình thẻ chủ mã
            state.isLookingUp -> SkeletonBox(
                modifier = Modifier.fillMaxWidth().height(80.dp),
                shape = RoundedCornerShape(16.dp),
            )

            // Tìm thấy chủ mã: hiện thẻ và cho chọn quan hệ
            owner != null -> {
                OwnerCard(owner = owner)
                LabelInput(label = state.label, onLabelChange = onLabelChange)
            }
        }

        // Lỗi (mã sai, mất mạng...) hiện ngay dưới phần nhập
        state.errorMessageRes?.let { messageRes ->
            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = stringResource(R.string.follow_button),
            onClick = onSendClick,
            isLoading = state.isSubmitting,
            enabled = state.canSubmit,
        )
    }
}

// Ô nhập mã: một ô nhập ẩn, vẽ ra 6 ô vuông, mỗi ô một ký tự
@Composable
private fun CodeInput(
    code: String,
    onCodeChange: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Mở màn là bàn phím hiện lên luôn
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // Gõ đủ 6 ký tự thì ẩn bàn phím để thấy thẻ người thân và nút bên dưới.
    // Chạm lại vào ô mã thì bàn phím hiện lại để sửa.
    LaunchedEffect(code.length) {
        if (code.length == RelativeRepository.INVITE_CODE_LENGTH) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            keyboardType = KeyboardType.Ascii,
        ),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        decorationBox = { _ ->
            // Không vẽ ô nhập gốc, chỉ vẽ 6 ô vuông
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                repeat(RelativeRepository.INVITE_CODE_LENGTH) { index ->
                    val char = code.getOrNull(index) // null nếu chưa gõ đến ô này
                    val isCurrent = index == code.length
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .size(width = CODE_BOX_WIDTH, height = CODE_BOX_HEIGHT)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.5.dp,
                                color = if (char != null || isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = shape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = char?.toString() ?: "",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        },
    )
}

// Thẻ hiện chủ mã: ảnh tròn chữ cái đầu + tên + lời mời
@Composable
private fun OwnerCard(owner: InviteOwner) {
    val shape = RoundedCornerShape(16.dp)
    val name = owner.name.ifBlank { stringResource(R.string.relative_default_name) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PersonAvatar(name = name, photo = owner.photo)
        Column {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.follow_owner_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Ô "Bạn là gì của người này?" — không bắt buộc, ví dụ "Mẹ", "anh trai", "bạn thân"
@Composable
private fun LabelInput(label: String, onLabelChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.follow_label_question),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        OutlinedTextField(
            value = label,
            onValueChange = onLabelChange,
            placeholder = { Text(text = stringResource(R.string.follow_label_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun FollowScreenPreview() {
    ALittleCareTheme {
        FollowScreen(
            state = FollowUiState(
                code = "BA7K2Q",
                owner = InviteOwner(uid = "abc", name = "Minh"),
                label = "Mẹ",
            ),
            onBackClick = {},
            onCodeChange = {},
            onLabelChange = {},
            onSendClick = {},
        )
    }
}
