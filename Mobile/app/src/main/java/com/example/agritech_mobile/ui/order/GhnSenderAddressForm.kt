package com.example.agritech_mobile.ui.order

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agritech_mobile.data.remote.dto.GhnArea
import com.example.agritech_mobile.data.remote.dto.GhnSenderAddress
import com.example.agritech_mobile.data.remote.dto.GhnShop
import com.example.agritech_mobile.data.remote.dto.GhnSenderRequest
import com.example.agritech_mobile.data.repository.GhnRepository
import com.example.agritech_mobile.ui.theme.AgritechTheme
import kotlinx.coroutines.CancellationException

@Composable
internal fun GhnSenderAddressForm(
    shop: GhnShop, repo: GhnRepository?, busy: Boolean, activeAction: String?, forceOpen: Boolean,
    onSave: (GhnSenderRequest) -> Unit, onDraftChange: (GhnSenderRequest?) -> Unit
) {
    var expanded by remember(shop.shopId) { mutableStateOf(shop.senderAddress == null) }
    var address by remember(shop.shopId, shop.senderAddress) {
        mutableStateOf(shop.senderAddress?.address ?: suggestedSenderAddress(shop))
    }
    var provinces by remember { mutableStateOf(emptyList<GhnArea>()) }
    var wards by remember { mutableStateOf(emptyList<GhnArea>()) }
    var province by remember(shop.shopId, shop.senderAddress) { mutableStateOf(shop.senderAddress?.let { GhnArea(it.provinceId.toString(), it.provinceName) }) }
    var ward by remember(shop.shopId, shop.senderAddress) { mutableStateOf(shop.senderAddress?.let { GhnArea(it.wardCode, it.wardName) }) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(address, province?.id, ward?.id, loading, error) {
        onDraftChange(if (!loading && error == null && address.trim().length >= 5 && province != null && ward != null)
            GhnSenderRequest(address, province!!.id.toInt(), ward!!.id) else null)
    }
    LaunchedEffect(forceOpen) { if (forceOpen) expanded = true }
    LaunchedEffect(shop.senderAddress) { if (shop.senderAddress != null) expanded = false }
    LaunchedEffect(expanded, province?.id, retry) {
        if (!expanded || repo == null) return@LaunchedEffect
        loading = true; error = null
        try {
            if (provinces.isEmpty()) provinces = repo.areas("provinces")
            val selected = province
            if (selected == null) province = matchRecipientProvince(address, provinces)
            else {
                wards = repo.areas("wards", selected.id.toInt())
                if (ward?.id !in wards.map { it.id }) ward = matchRecipientWard(address, selected, wards)
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { loading = false }
    }

    TextButton(
        enabled = !busy,
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            if (expanded) Icons.Default.ExpandLess else Icons.Default.EditLocationAlt,
            contentDescription = null,
            tint = GhnGreen,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (expanded) "Thu gọn địa chỉ lấy hàng" else "Chuẩn hóa địa chỉ lấy hàng",
            color = GhnGreen,
            fontWeight = FontWeight.Medium
        )
    }

    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (province != null && ward != null) "Đã điền sẵn. Địa chỉ sẽ được lưu khi lấy báo giá."
                else "Đã lấy địa chỉ có sẵn. Chọn thêm khu vực chưa xác định được.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(500) },
                label = { Text("Địa chỉ lấy hàng") },
                enabled = !busy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            GhnAreaPicker("Tỉnh/thành lấy hàng", province, provinces, !busy && !loading, loading = loading && provinces.isEmpty()) {
                province = it; ward = null; wards = emptyList()
            }
            GhnAreaPicker("Phường/xã lấy hàng", ward, wards, !busy && !loading, loading = loading && province != null && wards.isEmpty()) {
                ward = it
            }
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GhnGreen, trackColor = GhnSoftGreen)
            error?.let {
                GhnStatusBanner(it, isError = true)
                TextButton(enabled = !busy && !loading, onClick = { retry++ }) {
                    Text("Tải lại khu vực", color = GhnGreen)
                }
            }
            GhnActionButton(
                text = "Lưu địa chỉ lấy hàng",
                loadingText = "Đang lưu địa chỉ...",
                loading = activeAction == "save_sender",
                enabled = !busy && !loading && address.trim().length >= 5 && province != null && ward != null,
                icon = Icons.Default.Save,
                onClick = { onSave(GhnSenderRequest(address, province!!.id.toInt(), ward!!.id)) }
            )
        }
    }
}

internal fun suggestedSenderAddress(shop: GhnShop): String =
    shop.suggestedPickupAddress?.takeIf { it.isNotBlank() } ?: shop.address.orEmpty()

@Preview(name = "Form địa chỉ lấy hàng GHN", showBackground = true)
@Composable
private fun GhnSenderAddressFormPreview() {
    AgritechTheme {
        Column(Modifier.padding(16.dp)) {
            GhnSenderAddressForm(
                shop = GhnShop(
                    connected = true,
                    pending = false,
                    environment = "staging",
                    shopId = 192837,
                    name = "Nông trại Xanh Ba Vì",
                    address = "Thôn 2, Xã Vân Hòa, Ba Vì, Hà Nội",
                    senderAddress = GhnSenderAddress("Thôn 2, Xã Vân Hòa", 201, "1A0101", "Hà Nội", "Xã Vân Hòa")
                ),
                repo = null,
                busy = false,
                activeAction = null,
                forceOpen = true,
                onSave = {},
                onDraftChange = {}
            )
        }
    }
}
