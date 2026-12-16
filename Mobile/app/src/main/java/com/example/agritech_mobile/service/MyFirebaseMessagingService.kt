package com.example.agritech_mobile.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.agritech_mobile.MainActivity
import com.example.agritech_mobile.R
import com.example.agritech_mobile.data.local.TokenManager
import com.example.agritech_mobile.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MyFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var notificationRepository: com.example.agritech_mobile.data.repository.NotificationRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "Nhận được token mới: $token")
        serviceScope.launch {
            authRepository.registerFcmToken(token)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        if (tokenManager.getAccessToken().isNullOrBlank()) {
            return
        }

        val recipientId = remoteMessage.data["recipientId"]
            ?: return

        val currentUserId =
            FirebaseAuth.getInstance().currentUser?.uid
                ?: return

        if (recipientId != currentUserId) {
            return
        }

        val type = remoteMessage.data["type"]

        if (type == "ORDER_STATUS" || type == "REPORT_STATUS" || type == "BARGAIN") {
            serviceScope.launch {
                try { notificationRepository.refreshUnreadCount() }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { }
            }
            val title = remoteMessage.data["title"]
                ?: "Cập nhật đơn hàng"

            val body = remoteMessage.data["body"]
                ?: "Trạng thái đơn hàng của bạn đã có thay đổi."

            val status = remoteMessage.data["status"]
                ?: "PENDING"

            val orderId = remoteMessage.data["orderId"]
                ?.toLongOrNull()
                ?: System.currentTimeMillis()

            showInboxNotification(
                title = title,
                message = body,
                status = status,
                orderId = orderId,
                notificationId = remoteMessage.data["notificationId"]?.toLongOrNull(),
                reportId = if (type == "REPORT_STATUS") remoteMessage.data["reportId"]?.toLongOrNull() ?: return else null,
                isBargain = type == "BARGAIN"
            )
        } else {
            val title = remoteMessage.data["title"]
                ?: remoteMessage.data["senderName"]
                ?: "Tin nhắn mới"

            val body = remoteMessage.data["body"]
                ?: "Bạn có tin nhắn mới"

            val roomId = remoteMessage.data["roomId"]

            showNotification(title, body, roomId)
        }
    }

    private fun showInboxNotification(
        title: String,
        message: String,
        status: String,
        orderId: Long,
        notificationId: Long?,
        reportId: Long? = null,
        isBargain: Boolean = false
    ) {
        val isReport = reportId != null
        val channelId = if (isReport) "report_notifications" else "order_notifications"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                if (isReport) "Thông báo báo cáo" else "Thông báo đơn hàng",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (isReport) "Cập nhật trạng thái và phản hồi báo cáo của bạn"
                    else "Cập nhật tiến trình mua hàng và vận chuyển sản phẩm"
                enableLights(true)
                lightColor = Color.GREEN
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val targetScreen = if (isBargain) "bargains" else if (isReport) "my_reports" else if (status in setOf("NEW_ORDER_SELLER", "RECEIVED_BY_BUYER")) "seller_orders" else "buyer_orders"

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("targetScreen", targetScreen)
            putExtra("orderStatus", status)
            if (isReport) putExtra("reportId", reportId) else putExtra("orderId", orderId)
            notificationId?.let { putExtra("notificationId", it) }
        }

        val notificationKey = if (isReport) "report:$reportId" else "order:$orderId"
        intent.data = android.net.Uri.parse("agritech://notification/$notificationKey")
        val pendingIntent = PendingIntent.getActivity(
            this,
            (reportId ?: orderId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notifications_black_24dp)
            .setContentTitle(title)
            .setContentText(message)
            .setColor(0xFF1B5E20.toInt())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))

        when (status) {
            "NEW_ORDER_SELLER" -> {
                builder.setSubText("Đơn hàng mới cần duyệt")
            }
            "PENDING" -> {
                builder.setSubText("Chờ xác nhận")
            }
            "CONFIRMED" -> {
                builder.setSubText("Đã xác nhận")
            }
            "SHIPPING" -> {
                builder.setSubText("Đang giao hàng")
                builder.setProgress(0, 0, true)
            }
            "COMPLETED" -> {
                builder.setSubText("Giao thành công")
            }
            "CANCELLED" -> {
                builder.setSubText("Đã hủy")
            }
        }

        notificationManager.notify(notificationKey, (reportId ?: orderId).toInt(), builder.build())
    }

    private fun showNotification(title: String, message: String, roomId: String?) {
        val channelId = "chat_notifications"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Thông báo tin nhắn",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notifId = roomId?.hashCode() ?: System.currentTimeMillis().toInt()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("chatRoomId", roomId)
            data = android.net.Uri.parse("agritech://chat/${roomId ?: notifId}")
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notifications_black_24dp)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify("chat:${roomId ?: notifId}", notifId, notification)
    }
}
