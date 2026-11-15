package com.example.agritech_mobile.ui.order

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import coil.compose.AsyncImage
import com.example.agritech_mobile.R
import com.example.agritech_mobile.ui.cart.SummaryRow
import com.example.agritech_mobile.ui.theme.AgritechTheme
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Locale

enum class OrderStatus(@StringRes val titleRes: Int) {
    PENDING(R.string.pending),
    CONFIRMED(R.string.confirmed),
    SHIPPING(R.string.shipping),
    COMPLETED(R.string.completed),
    CANCELLED(R.string.cancelled),

    UNPAID(R.string.unpaid)
}

data class SellerOrderItem(
    val id: String,
    val name: String,
    val quantityDesc: String,
    val itemTotal: Double,
    val imageUrl: String
)

data class SellerOrder(
    val orderId: String,
    val orderCode: String,
    val buyerName: String,
    val buyerAvatar: String,
    val dateTime: String,
    val status: OrderStatus,
    val items: List<SellerOrderItem>,
    val totalAmount: Double,
    val shippingFee: Long = 0,
    val ghnOrderCode: String? = null,
    val ghnStatus: String? = null,
    val ghnPendingCreation: Boolean = false,
    val deliveryMethod: String? = null,
    val actualShippingCost: Long? = null,
    val receiverName: String? = null,
    val receiverPhone: String? = null,
    val shippingAddress: String? = null,
    val sellerDeliveredAt: String? = null,
    val buyerReceivedAt: String? = null,
    val complaintOpen: Boolean = false
)

@Composable
fun SellerOrdersScreen(
    viewModel: OrderViewModel = hiltViewModel(),
    onOrderClick: (String) -> Unit = {}
) {
    var ghnOrderId by remember { mutableStateOf<String?>(null) }
    var deliveryOrderId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val orderState by viewModel.orderState.collectAsState()

    var orders by remember { mutableStateOf<List<SellerOrder>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LifecycleResumeEffect(viewModel) {
        viewModel.getSellerOrders()
        onPauseOrDispose { }
    }

    LaunchedEffect(orderState) {
        when (val state = orderState) {
            is OrderState.Loading -> {
                isLoading = true
            }

            is OrderState.OrderItemSuccess -> {
                isLoading = false
                orders = state.items?.map { res ->
                    SellerOrder(
                        orderId = res.orderId ?: "",
                        orderCode = "#ORD-${res.orderId?.takeLast(5)?.uppercase() ?: "UNKNOWN"}",
                        buyerName = res.buyerName ?: "Khách hàng",
                        buyerAvatar = "https://ui-avatars.com/api/?name=${
                            res.buyerName?.replace(
                                " ",
                                "+"
                            ) ?: "User"
                        }&background=random",
                        dateTime = formatDateTime(res.orderDate),
                        status = try {
                            OrderStatus.valueOf(res.status ?: "PENDING")
                        } catch (e: Exception) {
                            OrderStatus.PENDING
                        },
                        items = res.orderItems?.map { item ->
                            SellerOrderItem(
                                id = item.productName ?: "",
                                name = item.productName ?: "",
                                quantityDesc = "${item.quantity ?: 0.0} ${item.unit ?: ""} x ${item.price ?: 0.0}đ",
                                itemTotal = (item.quantity ?: 0.0) * (item.price ?: 0.0),
                                imageUrl = item.thumbnail ?: ""
                            )
                        } ?: emptyList(),
                        totalAmount = res.totalRevenueFromThisOrder + res.shippingFee.toDouble(),
                        shippingFee = res.shippingFee,
                        receiverName = res.receiverName?.takeIf { it.isNotBlank() } ?: res.buyerName,
                        receiverPhone = res.buyerPhone,
                        shippingAddress = res.shippingAddress,
                        ghnOrderCode = res.ghnOrderCode,
                        ghnStatus = res.ghnStatus,
                        ghnPendingCreation = res.ghnPendingCreation,
                        deliveryMethod = res.deliveryMethod,
                        actualShippingCost = res.actualShippingCost,
                        sellerDeliveredAt = res.sellerDeliveredAt,
                        buyerReceivedAt = res.buyerReceivedAt,
                        complaintOpen = res.complaintOpen
                    )
                } ?: emptyList()
            }

            is OrderState.OrderBuyerItemSuccess -> {
                isLoading = false
            }

            is OrderState.Success -> {
                isLoading = false
                Toast.makeText(context, state.message, Toast.LENGTH_SHORT).show()
                viewModel.getSellerOrders()
            }

            is OrderState.Error -> {
                isLoading = false
                Toast.makeText(context, state.error, Toast.LENGTH_SHORT).show()
            }

            is OrderState.Idle -> {
                isLoading = false
            }
        }
    }

    deliveryOrderId?.let { id ->
        DeliveryManagementDialog(id, onDismiss = { deliveryOrderId = null },
            onChanged = { viewModel.getSellerOrders() },
            onGhn = { deliveryOrderId = null; ghnOrderId = id })
    }
    ghnOrderId?.let { id ->
        GhnShipmentDialog(id, seller = true, onDismiss = { ghnOrderId = null }, onChanged = { viewModel.getSellerOrders() })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SellerOrdersContent(
            orders = orders,
            onOrderClick = onOrderClick,
            onGhnClick = { ghnOrderId = it },
            onDeliveryClick = { deliveryOrderId = it },
            onUpdateOrderStatus = { orderId, newStatus ->
                viewModel.updateOrderStatus(orderId, newStatus.name)
            },
        )

        if (isLoading && orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                color = Color(0xFF1B5E20),
                trackColor = Color(0xFFEAF5EC)
            )
        }
    }
}

