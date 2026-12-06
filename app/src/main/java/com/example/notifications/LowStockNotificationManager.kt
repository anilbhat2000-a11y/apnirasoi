package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Locale

/**
 * Posts high-priority local Android notifications to kitchen owners when dish ingredients
 * reach or fall below their configured low-stock threshold.
 */
object LowStockNotificationManager {

    const val CHANNEL_ID = "kitchen_low_stock_alerts"
    const val CHANNEL_NAME = "Kitchen Ingredient Low-Stock Alerts"
    const val CHANNEL_DESC = "Automated alerts when dish ingredients hit low-stock or out-of-stock thresholds."
    const val EXTRA_OPEN_STOCK_ALERTS = "open_low_stock_alerts"
    private const val SUMMARY_NOTIFICATION_ID = 9000
    private const val GROUP_KEY = "com.aistudio.kitchenos.LOW_STOCK_ALERTS"

    fun ensureChannelCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun postLowStockAlert(context: Context, alert: LowStockIngredientAlert): Boolean {
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_STOCK_ALERTS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val item = alert.inventoryItem
        val qtyFormatted = String.format(Locale.US, "%.1f", item.quantity)
        val thresholdFormatted = String.format(Locale.US, "%.1f", item.reorderThreshold)
        val dishesLine = if (alert.affectedDishNames.isNotEmpty()) {
            "Affected dishes: ${alert.affectedDishNames.joinToString(", ")}"
        } else {
            "SKU ${item.sku} • ${item.categoryEnum.label}"
        }
        val expandedText = buildString {
            append("${item.name} is at $qtyFormatted ${item.unit} (threshold: $thresholdFormatted ${item.unit}).\n")
            append("$dishesLine\n")
            if (item.supplierName.isNotBlank()) {
                append("Supplier: ${item.supplierName} • Tap to restock to par (${String.format(Locale.US, "%.0f", item.parLevel)} ${item.unit}).")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(alert.headline)
            .setContentText(alert.summaryBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setGroup(GROUP_KEY)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            val notificationId = 9100 + (alert.id.hashCode() and 0x0FFF)
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun postBatchSummary(context: Context, alerts: List<LowStockIngredientAlert>): Boolean {
        if (alerts.size < 2) return false
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_STOCK_ALERTS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SUMMARY_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("${alerts.size} Kitchen Ingredients Below Threshold")
        alerts.take(5).forEach { alert ->
            inboxStyle.addLine("${alert.inventoryItem.name}: ${String.format(Locale.US, "%.1f", alert.inventoryItem.quantity)} ${alert.inventoryItem.unit}")
        }

        val summary = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${alerts.size} Dish Ingredients Running Low")
            .setContentText("Tap to review impacted dishes and restock kitchen pantry.")
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, summary)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelAlertForItem(context: Context, itemId: String) {
        val notificationId = 9100 + (itemId.hashCode() and 0x0FFF)
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
