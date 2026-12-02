package com.nhuanmai.alittlecare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.ui.AppLanguage
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme

// Nút quả địa cầu + mã ngôn ngữ (VI / EN) ở góc trên bên phải; chạm mở menu chọn Tiếng Việt / English.
// onMenuOpenChange: báo menu đang mở hay đóng (màn Splash dùng để tạm dừng tự chuyển màn).
@Composable
fun LanguageButton(
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    onMenuOpenChange: (Boolean) -> Unit = {},
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val current = remember { AppLanguage.current() }

    fun setMenuOpen(open: Boolean) {
        isMenuOpen = open
        onMenuOpenChange(open)
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(containerColor)
                .clickable(role = Role.Button) { setMenuOpen(true) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_language),
                contentDescription = stringResource(R.string.language_change),
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = current.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
            )
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { setMenuOpen(false) }) {
            LanguageItem(
                name = stringResource(R.string.language_vietnamese),
                isSelected = current == AppLanguage.VIETNAMESE,
                onClick = {
                    setMenuOpen(false)
                    AppLanguage.set(AppLanguage.VIETNAMESE)
                },
            )
            LanguageItem(
                name = stringResource(R.string.language_english),
                isSelected = current == AppLanguage.ENGLISH,
                onClick = {
                    setMenuOpen(false)
                    AppLanguage.set(AppLanguage.ENGLISH)
                },
            )
        }
    }
}

// Một dòng trong menu; ngôn ngữ đang dùng có dấu tích bên phải
@Composable
private fun LanguageItem(name: String, isSelected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = name,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            )
        },
        trailingIcon = {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        onClick = onClick,
    )
}

@Preview(showBackground = true)
@Composable
private fun LanguageButtonPreview() {
    ALittleCareTheme {
        LanguageButton(modifier = Modifier.padding(16.dp))
    }
}
