package com.nhuanmai.alittlecare.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme

// Khung chat nhỏ "trái tim Little Care" gợi ý thêm widget: trượt xuống khi hiện, trượt lên khi tắt.
// canPin = false (launcher không hỗ trợ ghim) thì thay nút bằng hướng dẫn thêm thủ công.
@Composable
fun WidgetTipBubble(
    visible: Boolean,
    canPin: Boolean,
    onAddClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { fullHeight -> -fullHeight / 2 },
        exit = fadeOut() + slideOutVertically { fullHeight -> -fullHeight / 2 },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // "Người nói": trái tim của app trong vòng tròn xanh
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_heart),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            // Bong bóng chat: góc trên bên trái nhọn, như đang nói ra từ trái tim
            val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .shadow(elevation = 6.dp, shape = shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
                    .padding(start = 14.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.widget_tip_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.widget_tip_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(if (canPin) R.string.widget_tip_text else R.string.widget_manual_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp),
                )
                TextButton(
                    onClick = if (canPin) onAddClick else onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(if (canPin) R.string.widget_tip_add else R.string.widget_tip_ok),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun WidgetTipBubblePreview() {
    ALittleCareTheme {
        WidgetTipBubble(
            visible = true,
            canPin = true,
            onAddClick = {},
            onDismiss = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
