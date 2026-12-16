package com.example.agritech_mobile.ui.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agritech_mobile.ui.theme.AgritechTheme

internal val GhnGreen = Color(0xFF1B5E20)
internal val GhnSoftGreen = Color(0xFFEAF5EC)
internal val GhnCardBg = Color(0xFFF7FAF7)
internal val GhnCardBorder = Color(0xFFE1EAE1)
internal val GhnErrorBg = Color(0xFFFFF1F0)
internal val GhnErrorText = Color(0xFFC62828)

@Composable
internal fun GhnSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = GhnCardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GhnCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (title != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = GhnGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1E2B1E)
                    )
                }
            }
            content()
        }
    }
}

@Composable
internal fun GhnStatusBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isError) GhnErrorBg else GhnSoftGreen
    val fg = if (isError) GhnErrorText else GhnGreen
    val border = if (isError) Color(0xFFF5C6C6) else Color(0xFFC2E0C6)
    val icon = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = fg
            )
        }
    }
}

@Composable
internal fun GhnActionButton(
    text: String,
    loadingText: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GhnGreen,
            disabledContainerColor = if (loading) GhnGreen.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledContentColor = if (loading) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Spacer(Modifier.width(8.dp))
            Text(loadingText, fontWeight = FontWeight.SemiBold)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun GhnOutlinedActionButton(
    text: String,
    loadingText: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icon: ImageVector? = null,
    isDestructive: Boolean = false
) {
    val contentColor = if (isDestructive) GhnErrorText else GhnGreen
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (enabled || loading) contentColor.copy(alpha = 0.55f) else Color(0xFFD5DDD5)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = contentColor,
            disabledContentColor = if (loading) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(Modifier.width(8.dp))
            Text(loadingText, fontWeight = FontWeight.SemiBold)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview(name = "GHN UI Components", showBackground = true)
@Composable
private fun GhnUiComponentsPreview() {
    AgritechTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GhnStatusBanner("Đã cập nhật trạng thái mới nhất từ GHN.", isError = false)
            GhnStatusBanner("Không thể kết nối máy chủ GHN.", isError = true)
            GhnSectionCard(title = "Thông tin vận chuyển", icon = Icons.Default.CheckCircle) {
                GhnActionButton("Lấy báo giá GHN", "Đang tải...", loading = false, enabled = true, onClick = {})
                GhnOutlinedActionButton("Hủy vận đơn", "Đang hủy...", loading = false, enabled = true, onClick = {}, isDestructive = true)
            }
        }
    }
}
