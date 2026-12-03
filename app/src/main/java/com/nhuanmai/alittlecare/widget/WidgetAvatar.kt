package com.nhuanmai.alittlecare.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Base64

// Vẽ sẵn ảnh đại diện tròn có vòng màu trạng thái cho widget.
// Widget không dùng được Compose, và bo tròn của Glance chỉ chạy trên Android 12+,
// nên tự vẽ ra một ảnh nhỏ (72×72 px) bằng Canvas: chạy trên mọi máy và rất nhẹ.
//   vòng ngoài = màu trạng thái · vòng trắng mỏng · ảnh (hoặc chữ cái đầu trên nền nhạt)
object WidgetAvatar {

    private const val SIZE_PX = 72
    private const val RING_PX = 5f      // độ dày vòng màu trạng thái
    private const val GAP_PX = 3f       // khe trắng giữa vòng và ảnh
    private const val TEXT_SCALE = 0.95f // cỡ chữ cái đầu so với bán kính ảnh

    fun render(photo: String?, name: String, ringColor: Int, fillColor: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = SIZE_PX / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Vòng màu trạng thái rồi đến khe trắng
        paint.color = ringColor
        canvas.drawCircle(center, center, center, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(center, center, center - RING_PX, paint)

        val radius = center - RING_PX - GAP_PX
        val photoBitmap = photo?.let(::decode)
        if (photoBitmap != null) {
            // Ảnh: thu về đúng đường kính rồi "tô" vào hình tròn bằng BitmapShader
            val diameter = (radius * 2).toInt()
            val scaled = Bitmap.createScaledBitmap(centerSquare(photoBitmap), diameter, diameter, true)
            paint.shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply { setTranslate(center - radius, center - radius) })
            }
            canvas.drawCircle(center, center, radius, paint)
            paint.shader = null
        } else {
            // Chưa có ảnh: chữ cái đầu của tên, cùng màu với vòng, trên nền nhạt
            paint.color = fillColor
            canvas.drawCircle(center, center, radius, paint)
            paint.color = ringColor
            paint.textSize = radius * TEXT_SCALE
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textAlign = Paint.Align.CENTER
            val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            val baseline = center - (paint.descent() + paint.ascent()) / 2
            canvas.drawText(initial, center, baseline, paint)
        }
        return bitmap
    }

    // Cắt phần vuông ở giữa để ảnh chữ nhật không bị méo khi thu về hình tròn
    private fun centerSquare(src: Bitmap): Bitmap {
        val side = minOf(src.width, src.height)
        if (src.width == src.height) return src
        return Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
    }

    // Chuỗi Base64 (ảnh lưu trên Firestore) → Bitmap; chuỗi hỏng thì null (hiện chữ cái đầu)
    private fun decode(base64: String): Bitmap? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
