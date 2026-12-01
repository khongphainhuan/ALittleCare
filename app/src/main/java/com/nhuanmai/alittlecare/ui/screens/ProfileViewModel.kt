package com.nhuanmai.alittlecare.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AvatarImage
import com.nhuanmai.alittlecare.data.ProfileRepository
import com.nhuanmai.alittlecare.model.Profile
import kotlinx.coroutines.launch

private const val TAG = "ProfileViewModel"

// Ảnh Google mặc định nhỏ (96 điểm ảnh); xin bản 256 cho nét
private const val GOOGLE_PHOTO_SMALL = "s96-c"
private const val GOOGLE_PHOTO_LARGE = "s256-c"

// Trạng thái màn Hồ sơ
data class ProfileUiState(
    val isLoading: Boolean = true,               // đang tải → skeleton
    val profile: Profile? = null,                // null khi chưa tải xong hoặc lỗi
    val isSavingPhoto: Boolean = false,          // đang lưu ảnh → vòng xoay trên ảnh
    val isSavingName: Boolean = false,           // đang lưu tên → khoá nút Lưu
    val isPhotoSheetOpen: Boolean = false,       // bảng chọn ảnh đang mở
    val nameDraft: String? = null,               // khác null = hộp thoại đổi tên đang mở
    @StringRes val errorMessageRes: Int? = null,
)

class ProfileViewModel : ViewModel() {

    private val profileRepository = ProfileRepository()

    // Tài khoản Google có ảnh thì mới hiện lựa chọn "Dùng ảnh tài khoản Google"
    val googlePhotoUrl: String? = profileRepository.googlePhotoUrl()

    var uiState by mutableStateOf(ProfileUiState())
        private set

    init {
        loadProfile()
    }

    fun loadProfile() {
        uiState = uiState.copy(isLoading = true, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                uiState.copy(isLoading = false, profile = profileRepository.getMyProfile())
            } catch (e: Exception) {
                Log.e(TAG, "Không tải được hồ sơ", e)
                uiState.copy(isLoading = false, errorMessageRes = R.string.profile_error_load)
            }
        }
    }

    // ───── Ảnh đại diện ─────

    fun openPhotoSheet() {
        uiState = uiState.copy(isPhotoSheetOpen = true)
    }

    fun closePhotoSheet() {
        uiState = uiState.copy(isPhotoSheetOpen = false)
    }

    // Ảnh chọn từ thư viện (Photo Picker của Android, không cần xin quyền đọc ảnh)
    fun uploadPhoto(context: Context, uri: Uri) = savePhoto { AvatarImage.fromUri(context, uri) }

    fun useGooglePhoto() {
        val url = googlePhotoUrl ?: return
        savePhoto { AvatarImage.fromUrl(url.replace(GOOGLE_PHOTO_SMALL, GOOGLE_PHOTO_LARGE)) }
    }

    fun removePhoto() = savePhoto { null }

    // Chuẩn bị ảnh (nén, mã hoá) rồi lưu lên Firestore; null = xoá ảnh
    private fun savePhoto(preparePhoto: suspend () -> String?) {
        if (uiState.isSavingPhoto) return
        uiState = uiState.copy(isPhotoSheetOpen = false, isSavingPhoto = true, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                val photo = preparePhoto()
                profileRepository.updatePhoto(photo)
                uiState.copy(isSavingPhoto = false, profile = uiState.profile?.copy(photo = photo))
            } catch (e: Exception) {
                Log.e(TAG, "Không lưu được ảnh đại diện", e)
                uiState.copy(isSavingPhoto = false, errorMessageRes = R.string.profile_error_photo)
            }
        }
    }

    // ───── Đổi tên ─────

    fun startEditName() {
        uiState = uiState.copy(nameDraft = uiState.profile?.name ?: "")
    }

    fun onNameDraftChange(input: String) {
        uiState = uiState.copy(nameDraft = input.replace("\n", "").take(ProfileRepository.NAME_MAX_LENGTH))
    }

    fun cancelEditName() {
        uiState = uiState.copy(nameDraft = null)
    }

    fun saveName() {
        val name = uiState.nameDraft?.trim() ?: return
        if (name.isEmpty() || uiState.isSavingName) return // tên không được để trống

        uiState = uiState.copy(isSavingName = true, errorMessageRes = null)
        viewModelScope.launch {
            uiState = try {
                profileRepository.updateName(name)
                uiState.copy(isSavingName = false, nameDraft = null, profile = uiState.profile?.copy(name = name))
            } catch (e: Exception) {
                Log.e(TAG, "Không đổi được tên", e)
                uiState.copy(isSavingName = false, errorMessageRes = R.string.profile_error_name)
            }
        }
    }
}
