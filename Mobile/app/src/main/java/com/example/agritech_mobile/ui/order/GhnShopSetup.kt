package com.example.agritech_mobile.ui.order

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agritech_mobile.data.remote.dto.GhnArea
import com.example.agritech_mobile.data.remote.dto.GhnSenderAddress
import com.example.agritech_mobile.data.remote.dto.GhnShop
import com.example.agritech_mobile.data.remote.dto.GhnShopRequest
import com.example.agritech_mobile.data.remote.dto.GhnSenderRequest
import com.example.agritech_mobile.data.repository.GhnRepository
import com.example.agritech_mobile.ui.theme.AgritechTheme
import kotlinx.coroutines.CancellationException

@Composable
internal fun GhnShopSetup(
    shop: GhnShop?, busy: Boolean, activeAction: String?, repo: GhnRepository?,
    onConnect: () -> Unit, onRegister: (GhnShopRequest) -> Unit, onReload: () -> Unit,
    senderNeedsUpdate: Boolean, onSaveSender: (GhnSenderRequest) -> Unit,
    onSenderDraftChange: (GhnSenderRequest?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var province by remember { mutableStateOf<GhnArea?>(null) }
    var district by remember { mutableStateOf<GhnArea?>(null) }
    var ward by remember { mutableStateOf<GhnArea?>(null) }
    var provinces by remember { mutableStateOf(emptyList<GhnArea>()) }
    var districts by remember { mutableStateOf(emptyList<GhnArea>()) }
    var wards by remember { mutableStateOf(emptyList<GhnArea>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(expanded, province?.id, district?.id) {
        if (!expanded || repo == null) return@LaunchedEffect
        loading = true; error = null
        try {
            if (provinces.isEmpty()) provinces = repo.shopAreas("provinces")
            districts = province?.let { repo.shopAreas("districts", it.id.toInt()) }.orEmpty()
            wards = district?.let { repo.shopAreas("wards", it.id.toInt()) }.orEmpty()
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { loading = false }
    }

    GhnSectionCard(title = "Điểm lấy hàng GHN", icon = Icons.Default.Storefront) {
        if (shop?.connected == true) {
            shop.name?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            }
            Text(
                "Shop ID: ${shop.shopId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                shop.senderAddress?.let { "${it.address}\n${it.wardName}, ${it.provinceName}" }
                    ?: suggestedSenderAddress(shop).ifBlank { "Shop chưa có địa chỉ lấy hàng." },
                style = MaterialTheme.typography.bodyMedium
            )
            GhnSenderAddressForm(shop, repo, busy, activeAction, senderNeedsUpdate, onSaveSender, onSenderDraftChange)
        } else if (shop?.pending == true) {
            Text("Đang đối chiếu cửa hàng GHN", style = MaterialTheme.typography.titleSmall)
            Text(
                "Kiểm tra kết nối để lấy kết quả lần tạo trước.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GhnOutlinedActionButton(
                text = "Kiểm tra kết nối",
                loadingText = "Đang kiểm tra kết nối...",
                loading = activeAction == "connect",
                enabled = !busy,
                icon = Icons.Default.Refresh,
                onClick = onConnect
            )
        } else if (shop == null) {
            GhnOutlinedActionButton(
                text = "Tải kết nối GHN",
                loadingText = "Đang tải kết nối...",
                loading = activeAction == "reload_shop",
                enabled = !busy,
                icon = Icons.Default.Refresh,
                onClick = onReload
            )
        } else {
            Text(
                "Kết nối cửa hàng một lần để dùng GHN.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GhnOutlinedActionButton(
                text = "Kết nối shop đã có",
                loadingText = "Đang kết nối shop...",
                loading = activeAction == "connect",
                enabled = !busy,
                icon = Icons.Default.Link,
                onClick = onConnect
            )
            TextButton(
                enabled = !busy,
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (expanded) "Thu gọn" else "Chưa có shop? Tạo ngay",
                    color = GhnGreen,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = GhnGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (expanded) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Tên cửa hàng") },
                    enabled = !busy,
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(500) },
                    label = { Text("Địa chỉ lấy hàng đầy đủ") },
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Chọn khu vực theo danh mục đăng ký shop GHN; tên địa phương có thể theo địa chỉ cũ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                GhnAreaPicker("Tỉnh/thành lấy hàng", province, provinces, !busy && !loading, loading = loading && provinces.isEmpty()) {
                    province = it; district = null; ward = null; districts = emptyList(); wards = emptyList()
                }
                GhnAreaPicker("Quận/huyện lấy hàng", district, districts, !busy && !loading, loading = loading && province != null && districts.isEmpty()) {
                    district = it; ward = null; wards = emptyList()
                }
                GhnAreaPicker("Phường/xã lấy hàng", ward, wards, !busy && !loading, loading = loading && district != null && wards.isEmpty()) {
                    ward = it
                }
                Text(
                    "Dùng số điện thoại đăng nhập của bạn. COD được quản lý qua tài khoản GHN của AgriTech.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                GhnActionButton(
                    text = "Tạo cửa hàng GHN",
                    loadingText = "Đang tạo cửa hàng...",
                    loading = activeAction == "register",
                    enabled = !busy && !loading && name.isNotBlank() && address.trim().length >= 5 && ward != null,
                    onClick = { onRegister(GhnShopRequest(name, address, province!!.id.toInt(), district!!.id.toInt(), ward!!.id)) }
                )
            }
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GhnGreen, trackColor = GhnSoftGreen)
        error?.let { GhnStatusBanner(it, isError = true) }
    }
}

internal fun ghnShopResultMessage(shop: GhnShop): String = when (shop.outcome) {
    "CREATED" -> "Đã tạo shop GHN mới, mã ${shop.shopId}."
    "CONNECTED_EXISTING" -> "Đã kết nối shop GHN có sẵn, mã ${shop.shopId}; không tạo thêm shop."
    "ALREADY_CONNECTED" -> "Bạn đã kết nối shop GHN mã ${shop.shopId}; không tạo thêm shop."
    "RECOVERED" -> "Đã tìm lại shop GHN từ lần tạo trước, mã ${shop.shopId}."
    else -> "Đã kết nối shop GHN mã ${shop.shopId}."
}

@Preview(name = "GHN Shop • Đã kết nối", showBackground = true)
@Composable
private fun GhnShopSetupPreview() {
    AgritechTheme {
        Box(Modifier.padding(16.dp)) {
            GhnShopSetup(
                shop = GhnShop(
                    connected = true,
                    pending = false,
                    environment = "staging",
                    shopId = 192837,
                    name = "Nông trại Xanh Ba Vì",
                    address = "Xã Vân Hòa, Ba Vì, Hà Nội",
                    senderAddress = GhnSenderAddress("Thôn 2, Xã Vân Hòa", 201, "1A0101", "Hà Nội", "Xã Vân Hòa")
                ),
                busy = false,
                activeAction = null,
                repo = null,
                onConnect = {},
                onRegister = {},
                onReload = {},
                senderNeedsUpdate = false,
                onSaveSender = {},
                onSenderDraftChange = {}
            )
        }
    }
}
