package com.example.agritech_mobile.ui.order

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.agritech_mobile.ui.cart.SummaryRow
import com.example.agritech_mobile.ui.theme.AgritechTheme
import com.example.agritech_mobile.data.remote.dto.DeliveryManagement
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun DeliveryManagementDialog(
    orderId: String, onDismiss: () -> Unit, onChanged: () -> Unit, onGhn: () -> Unit,
    viewModel: GhnViewModel = hiltViewModel()
) {
    val repo = viewModel.repository
    val scope = rememberCoroutineScope()
    var data by remember(orderId) { mutableStateOf<DeliveryManagement?>(null) }
    var cost by remember(orderId) { mutableStateOf("") }
    var activeAction by remember { mutableStateOf<String?>(null) }
    val busy = activeAction != null
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var showOtherDelivery by remember(orderId) { mutableStateOf(false) }

    fun action(tag: String, block: suspend () -> Unit) {
        if (busy) return
        activeAction = tag
        error = null
        notice = null
        scope.launch {
            try { block() } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Đã xảy ra lỗi. Vui lòng thử lại." }
            finally { activeAction = null }
        }
    }

    LaunchedEffect(orderId) {
        activeAction = "load"
        try {
            data = repo.delivery(orderId)
            cost = data?.actualCost?.toString().orEmpty()
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message ?: "Không tải được thông tin giao hàng." }
        finally { activeAction = null }
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                Column(Modifier.fillMaxWidth().heightIn(max = 680.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Giao hàng & chi phí",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            data?.method?.let { method ->
                                Text(
                                    deliveryMethodLabel(method),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GhnGreen
                                )
                            }
                        }
                        IconButton(enabled = !busy, onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng")
                        }
                    }

                    if (busy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = GhnGreen,
                            trackColor = GhnSoftGreen
                        )
                    } else {
                        HorizontalDivider(color = GhnCardBorder)
                    }

                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        notice?.let { GhnStatusBanner(it, isError = false) }
                        error?.let { GhnStatusBanner(it, isError = true) }

                        data?.let { current ->
                            GhnSectionCard(title = "Hình thức giao hàng", icon = Icons.Default.LocalShipping) {
                                SummaryRow("Cách giao", deliveryMethodLabel(current.method))
                                SummaryRow("Phí thu khách", ghnMoney(current.customerShippingFee))

                                if (current.status == "CONFIRMED" && !current.ghnActive) {
                                    if (current.method == "SELF") {
                                        Surface(
                                            color = GhnSoftGreen,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = GhnGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    "Đã chọn tự tổ chức giao",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = GhnGreen
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            "Tự giao hoặc thuê người giao.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        GhnActionButton(
                                            text = "Tự tổ chức giao",
                                            loadingText = "Đang chọn tự giao...",
                                            loading = activeAction == "self",
                                            enabled = !busy,
                                            onClick = {
                                                action("self") {
                                                    data = repo.chooseDelivery(orderId, "SELF")
                                                    onChanged()
                                                    notice = "Đã chọn hình thức tự tổ chức giao."
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            GhnSectionCard(title = "Chi phí giao thực tế", icon = Icons.Default.Payments) {
                                Text(
                                    "Gồm phí giao và hoàn hàng đã phát sinh.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = cost,
                                    onValueChange = { value ->
                                        if (value.length <= 9 && value.all(Char::isDigit)) cost = value
                                    },
                                    enabled = !busy,
                                    singleLine = true,
                                    label = { Text("Chi phí thực tế (đ)") },
                                    supportingText = { Text("Trống: chưa ghi · 0 đ: không phát sinh") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GhnActionButton(
                                    text = "Lưu chi phí",
                                    loadingText = "Đang lưu chi phí...",
                                    loading = activeAction == "save_cost",
                                    enabled = !busy,
                                    icon = Icons.Default.Save,
                                    onClick = {
                                        action("save_cost") {
                                            val amount = if (cost.isBlank()) null else cost.toLongOrNull()
                                                ?: throw IllegalArgumentException("Chi phí không hợp lệ.")
                                            data = repo.shippingCost(orderId, amount)
                                            onChanged()
                                            notice = if (amount == null) "Chưa ghi chi phí; lợi nhuận chưa xác định."
                                                else "Đã lưu chi phí giao hàng (${ghnMoney(amount)})."
                                        }
                                    }
                                )
                                if (current.status == "CANCELLED") {
                                    Text(
                                        "Đơn hủy chỉ ghi chi phí phát sinh.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    SummaryRow(
                                        "Chênh lệch giao hàng",
                                        current.actualCost?.let { ghnMoney(current.customerShippingFee - it) } ?: "Chưa rõ"
                                    )
                                }
                            }

                            if (current.ghnActive || current.method == "GHN" || current.ghnEstimatedFee != null) {
                                GhnSectionCard(title = "Thông tin cước GHN", icon = Icons.Default.Calculate) {
                                    current.ghnEstimatedFee?.let {
                                        if (current.status != "CANCELLED") GhnFeeSummary(current.customerShippingFee, it)
                                        Text(
                                            "Cước tham khảo chưa phải chi phí thực tế. Chỉ lưu khoản đã phát sinh để tính lợi nhuận.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        GhnOutlinedActionButton(
                                            text = "Điền cước GHN vào chi phí",
                                            loadingText = "Đang điền...",
                                            loading = false,
                                            enabled = !busy,
                                            onClick = {
                                                cost = it.toString()
                                                error = null
                                                notice = "Đã điền ${ghnMoney(it)} vào ô chi phí. Bấm Lưu chi phí để xác nhận."
                                            }
                                        )
                                    }
                                    GhnOutlinedActionButton(
                                        text = if (current.ghnActive) "Xem vận đơn GHN cũ" else "Mở cước tham khảo GHN",
                                        loadingText = "Đang mở...",
                                        loading = false,
                                        enabled = !busy,
                                        onClick = onGhn
                                    )
                                }
                            }

                            if (current.status == "CONFIRMED" && !current.ghnActive && current.method != "GHN") {
                                TextButton(
                                    enabled = !busy,
                                    onClick = { showOtherDelivery = !showOtherDelivery },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (showOtherDelivery) "Thu gọn tùy chọn giao hàng" else "Tùy chọn giao hàng khác (GHN)",
                                        color = GhnGreen,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        if (showOtherDelivery) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = GhnGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (showOtherDelivery) {
                                    GhnSectionCard(title = "Tham khảo phí vận chuyển GHN", icon = Icons.Default.Calculate) {
                                        Text(
                                            "Tính cước dự kiến qua Giao Hàng Nhanh trước khi tự tổ chức giao.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        GhnOutlinedActionButton(
                                            text = "Tính cước GHN",
                                            loadingText = "Đang mở tính cước GHN...",
                                            loading = activeAction == "ghn_calc",
                                            enabled = !busy,
                                            icon = Icons.Default.LocalShipping,
                                            onClick = {
                                                action("ghn_calc") {
                                                    data = repo.chooseDelivery(orderId, "SELF")
                                                    onChanged()
                                                    onGhn()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (data == null && !busy) {
                            GhnOutlinedActionButton(
                                text = "Tải lại",
                                loadingText = "Đang tải lại...",
                                loading = activeAction == "load",
                                enabled = !busy,
                                onClick = {
                                    action("load") {
                                        data = repo.delivery(orderId)
                                        cost = data?.actualCost?.toString().orEmpty()
                                    }
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = GhnCardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(enabled = !busy, onClick = onDismiss) {
                            Text("Đóng", color = Color(0xFF455245), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

fun deliveryMethodLabel(method: String?) = when (method) {
    "SELF" -> "Tự tổ chức giao"
    "GHN" -> "Giao Hàng Nhanh"
    else -> "Chưa chọn"
}

@Preview(name = "Giao hàng & chi phí", showBackground = true)
@Composable
private fun DeliveryManagementPreview() {
    AgritechTheme {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Giao hàng & chi phí", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                GhnSectionCard(title = "Hình thức giao hàng", icon = Icons.Default.LocalShipping) {
                    SummaryRow("Cách giao", deliveryMethodLabel("SELF"))
                    SummaryRow("Phí thu khách", ghnMoney(25000L))
                }
                GhnSectionCard(title = "Chi phí giao thực tế", icon = Icons.Default.Payments) {
                    OutlinedTextField(
                        value = "20000",
                        onValueChange = {},
                        singleLine = true,
                        label = { Text("Chi phí thực tế (đ)") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    GhnActionButton("Lưu chi phí", "Đang lưu...", loading = false, enabled = true, icon = Icons.Default.Save, onClick = {})
                    SummaryRow("Chênh lệch giao hàng", ghnMoney(5000L))
                }
            }
        }
    }
}
