package com.example.agritech_mobile.ui.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agritech_mobile.ui.theme.AgritechTheme
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.example.agritech_mobile.data.remote.dto.GhnArea
import com.example.agritech_mobile.data.remote.dto.GhnShop
import com.example.agritech_mobile.data.remote.dto.GhnSenderRequest
import com.example.agritech_mobile.data.remote.dto.GhnParcelRequest
import com.example.agritech_mobile.data.remote.dto.GhnQuote
import com.example.agritech_mobile.data.remote.dto.GhnShipment
import com.example.agritech_mobile.data.repository.GhnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.agritech_mobile.ui.cart.SummaryRow
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@HiltViewModel
class GhnViewModel @Inject constructor(val repository: GhnRepository) : ViewModel()

@Composable
fun GhnShipmentDialog(
    orderId: String, seller: Boolean, onDismiss: () -> Unit, onChanged: () -> Unit,
    viewModel: GhnViewModel = hiltViewModel()
) {
    val repo = viewModel.repository
    val scope = rememberCoroutineScope()
    var shipment by remember(orderId) { mutableStateOf<GhnShipment?>(null) }
    var shop by remember { mutableStateOf<GhnShop?>(null) }
    var senderNeedsUpdate by remember { mutableStateOf(false) }
    var senderDraft by remember { mutableStateOf<GhnSenderRequest?>(null) }
    var provinces by remember { mutableStateOf(emptyList<GhnArea>()) }
    var wards by remember { mutableStateOf(emptyList<GhnArea>()) }
    var province by remember { mutableStateOf<GhnArea?>(null) }
    var ward by remember { mutableStateOf<GhnArea?>(null) }
    var autoSelectRecipientArea by remember(orderId) { mutableStateOf(true) }
    var areasLoading by remember { mutableStateOf(false) }
    var recipientAreaLoading by remember { mutableStateOf(false) }
    var weight by remember { mutableStateOf("") }
    var length by remember { mutableStateOf("") }
    var width by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var activeAction by remember { mutableStateOf<String?>(null) }
    val busy = activeAction != null
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var quote by remember { mutableStateOf<GhnQuote?>(null) }
    var quotedRequest by remember { mutableStateOf<GhnParcelRequest?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var confirmSimulation by remember { mutableStateOf(false) }

    fun runAction(tag: String, block: suspend () -> Unit) {
        if (busy) return
        activeAction = tag
        error = null
        scope.launch {
            try { block() } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                error = e.message ?: "Đã xảy ra lỗi. Vui lòng thử lại."
                if (e.message?.contains("FROM_ADDRESS_CONVERT_FAIL") == true) senderNeedsUpdate = true
            }
            finally { activeAction = null }
        }
    }

    fun shipmentAction(action: String) {
        runAction(action) {
            try {
                shipment = repo.action(orderId, action)
                if (action == "release") {
                    quote = null; quotedRequest = null
                    notice = if (shipment?.orderCode != null)
                        "GHN đã có vận đơn. Bạn có thể theo dõi hoặc hủy vận đơn nếu chưa bàn giao."
                    else "GHN xác nhận chưa có vận đơn. Đóng cửa sổ để tự giao hoặc hủy đơn, hoặc sửa thông tin và báo giá lại."
                } else if (action == "retry") {
                    notice = "Đã gửi yêu cầu tạo lại vận đơn GHN."
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                try { shipment = repo.view(orderId) }
                catch (cancel: CancellationException) { throw cancel }
                catch (_: Exception) { /* Keep the last known state. */ }
                throw e
            } finally { onChanged() }
        }
    }

    LaunchedEffect(orderId) {
        activeAction = "load"
        try {
            shipment = repo.view(orderId)
            if (seller) shop = repo.shop()
        }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message ?: "Không tải được thông tin GHN." }
        finally { activeAction = null }
    }
    LaunchedEffect(seller, shop?.connected, shipment?.recipientAddress, shipment?.orderCode, shipment?.pendingCreation) {
        val current = shipment ?: return@LaunchedEffect
        if (!seller || shop?.connected != true || current.orderCode != null || current.pendingCreation || current.orderStatus !in listOf(null, "CONFIRMED")) return@LaunchedEffect
        areasLoading = true
        try {
            if (provinces.isEmpty()) provinces = repo.areas("provinces")
            if (autoSelectRecipientArea && province == null) province = matchRecipientProvince(current.recipientAddress, provinces)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { areasLoading = false }
    }
    LaunchedEffect(province?.id, shipment?.recipientAddress) {
        wards = emptyList()
        ward = null
        val selectedProvince = province ?: return@LaunchedEffect
        recipientAreaLoading = true
        try {
            wards = repo.areas("wards", selectedProvince.id.toInt())
            if (autoSelectRecipientArea) ward = matchRecipientWard(shipment?.recipientAddress.orEmpty(), selectedProvince, wards)
        }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { recipientAreaLoading = false }
    }
    LaunchedEffect(province, ward, weight, length, width, height, senderDraft) {
        quote = null; quotedRequest = null
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                Column(Modifier.fillMaxWidth().heightIn(max = 720.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (shipment?.orderCode != null && shipment?.status != "simulation") "Vận đơn GHN cũ" else "Cước tham khảo GHN",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            val env = shipment?.environment ?: shop?.environment
                            if (env != null) {
                                Text(
                                    text = if (env == "staging") "Môi trường thử nghiệm" else "Môi trường thật",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (env == "staging") Color(0xFFB26A00) else GhnGreen
                                )
                            }
                        }
                        IconButton(enabled = !busy, onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng")
                        }
                    }

                    if (busy || areasLoading || recipientAreaLoading) {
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
                        error?.let {
                            GhnStatusBanner(it, isError = true)
                            GhnOutlinedActionButton(
                                text = "Tải lại thông tin vận đơn",
                                loadingText = "Đang tải lại...",
                                loading = activeAction == "reload_view",
                                enabled = !busy,
                                icon = Icons.Default.Refresh,
                                onClick = { runAction("reload_view") { shipment = repo.view(orderId) } }
                            )
                        }

                        shipment?.let { current ->
                            GhnSectionCard(title = "Thông tin người nhận", icon = Icons.Default.LocationOn) {
                                Text(
                                    current.recipientName ?: "Chưa có tên người nhận",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    current.recipientAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (current.status == "simulation" && current.environment == "staging") {
                                GhnSectionCard(title = "Trạng thái giao hàng", icon = Icons.Default.LocalShipping) {
                                    Text("Đơn thử nghiệm do người bán tự cập nhật giao hàng.")
                                    current.shippingFee?.let { GhnFeeSummary(current.customerShippingFee, it) }
                                }
                            } else if (current.orderCode != null || current.pendingCreation) {
                                GhnSectionCard(title = "Chi tiết vận đơn", icon = Icons.Default.LocalShipping) {
                                    SummaryRow("Mã vận đơn", current.orderCode ?: "Đang đối chiếu")
                                    Surface(color = GhnSoftGreen, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            ghnStatusLabel(current.status),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = GhnGreen
                                        )
                                    }
                                    if (seller) current.shippingFee?.let { GhnFeeSummary(current.customerShippingFee, it) }
                                    else SummaryRow("Phí giao đã chốt", ghnMoney(current.customerShippingFee))
                                    current.expectedDeliveryTime?.let { SummaryRow("Dự kiến giao", it) }
                                    current.updatedAt?.let {
                                        Text(
                                            "Cập nhật lần cuối: $it",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (seller && current.environment == "staging" && current.orderStatus in listOf("CONFIRMED", "SHIPPING")) {
                                        GhnOutlinedActionButton(
                                            text = "Chuyển sang tự giao mô phỏng",
                                            loadingText = "Đang chuyển...",
                                            loading = activeAction == "simulation",
                                            enabled = !busy,
                                            onClick = { confirmSimulation = true }
                                        )
                                    }
                                    if (current.pendingCreation && seller) {
                                        Text(
                                            "Thử lại dùng cùng thông tin đã gửi. Nếu muốn sửa thông tin, tự giao hoặc hủy đơn, hãy kiểm tra yêu cầu với GHN trước.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        GhnActionButton(
                                            text = "Thử tạo lại",
                                            loadingText = "Đang thử tạo lại...",
                                            loading = activeAction == "retry",
                                            enabled = !busy,
                                            icon = Icons.Default.Refresh,
                                            onClick = { shipmentAction("retry") }
                                        )
                                        GhnOutlinedActionButton(
                                            text = "Kiểm tra để tự giao / hủy đơn",
                                            loadingText = "Đang kiểm tra GHN...",
                                            loading = activeAction == "release",
                                            enabled = !busy,
                                            onClick = { shipmentAction("release") }
                                        )
                                    } else if (current.orderCode != null) {
                                        GhnActionButton(
                                            text = "Cập nhật từ GHN",
                                            loadingText = "Đang cập nhật từ GHN...",
                                            loading = activeAction == "refresh",
                                            enabled = !busy,
                                            icon = Icons.Default.Refresh,
                                            onClick = {
                                                runAction("refresh") {
                                                    shipment = repo.action(orderId, "refresh")
                                                    onChanged()
                                                    notice = "Đã cập nhật trạng thái mới nhất từ GHN."
                                                }
                                            }
                                        )
                                        if (seller && current.status in listOf("ready_to_pick", "picking", "money_collect_picking")) {
                                            GhnOutlinedActionButton(
                                                text = "Hủy vận đơn GHN",
                                                loadingText = "Đang hủy vận đơn...",
                                                loading = activeAction == "cancel",
                                                enabled = !busy,
                                                icon = Icons.Default.Cancel,
                                                isDestructive = true,
                                                onClick = { confirmCancel = true }
                                            )
                                        }
                                    }
                                }
                            } else if (seller && current.orderStatus in listOf(null, "CONFIRMED")) {
                                Text(
                                    "GHN chỉ báo cước. Bạn tự tổ chức và cập nhật giao hàng.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (current.status == "quote_only") {
                                    current.shippingFee?.let {
                                        GhnSectionCard {
                                            SummaryRow("Cước đã lưu", ghnMoney(it))
                                        }
                                    }
                                }
                                GhnShopSetup(
                                    shop = shop,
                                    busy = busy,
                                    activeAction = activeAction,
                                    repo = repo,
                                    senderNeedsUpdate = senderNeedsUpdate,
                                    onSenderDraftChange = { senderDraft = it },
                                    onSaveSender = { request ->
                                        runAction("save_sender") {
                                            shop = repo.senderAddress(request)
                                            senderNeedsUpdate = false; quote = null; quotedRequest = null
                                            notice = "Đã lưu địa chỉ lấy hàng. Bấm lấy báo giá GHN lại."
                                        }
                                    },
                                    onConnect = {
                                        runAction("connect") {
                                            shop = repo.connectShop()
                                            notice = shop?.let(::ghnShopResultMessage)
                                        }
                                    },
                                    onReload = { runAction("reload_shop") { shop = repo.shop() } },
                                    onRegister = { request ->
                                        runAction("register") {
                                            try {
                                                shop = repo.registerShop(request)
                                                notice = shop?.let(::ghnShopResultMessage)
                                            }
                                            catch (e: CancellationException) { throw e }
                                            catch (e: Exception) {
                                                try { shop = repo.shop() }
                                                catch (cancel: CancellationException) { throw cancel }
                                                catch (_: Exception) { }
                                                throw e
                                            }
                                        }
                                    }
                                )
                                if (shop?.connected == true) {
                                    GhnSectionCard(title = "Khu vực người nhận & gói hàng", icon = Icons.Default.Calculate) {
                                        Text(
                                            if (autoSelectRecipientArea && province != null && ward != null) "Đã điền theo địa chỉ người mua."
                                            else "Chọn khu vực khớp địa chỉ người mua ở trên.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (provinces.isEmpty()) {
                                            GhnOutlinedActionButton(
                                                text = "Tải địa chỉ GHN",
                                                loadingText = "Đang tải địa chỉ GHN...",
                                                loading = activeAction == "load_areas" || areasLoading,
                                                enabled = !busy && !areasLoading,
                                                icon = Icons.Default.Refresh,
                                                onClick = {
                                                    runAction("load_areas") {
                                                        provinces = repo.areas("provinces")
                                                        if (autoSelectRecipientArea) province = matchRecipientProvince(current.recipientAddress, provinces)
                                                    }
                                                }
                                            )
                                        }
                                        GhnAreaPicker(
                                            label = "Tỉnh/thành",
                                            selected = province,
                                            values = provinces,
                                            enabled = !busy && !areasLoading && !recipientAreaLoading,
                                            loading = areasLoading
                                        ) {
                                            autoSelectRecipientArea = false; province = it; ward = null
                                        }
                                        GhnAreaPicker(
                                            label = "Phường/xã",
                                            selected = ward,
                                            values = wards,
                                            enabled = !busy && !recipientAreaLoading,
                                            loading = recipientAreaLoading
                                        ) {
                                            autoSelectRecipientArea = false; ward = it
                                        }
                                        OutlinedTextField(
                                            value = weight,
                                            onValueChange = { value ->
                                                if (value.length <= 6 && value.matches(Regex("[0-9]*([.,][0-9]{0,3})?"))) weight = value
                                            },
                                            label = { Text("Khối lượng cả bao bì (kg)") },
                                            supportingText = { Text("Ví dụ: 2 = 2 kg · dưới 20 kg") },
                                            enabled = !busy,
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(Modifier.weight(1f)) { GhnNumberField("Dài (cm)", length, !busy) { length = it } }
                                            Box(Modifier.weight(1f)) { GhnNumberField("Rộng (cm)", width, !busy) { width = it } }
                                            Box(Modifier.weight(1f)) { GhnNumberField("Cao (cm)", height, !busy) { height = it } }
                                        }
                                        GhnActionButton(
                                            text = "Lấy báo giá GHN",
                                            loadingText = "Đang lấy báo giá GHN...",
                                            loading = activeAction == "quote",
                                            enabled = !busy && !areasLoading && !recipientAreaLoading && province != null && ward != null && senderDraft != null,
                                            icon = Icons.Default.Calculate,
                                            onClick = {
                                                runAction("quote") {
                                                    val pickup = requireNotNull(senderDraft) { "Chọn đủ khu vực lấy hàng trước khi báo giá." }
                                                    val savedPickup = shop?.senderAddress?.let { GhnSenderRequest(it.address, it.provinceId, it.wardCode) }
                                                    if (pickup != savedPickup) {
                                                        shop = repo.senderAddress(pickup)
                                                        senderNeedsUpdate = false
                                                    }
                                                    val grams = parcelWeightGrams(weight)
                                                    val request = GhnParcelRequest(
                                                        province?.id?.toIntOrNull() ?: 0, 0, ward?.id ?: "",
                                                        grams, length.toIntOrNull() ?: 0, width.toIntOrNull() ?: 0, height.toIntOrNull() ?: 0
                                                    )
                                                    quote = repo.quote(orderId, request)
                                                    quotedRequest = request
                                                    notice = "Đã nhận báo giá từ GHN."
                                                }
                                            }
                                        )
                                        quote?.let { price ->
                                            GhnFeeSummary(price.customerShippingFee, price.fee)
                                            GhnActionButton(
                                                text = "Lưu cước tham khảo",
                                                loadingText = "Đang lưu cước...",
                                                loading = activeAction == "save_quote",
                                                enabled = !busy && quotedRequest != null,
                                                icon = Icons.Default.Save,
                                                onClick = { confirm = true }
                                            )
                                        }
                                    }
                                }
                            } else if (current.status == "quote_only") {
                                GhnSectionCard {
                                    current.shippingFee?.let { SummaryRow("Cước tham khảo đã lưu", ghnMoney(it)) }
                                    Text(
                                        "Người bán tự tổ chức và cập nhật giao hàng.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    "Chưa có cước tham khảo GHN.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Lưu cước tham khảo?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                quote?.let { GhnFeeSummary(it.customerShippingFee, it.fee) }
                Text("Chỉ lưu báo giá, không yêu cầu GHN lấy hàng. Bạn tự cập nhật đang giao và đã giao; chi phí thực tế ghi riêng.")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                val request = quotedRequest?.copy(expectedFee = quote?.fee) ?: return@TextButton
                runAction("save_quote") {
                    try {
                        shipment = repo.reference(orderId, request)
                        quote = null; quotedRequest = null; onChanged()
                        notice = "Đã lưu cước. Đóng cửa sổ để bắt đầu giao và xác nhận đã giao."
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) {
                        shipment = runCatching { repo.view(orderId) }.getOrNull() ?: shipment
                        onChanged(); throw e
                    }
                }
            }) { Text("Lưu cước", color = GhnGreen, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Quay lại") } }
    )

    if (confirmSimulation) AlertDialog(
        onDismissRequest = { confirmSimulation = false },
        title = { Text("Tự giao mô phỏng?") },
        text = { Text("Đơn thử nghiệm sẽ do bạn tự cập nhật đang giao và đã giao. Trạng thái GHN sẽ không được đồng bộ vào đơn nữa.") },
        confirmButton = {
            TextButton(onClick = {
                confirmSimulation = false
                runAction("simulation") {
                    shipment = repo.action(orderId, "simulation")
                    onChanged()
                    notice = "Đã chuyển sang tự giao mô phỏng."
                }
            }) { Text("Chuyển sang mô phỏng", color = GhnGreen, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = { confirmSimulation = false }) { Text("Quay lại") } }
    )

    if (confirmCancel) AlertDialog(
        onDismissRequest = { confirmCancel = false },
        title = { Text("Hủy vận đơn GHN?") },
        text = { Text("Chỉ hủy yêu cầu giao qua GHN. Đơn mua hàng vẫn được giữ để bạn tự giao hoặc xử lý tiếp.") },
        confirmButton = {
            TextButton(onClick = {
                confirmCancel = false
                runAction("cancel") {
                    shipment = repo.action(orderId, "cancel")
                    onChanged()
                    notice = "Đã hủy vận đơn GHN."
                }
            }) { Text("Hủy vận đơn", color = GhnErrorText, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Quay lại") } }
    )
}

@Composable
private fun GhnNumberField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) onChange(it) },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun GhnAreaPicker(
    label: String,
    selected: GhnArea?,
    values: List<GhnArea>,
    enabled: Boolean,
    loading: Boolean = false,
    onSelect: (GhnArea) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    OutlinedButton(
        enabled = enabled && values.isNotEmpty() && !loading,
        onClick = { search = ""; open = true },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected != null) GhnGreen.copy(alpha = 0.55f) else GhnCardBorder),
        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (loading) "Đang tải $label..." else selected?.name ?: label,
                color = if (selected != null) Color(0xFF1E2B1E) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected != null) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = GhnGreen)
            } else {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(label, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Tìm kiếm") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val filtered = values.filter { it.name.contains(search, ignoreCase = true) }
                if (filtered.isEmpty()) {
                    Text(
                        "Không tìm thấy khu vực phù hợp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(filtered.size) { index ->
                            val item = filtered[index]
                            val isSelected = item.id == selected?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(item); open = false }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.name,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) GhnGreen else Color.Unspecified
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = GhnGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (index < filtered.lastIndex) HorizontalDivider(color = Color(0xFFF0F3F0))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Đóng") } }
    )
}

internal fun parcelWeightGrams(value: String): Int {
    val grams = try { BigDecimal(value.replace(',', '.')).multiply(BigDecimal(1000)).intValueExact() }
    catch (_: NumberFormatException) { throw IllegalArgumentException("Nhập khối lượng bằng kg, ví dụ 2 hoặc 0,5.") }
    catch (_: ArithmeticException) { throw IllegalArgumentException("Khối lượng không hợp lệ.") }
    require(grams in 1..19999) { "Khối lượng phải từ 0,001 kg và dưới 20 kg." }
    return grams
}

internal fun ghnMoney(value: Long): String = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(value) + " đ"

@Composable
internal fun GhnFeeSummary(customerFee: Long, carrierFee: Long) {
    val extra = carrierFee - customerFee
    Surface(
        color = GhnSoftGreen.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFC8E2CB))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SummaryRow("Khách trả ship", ghnMoney(customerFee))
            SummaryRow("Cước GHN dự kiến", ghnMoney(carrierFee))
            SummaryRow(if (extra > 0) "Bạn dự kiến bù" else "Dư phí giao dự kiến", ghnMoney(kotlin.math.abs(extra)))
            Text(
                "Phí khách đã chốt được giữ nguyên. Chi phí thực tế được ghi riêng khi quyết toán.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun ghnStatusLabel(status: String?): String = when (status) {
    "quote_only" -> "Đã lưu cước tham khảo GHN"
    "simulation" -> "Tự giao mô phỏng; người bán cập nhật trạng thái"
    "creating" -> "Đang đối chiếu yêu cầu tạo vận đơn"
    "create_rejected" -> "GHN từ chối tạo vận đơn. Có thể kiểm tra để sửa thông tin hoặc chuyển sang tự giao."
    "not_created" -> "GHN xác nhận chưa có vận đơn"
    "ready_to_pick" -> "GHN đang chờ lấy hàng"
    "picking", "money_collect_picking" -> "GHN đang lấy hàng"
    "picked", "storing", "transporting", "sorting" -> "GHN đã nhận và đang vận chuyển"
    "delivering", "money_collect_delivering" -> "GHN đang giao cho người nhận"
    "delivered" -> "GHN đã giao thành công"
    "delivery_fail" -> "Giao chưa thành công, chờ GHN xử lý tiếp"
    "cancel" -> "Vận đơn GHN đã hủy"
    "returned" -> "Hàng đã hoàn về, cần người bán kiểm tra"
    "waiting_to_return", "return", "return_transporting", "return_sorting", "returning", "return_fail" -> "GHN đang xử lý hoàn hàng"
    "lost", "damage" -> "Vận đơn có sự cố, liên hệ GHN"
    null -> "Chưa gửi GHN"
    else -> "Trạng thái GHN: $status"
}

@Preview(name = "GHN • Tóm tắt cước & chọn khu vực", showBackground = true)
@Composable
private fun GhnShipmentComponentsPreview() {
    AgritechTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GhnSectionCard(title = "Khu vực người nhận", icon = Icons.Default.LocationOn) {
                GhnAreaPicker(
                    label = "Tỉnh/thành",
                    selected = GhnArea("201", "Hà Nội"),
                    values = listOf(GhnArea("201", "Hà Nội"), GhnArea("202", "TP. Hồ Chí Minh")),
                    enabled = true,
                    onSelect = {}
                )
            }
            GhnFeeSummary(customerFee = 25000L, carrierFee = 32000L)
        }
    }
}
