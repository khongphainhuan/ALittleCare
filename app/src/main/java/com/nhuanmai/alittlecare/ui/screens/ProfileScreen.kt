package com.nhuanmai.alittlecare.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.model.Profile
import com.nhuanmai.alittlecare.ui.components.PersonAvatar
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme

// Kích thước ảnh đại diện lớn ở đầu màn
private val AVATAR_SIZE = 112.dp
private val CAMERA_BUTTON_SIZE = 36.dp

// Nối giao diện (ProfileScreen) với logic (ProfileViewModel)
@OptIn(ExperimentalMaterial3Api::class) // ModalBottomSheet còn đánh dấu thử nghiệm trong Material 3
@Composable
fun ProfileRoute(
    onBackClick: () -> Unit,
    viewModel: ProfileViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state = viewModel.uiState

    // Bộ chọn ảnh của Android (Photo Picker): chỉ đưa ảnh người dùng chọn, không cần xin quyền đọc thư viện
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.uploadPhoto(context, uri)
    }

    ProfileScreen(
        state = state,
        onBackClick = onBackClick,
        onCameraClick = viewModel::openPhotoSheet,
        onEditNameClick = viewModel::startEditName,
        onEditPhoneClick = viewModel::startEditPhone,
        onRetryClick = viewModel::loadProfile,
    )

    // Bảng chọn ảnh trượt lên từ dưới (giống Grab, Locket)
    if (state.isPhotoSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closePhotoSheet,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            PhotoSheetContent(
                hasGooglePhoto = viewModel.googlePhotoUrl != null,
                hasPhoto = state.profile?.photo != null,
                onPickFromLibrary = {
                    viewModel.closePhotoSheet()
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onUseGooglePhoto = viewModel::useGooglePhoto,
                onRemovePhoto = viewModel::removePhoto,
            )
        }
    }

    // Hộp thoại số điện thoại (bàn phím số)
    state.phoneDraft?.let { draft ->
        AlertDialog(
            onDismissRequest = viewModel::cancelEditPhone,
            title = { Text(text = stringResource(R.string.profile_phone_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.profile_phone_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = viewModel::onPhoneDraftChange,
                        singleLine = true,
                        placeholder = { Text(text = stringResource(R.string.profile_phone_placeholder)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.errorMessageRes?.let { messageRes ->
                        Text(
                            text = stringResource(messageRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::savePhone, enabled = !state.isSavingPhone) {
                    Text(text = stringResource(R.string.profile_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelEditPhone) {
                    Text(text = stringResource(R.string.profile_cancel))
                }
            },
        )
    }

    // Hộp thoại đổi họ tên: ô Họ (không bắt buộc) và ô Tên
    state.nameDraft?.let { draft ->
        AlertDialog(
            onDismissRequest = viewModel::cancelEditName,
            title = { Text(text = stringResource(R.string.profile_edit_name_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.familyName,
                        onValueChange = viewModel::onFamilyNameDraftChange,
                        label = { Text(text = stringResource(R.string.profile_family_name_optional)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = draft.givenName,
                        onValueChange = viewModel::onGivenNameDraftChange,
                        label = { Text(text = stringResource(R.string.profile_given_name_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(R.string.profile_name_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.errorMessageRes?.let { messageRes ->
                        Text(
                            text = stringResource(messageRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::saveName,
                    enabled = draft.givenName.isNotBlank() && !state.isSavingName, // tên bắt buộc, họ thì không
                ) {
                    Text(text = stringResource(R.string.profile_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelEditName) {
                    Text(text = stringResource(R.string.profile_cancel))
                }
            },
        )
    }
}

// Màn Hồ sơ: ảnh đại diện có nút camera, tên và số điện thoại có nút bút để đổi, email chỉ xem
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBackClick: () -> Unit,
    onCameraClick: () -> Unit,
    onEditNameClick: () -> Unit,
    onEditPhoneClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile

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
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )

        when {
            // Đang tải: khung tròn và 2 thanh xám đúng chỗ ảnh, tên, email
            state.isLoading -> {
                SkeletonBox(
                    modifier = Modifier.size(AVATAR_SIZE).align(Alignment.CenterHorizontally),
                    shape = CircleShape,
                )
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(16.dp))
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(16.dp))
            }

            profile == null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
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

            else -> {
                val name = profile.name.ifBlank { stringResource(R.string.home_default_name) }
                AvatarWithCamera(
                    name = name,
                    photo = profile.photo,
                    isSaving = state.isSavingPhoto,
                    onCameraClick = onCameraClick,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                // Một ô dài hiện họ tên đầy đủ; chạm vào mới mở hộp thoại có 2 ô Họ và Tên
                FieldCard(label = stringResource(R.string.profile_name_label), value = name, onClick = onEditNameClick) {
                    IconButton(onClick = onEditNameClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.profile_edit_name_title),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                FieldCard(label = stringResource(R.string.profile_email_label), value = profile.email)
                FieldCard(
                    label = stringResource(R.string.profile_phone_label),
                    value = profile.phone ?: stringResource(R.string.profile_phone_empty),
                    isPlaceholder = profile.phone == null,
                    onClick = onEditPhoneClick,
                ) {
                    IconButton(onClick = onEditPhoneClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.profile_phone_title),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.profile_phone_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Lỗi khi lưu ảnh (lỗi đổi tên, đổi số đã hiện trong hộp thoại)
                if (state.nameDraft == null && state.phoneDraft == null) {
                    state.errorMessageRes?.let { messageRes ->
                        Text(
                            text = stringResource(messageRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

// Ảnh đại diện lớn, nút camera tròn ở góc dưới bên phải; đang lưu ảnh thì phủ vòng xoay
@Composable
private fun AvatarWithCamera(
    name: String,
    photo: String?,
    isSaving: Boolean,
    onCameraClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(AVATAR_SIZE)) {
        PersonAvatar(
            name = name,
            photo = photo,
            size = AVATAR_SIZE,
            textStyle = MaterialTheme.typography.headlineLarge,
        )
        if (isSaving) {
            Box(
                modifier = Modifier
                    .size(AVATAR_SIZE)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(CAMERA_BUTTON_SIZE)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = CircleShape)
                .clickable(enabled = !isSaving, role = Role.Button, onClick = onCameraClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_camera),
                contentDescription = stringResource(R.string.profile_change_photo),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// Ô thông tin: nhãn nhỏ ở trên, giá trị trong khung trắng; có thể kèm nút ở cuối (bút đổi tên)
@Composable
private fun FieldCard(
    label: String,
    value: String,
    isPlaceholder: Boolean = false, // true = chưa có giá trị, chữ màu nhạt
    onClick: (() -> Unit)? = null,  // có thì chạm vào cả ô để sửa (không chỉ nút bút); null = chỉ xem (email)
    modifier: Modifier = Modifier,  // để hai ô Họ, Tên chia đôi chiều ngang (weight)
    trailing: @Composable () -> Unit = {},
) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .background(MaterialTheme.colorScheme.surface)
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis, // ô chia đôi hẹp: họ dài thì hiện "..."
                modifier = Modifier.weight(1f),
            )
            trailing()
        }
    }
}

// Nội dung bảng chọn ảnh
@Composable
private fun PhotoSheetContent(
    hasGooglePhoto: Boolean,
    hasPhoto: Boolean,
    onPickFromLibrary: () -> Unit,
    onUseGooglePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_photo_sheet_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.profile_photo_sheet_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        SheetOption(iconRes = R.drawable.ic_photo_library, text = stringResource(R.string.profile_photo_library), onClick = onPickFromLibrary)
        if (hasGooglePhoto) {
            SheetOption(iconRes = R.drawable.ic_account_circle, text = stringResource(R.string.profile_photo_google), onClick = onUseGooglePhoto)
        }
        if (hasPhoto) {
            SheetOption(
                iconRes = R.drawable.ic_delete,
                text = stringResource(R.string.profile_photo_remove),
                onClick = onRemovePhoto,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SheetOption(
    @DrawableRes iconRes: Int,
    text: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = color)
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ProfileScreenPreview() {
    ALittleCareTheme {
        ProfileScreen(
            state = ProfileUiState(
                isLoading = false,
                profile = Profile(name = "Mai Nhuận", email = "minh@example.com", photo = null, familyName = "Mai", givenName = "Nhuận"),
            ),
            onBackClick = {},
            onCameraClick = {},
            onEditNameClick = {},
            onEditPhoneClick = {},
            onRetryClick = {},
        )
    }
}