@Composable
fun SellerOrdersContent(
    orders: List<SellerOrder>,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onGhnClick: (String) -> Unit = {},
    onDeliveryClick: (String) -> Unit = {},
    onOrderClick: (String) -> Unit = {},
) {
    val formatter = DecimalFormat("#,###")

    val tabs = OrderStatus.values()
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color(0xFFF8FAF9),
        topBar = {
            SellerOrdersTopBar(itemCount = orders.size)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF1F8F4))
                    .padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(tabs) { index, tab ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) Color(0xFF1B5E20) else Color(0xFFE0E0E0))
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(id = tab.titleRes),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) Color.White else Color(0xFF616161)
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val currentStatus = tabs[page]
                val filteredOrders = orders.filter { it.status == currentStatus }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (filteredOrders.isEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(100.dp))
                            EndOfListIndicator(text = stringResource(R.string.no_order))
                        }
                    } else {
                        items(filteredOrders) { order ->
                            SellerOrderCard(
                                onDetailClick = { onOrderClick(order.orderId) },
                                order = order,
                                formatter = formatter,
                                onGhnClick = { onGhnClick(order.orderId) },
                                onDeliveryClick = { onDeliveryClick(order.orderId) },
                                onUpdateStatus = { newStatus ->
                                    onUpdateOrderStatus(order.orderId, newStatus)
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                            EndOfListIndicator(text = stringResource(R.string.end_order))
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerOrdersTopBar(itemCount: Int) {
    val userAvatar by hiltViewModel<OrderViewModel>().userAvatar.collectAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (userAvatar.isNotBlank()) {
                AsyncImage(
                    model = userAvatar,
                    contentDescription = "Avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.order_title, itemCount),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = {}) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = "Notification",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun SellerOrderCard(
    order: SellerOrder,
    formatter: DecimalFormat,
    onUpdateStatus: (OrderStatus) -> Unit,
    onGhnClick: () -> Unit = {},
    onDeliveryClick: () -> Unit = {},
    onDetailClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onDetailClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(order.orderCode, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Color(0xFF757575))
                TextButton(onClick = onDetailClick) { Text("Xem chi tiết", color = Color(0xFF1B5E20)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = order.buyerAvatar,
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.buyerName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF212121)
                    )
                    Text(
                        text = order.dateTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF757575)
                    )
                }

                if (order.status == OrderStatus.PENDING) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1B5E20))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.new_order),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Thông tin nhận hàng", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold)
                        Text("Người nhận: ${order.receiverName?.takeIf { it.isNotBlank() } ?: order.buyerName}",
                            style = MaterialTheme.typography.bodyMedium)
                        Text("Số điện thoại: ${order.receiverPhone?.takeIf { it.isNotBlank() } ?: "Chưa có thông tin"}",
                            style = MaterialTheme.typography.bodyMedium)
                        Text("Địa chỉ: ${order.shippingAddress?.takeIf { it.isNotBlank() } ?: "Chưa có thông tin"}",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            order.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF212121)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.quantityDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF757575)
                        )
                    }
                    Text(
                        text = "${formatter.format(item.itemTotal).replace(',', '.')}đ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF212121)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFEEEEEE))
            Spacer(modifier = Modifier.height(16.dp))

            SummaryRow(
                label = "Tiền hàng",
                value = "${
                    formatter.format(
                        order.totalAmount - order.shippingFee.toDouble()
                    ).replace(',', '.')
                } đ"
            )

            Spacer(modifier = Modifier.height(8.dp))

            SummaryRow(
                label = "Phí giao hàng",
                value = "${
                    formatter.format(order.shippingFee).replace(',', '.')
                } đ"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.total_amount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF616161)
                )
                Text(
                    text = "${formatter.format(order.totalAmount).replace(',', '.')}đ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF1B5E20)
                )
            }

            if (order.status in listOf(OrderStatus.CONFIRMED, OrderStatus.SHIPPING, OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
                Spacer(Modifier.height(12.dp))
                if (order.deliveryMethod != null) {
                    SummaryRow("Cách giao", deliveryMethodLabel(order.deliveryMethod))
                    Spacer(Modifier.height(6.dp))
                }
                SummaryRow("Chi phí giao", order.actualShippingCost?.let { formatter.format(it) + " đ" } ?: "Chưa ghi")
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onDeliveryClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1B5E20))
                ) {
                    Text("Giao hàng & chi phí", fontWeight = FontWeight.SemiBold)
                }
            }

            if (order.ghnOrderCode != null || order.ghnPendingCreation) {
                Spacer(Modifier.height(12.dp))
                if (order.ghnStatus != null) Text(ghnStatusLabel(order.ghnStatus),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                order.ghnOrderCode?.let { Text("${if (order.ghnStatus == "simulation") "Mã thử nghiệm cũ" else "GHN"} · $it", style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onGhnClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1B5E20))
                ) {
                    Text(
                        if (order.ghnStatus == "simulation") "Chi tiết mô phỏng" else "Vận đơn GHN cũ",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (order.status == OrderStatus.SHIPPING) {
                Spacer(Modifier.height(12.dp))
                Text(if (order.buyerReceivedAt != null) "Người mua đã xác nhận nhận hàng" else "Đang chờ người mua xác nhận nhận hàng",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFF757575))
                if (order.complaintOpen) Text("Đơn đang có khiếu nại • Xem chi tiết để theo dõi", color = Color(0xFF1B5E20))
                else if (order.sellerDeliveredAt != null) Text("Đã giao • Tự hoàn thành sau 48 giờ nếu người mua không phản hồi và không khiếu nại",
                    color = Color(0xFF1B5E20), style = MaterialTheme.typography.bodyMedium)
                else Button(onClick = { onUpdateStatus(OrderStatus.COMPLETED) }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))) {
                    Text("Xác nhận đã giao")
                }
            }

            if (order.status == OrderStatus.UNPAID) {
                Spacer(Modifier.height(12.dp))
                Text("Chờ người mua thanh toán. Đơn sẽ được xử lý sau khi thanh toán thành công.",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFF757575))
            }
            if ((order.ghnOrderCode == null && !order.ghnPendingCreation || order.ghnStatus == "cancel" || order.ghnStatus == "simulation" && order.deliveryMethod == "SELF") && order.status in listOf(OrderStatus.PENDING, OrderStatus.CONFIRMED)) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    if (order.status == OrderStatus.PENDING || order.status == OrderStatus.CONFIRMED) {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEEEEEE)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.cancel),
                                color = Color(0xFF212121),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val actionText = when (order.status) {
                        OrderStatus.PENDING -> stringResource(R.string.but_pending)
                        OrderStatus.CONFIRMED -> "Bắt đầu giao"
                        OrderStatus.SHIPPING -> "Xác nhận đã giao"
                        else -> ""
                    }
                    val nextStatus = when (order.status) {
                        OrderStatus.PENDING -> OrderStatus.CONFIRMED
                        OrderStatus.CONFIRMED -> OrderStatus.SHIPPING
                        OrderStatus.SHIPPING -> OrderStatus.COMPLETED
                        else -> order.status
                    }

                    if (order.status != OrderStatus.CONFIRMED || order.deliveryMethod == "SELF") Button(
                        onClick = { onUpdateStatus(nextStatus) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = actionText,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EndOfListIndicator(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.farm_svgrepo_com),
            contentDescription = null,
            tint = Color(0xFFBDBDBD),
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
            color = Color(0xFF9E9E9E)
        )
    }
}

