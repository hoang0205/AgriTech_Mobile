package com.example.agritech_mobile.ui.order

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.agritech_mobile.data.remote.dto.OrderComplaintContext
import com.example.agritech_mobile.data.remote.dto.OrderComplaintEvent
import com.example.agritech_mobile.data.remote.dto.OrderComplaintResponse
import com.example.agritech_mobile.ui.theme.AgritechTheme

private val complaintReasons = linkedMapOf(
    "NOT_RECEIVED" to "Chưa nhận được hàng", "DAMAGED" to "Hàng hỏng / chất lượng không đúng",
    "MISSING_OR_WRONG" to "Thiếu hàng / giao sai hàng", "OTHER" to "Vấn đề khác"
)

private fun complaintStatus(status: String) = when (status) {
    "OPEN" -> "Chờ xử lý"; "REVIEWING" -> "Đang xem xét"; "RESOLVED" -> "Đã giải quyết"; "REJECTED" -> "Đã từ chối"; else -> status
}

@Composable
fun OrderComplaintDialog(
    orderId: Long, onDismiss: () -> Unit, onChanged: () -> Unit,
    viewModel: OrderComplaintViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var reason by rememberSaveable(orderId) { mutableStateOf("NOT_RECEIVED") }
    var description by rememberSaveable(orderId) { mutableStateOf("") }
    var imagePaths by rememberSaveable(orderId) { mutableStateOf(arrayListOf<String>()) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(3)) { uris ->
            if (!state.busy) {
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                imagePaths = ArrayList((imagePaths + uris.map { it.toString() }).distinct().take(3))
            }
        }
    LaunchedEffect(orderId) { viewModel.load(orderId) }
    LaunchedEffect(state.submitted) { if (state.submitted) onChanged() }
    Dialog(onDismissRequest = { if (!state.busy) onDismiss() }) {
        OrderComplaintDialogContent(
            orderId = orderId,
            state = state,
            reason = reason,
            description = description,
            imagePaths = imagePaths,
            onReasonChange = { reason = it },
            onDescriptionChange = { if (it.length <= 2000) description = it },
            onPickImages = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemoveImage = { path -> imagePaths = ArrayList(imagePaths - path) },
            onReload = { viewModel.load(orderId) },
            onSubmit = {
                viewModel.submit(
                    orderId,
                    reason,
                    description,
                    imagePaths.map(Uri::parse)
                )
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun OrderComplaintDialogContent(
    orderId: Long,
    state: OrderComplaintUiState,
    reason: String,
    description: String,
    imagePaths: List<String>,
    onReasonChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPickImages: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onReload: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(shape = RoundedCornerShape(20.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Khiếu nại đơn #$orderId",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (state.loading || state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                if (!state.busy) TextButton(onClick = onReload) { Text("Tải lại") }
            }
            val complaint = state.context?.complaint
            if (complaint != null) {
                Text(
                    complaintStatus(complaint.status),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (complaint.status in listOf("OPEN", "REVIEWING")) Text(
                    if (complaint.orderStatus == "COMPLETED")
                        "Khiếu nại đang chờ admin xử lý." else "Đơn đang tạm dừng hoàn thành trong khi admin xử lý."
                )
                complaint.outcome?.let {
                    Text(
                        "Kết quả: " + when (it) {
                            "COMPLETE_ORDER" -> "Admin xác nhận hoàn thành đơn"
                            "CANCEL_ORDER" -> "Admin đã đóng / hủy đơn"
                            else -> "Giữ nguyên trạng thái đơn"
                        }, fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    complaintReasons[complaint.reason] ?: complaint.reason,
                    fontWeight = FontWeight.SemiBold
                )
                Text(complaint.description)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    complaint.imageUrls.forEach { url ->
                        AsyncImage(
                            url,
                            "Ảnh minh chứng",
                            Modifier.size(90.dp)
                        )
                    }
                }
                Text("Lịch sử xử lý", fontWeight = FontWeight.Bold)
                complaint.events.forEach { event ->
                    Text(
                        "${complaintStatus(event.status)} • ${
                            event.occurredAt.replace('T', ' ').take(16)
                        }", style = MaterialTheme.typography.labelMedium
                    )
                    Text(event.message, style = MaterialTheme.typography.bodyMedium)
                }
            } else if (state.context?.canCreate == true) {
                Text(
                    "Khiếu nại sẽ được gửi tới admin. Đơn tạm dừng tự hoàn thành trong thời gian xử lý.",
                    style = MaterialTheme.typography.bodySmall
                )
                complaintReasons.forEach { (key, label) ->
                    Row {
                        RadioButton(
                            reason == key,
                            onClick = { onReasonChange(key) },
                            enabled = !state.busy
                        )
                        TextButton(onClick = { onReasonChange(key) }, enabled = !state.busy) {
                            Text(
                                label
                            )
                        }
                    }
                }
                OutlinedTextField(
                    description, onDescriptionChange, label = { Text("Mô tả sự việc") },
                    supportingText = { Text("${description.trim().length}/2000 ký tự • tối thiểu 10") },
                    minLines = 3, enabled = !state.busy, modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onPickImages,
                    enabled = !state.busy && imagePaths.size < 3, modifier = Modifier.fillMaxWidth()
                ) { Text("Thêm ảnh minh chứng (${imagePaths.size}/3)") }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    imagePaths.forEach { path ->
                        Column {
                            AsyncImage(Uri.parse(path), "Ảnh đã chọn", Modifier.size(72.dp))
                            TextButton(
                                onClick = { onRemoveImage(path) },
                                enabled = !state.busy
                            ) { Text("Xóa") }
                        }
                    }
                }
                Button(
                    onClick = onSubmit,
                    enabled = !state.busy && description.trim().length in 10..2000,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                ) { Text(if (state.busy) "Đang gửi…" else "Gửi khiếu nại") }
            } else if (!state.loading && state.error == null) Text("Đơn chưa đủ điều kiện gửi khiếu nại hoặc đã hết thời hạn.")
            TextButton(
                onClick = onDismiss,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Đóng") }
        }
    }
}

@Preview(name = "Khiếu nại • Tạo mới", showBackground = true)
@Composable
private fun OrderComplaintCreatePreview() {
    AgritechTheme {
        OrderComplaintDialogContent(
            orderId = 1024L,
            state = OrderComplaintUiState(
                loading = false,
                context = OrderComplaintContext(complaint = null, canCreate = true)
            ),
            reason = "DAMAGED",
            description = "Hộp cà chua bị dập nát nhiều quả khi nhận hàng.",
            imagePaths = emptyList(),
            onReasonChange = {},
            onDescriptionChange = {},
            onPickImages = {},
            onRemoveImage = {},
            onReload = {},
            onSubmit = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Khiếu nại • Đang xử lý", showBackground = true)
@Composable
private fun OrderComplaintExistingPreview() {
    AgritechTheme {
        OrderComplaintDialogContent(
            orderId = 1024L,
            state = OrderComplaintUiState(
                loading = false,
                context = OrderComplaintContext(
                    canCreate = false,
                    complaint = OrderComplaintResponse(
                        id = 12L,
                        orderId = 1024L,
                        reporterName = "Nguyễn Văn An",
                        reason = "DAMAGED",
                        description = "Hộp cà chua bị dập nát nhiều quả khi nhận hàng.",
                        imageUrls = emptyList(),
                        status = "REVIEWING",
                        adminReply = "Admin đã tiếp nhận và đang liên hệ người bán.",
                        createdAt = "2026-10-24T15:00:00",
                        updatedAt = "2026-10-24T16:00:00",
                        orderStatus = "SHIPPING",
                        sellerDeliveredAt = "2026-10-24T14:00:00",
                        buyerReceivedAt = null,
                        events = listOf(
                            OrderComplaintEvent(
                                "OPEN",
                                "Người mua đã gửi khiếu nại.",
                                "2026-10-24T15:00:00"
                            ),
                            OrderComplaintEvent(
                                "REVIEWING",
                                "Admin đang xác minh với người bán.",
                                "2026-10-24T16:00:00"
                            )
                        )
                    )
                )
            ),
            reason = "DAMAGED",
            description = "",
            imagePaths = emptyList(),
            onReasonChange = {},
            onDescriptionChange = {},
            onPickImages = {},
            onRemoveImage = {},
            onReload = {},
            onSubmit = {},
            onDismiss = {}
        )
    }
}
