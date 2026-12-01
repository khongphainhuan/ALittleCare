package com.nhuanmai.alittlecare.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nhuanmai.alittlecare.data.AvatarImage

// Ảnh đại diện tròn. Có ảnh thì hiện ảnh; chưa có (hoặc ảnh hỏng) thì hiện chữ cái đầu của tên.
// Màu mặc định là xanh nhạt; tab Người thân đổi màu theo tình trạng.
@Composable
fun PersonAvatar(
    name: String,
    modifier: Modifier = Modifier,
    photo: String? = null,
    size: Dp = 48.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    // Giải mã ảnh tốn thời gian, nên chỉ làm lại khi chuỗi ảnh thay đổi
    val image = remember(photo) { photo?.let { AvatarImage.decode(it) } }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null, // tên đã hiện ngay bên cạnh
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = name.firstOrNull()?.uppercase() ?: "?",
                style = textStyle.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
            )
        }
    }
}