@Preview(showBackground = true, locale = "vi", device = "spec:width=411dp,height=1000dp,dpi=420")
@Composable
fun SellerOrdersScreenPreview() {
    AgritechTheme {
        SellerOrdersContent(
            orders = listOf(
                SellerOrder(
                    orderId = "1",
                    orderCode = "#ORD-12345",
                    buyerName = "Trần Văn An",
                    buyerAvatar = "https://ui-avatars.com/api/?name=Tran+Van+An",
                    dateTime = "10:30, 24/05",
                    status = OrderStatus.PENDING,
                    items = listOf(
                        SellerOrderItem(
                            "i1",
                            "Cải thìa hữu cơ",
                            "2.0 kg x 35.000đ",
                            70000.0,
                            "https://images.unsplash.com/photo-1598170845058-32b9d6a5da37?q=80&w=200"
                        )
                    ),
                    totalAmount = 70000.0,
                    receiverName = "Nguyễn Thị Bình",
                    receiverPhone = "0900000000",
                    shippingAddress = "Số 12, Xã Hải Hưng, Tỉnh Ninh Bình"
                )
            ),
            onUpdateOrderStatus = { _, _ -> },
        )
    }
}

fun formatDateTime(dateTimeStr: String?): String {
    if (dateTimeStr.isNullOrBlank()) return ""
    return try {
        val cleanStr = dateTimeStr.replace(" T", "T").substringBefore(".")

        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())

        val formatter = SimpleDateFormat("HH:mm, dd/MM/yyyy", Locale.getDefault())

        val date = parser.parse(cleanStr)
        if (date != null) formatter.format(date) else dateTimeStr
    } catch (e: Exception) {
        dateTimeStr
    }
}
