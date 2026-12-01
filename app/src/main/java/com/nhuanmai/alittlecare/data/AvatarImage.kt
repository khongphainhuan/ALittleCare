package com.nhuanmai.alittlecare.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URL

// Ảnh đại diện thu nhỏ còn 256×256 điểm ảnh, nén JPEG: khoảng 20–40 KB
private const val AVATAR_SIZE_PX = 256
private const val JPEG_QUALITY = 80

// Xử lý ảnh đại diện: thu nhỏ, cắt vuông, nén rồi mã hoá thành chuỗi Base64 để lưu thẳng trong Firestore.
// Vì sao không dùng Firebase Storage? Từ cuối 2024, bucket Storage mới cần gói Blaze (phải gắn thẻ),
// còn app giữ gói Spark miễn phí. Ảnh nhỏ cỡ này nằm gọn trong một tài liệu Firestore (giới hạn 1 MB).
object AvatarImage {

    // Ảnh chọn từ thư viện máy
    suspend fun fromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Không đọc được ảnh đã chọn")
        encode(bytes)
    }

    // Ảnh đại diện của tài khoản Google (tải về từ đường link Google cung cấp)
    suspend fun fromUrl(url: String): String = withContext(Dispatchers.IO) {
        encode(URL(url).openStream().use { it.readBytes() })
    }

    // Chuỗi Base64 → ảnh để Compose hiển thị; chuỗi hỏng thì trả về null (hiện chữ cái đầu thay thế)
    fun decode(base64: String): ImageBitmap? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()

    private fun encode(bytes: ByteArray): String {
        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("File không phải ảnh")
        val square = cropCenterSquare(rotateUpright(original, bytes))
        val small = Bitmap.createScaledBitmap(square, AVATAR_SIZE_PX, AVATAR_SIZE_PX, true)
        val output = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    // Ảnh chụp bằng điện thoại thường lưu hướng xoay riêng (EXIF); xoay lại cho đứng thẳng
    private fun rotateUpright(bitmap: Bitmap, bytes: ByteArray): Bitmap {
        val orientation = runCatching {
            ExifInterface(bytes.inputStream())
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    // Cắt lấy hình vuông ở giữa để ảnh tròn không bị méo
    private fun cropCenterSquare(bitmap: Bitmap): Bitmap {
        val side = minOf(bitmap.width, bitmap.height)
        return Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
    }
}
