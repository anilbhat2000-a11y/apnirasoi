package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DailyMenuItem
import com.example.data.InventoryItem
import com.example.notifications.AlertActivityEntry
import com.example.notifications.LowStockIngredientAlert
import com.example.notifications.StockAlertSeverity
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun LowStockAlertStripBanner(
    alerts: List<LowStockIngredientAlert>,
    autoAlertsEnabled: Boolean,
    onOpenAlertCenter: () -> Unit,
    onQuickRestockTop: (InventoryItem) -> Unit
) {
    if (alerts.isEmpty()) return
    val topAlert = alerts.first()
    val criticalCount = alerts.count { it.severity == StockAlertSeverity.CRITICAL_OUT }
    val accent = if (criticalCount > 0) ChiliCrimson else BrassAmber

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chef_low_stock_alert_strip"),
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = "Automated low-stock alert",
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "${alerts.size} Dish Ingredient Alert${if (alerts.size > 1) "s" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = if (autoAlertsEnabled) "Auto-monitoring active" else "Auto-alerts paused",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = if (criticalCount > 0) "$criticalCount OUT" else "LOW STOCK",
                    accent = accent
                )
            }

            Text(
                text = "${topAlert.inventoryItem.name}: ${String.format(Locale.US, "%.1f", topAlert.inventoryItem.quantity)} ${topAlert.inventoryItem.unit} left (alert <= ${String.format(Locale.US, "%.1f", topAlert.inventoryItem.reorderThreshold)})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (topAlert.affectedDishNames.isNotEmpty()) {
                Text(
                    text = "Impacted dishes: ${topAlert.affectedDishNames.take(3).joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenAlertCenter,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("strip_open_alert_center_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Alert Center (${alerts.size})")
                }
                OutlinedButton(
                    onClick = { onQuickRestockTop(topAlert.inventoryItem) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("strip_quick_restock_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restock")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LowStockAlertCenterDialog(
    alerts: List<LowStockIngredientAlert>,
    activityLog: List<AlertActivityEntry>,
    autoAlertsEnabled: Boolean,
    hasOsNotificationPermission: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onToggleAutoAlerts: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestAlert: () -> Unit,
    onRestockToPar: (InventoryItem) -> Unit,
    onPauseAffectedDishes: (LowStockIngredientAlert) -> Unit,
    onAcknowledgeAlert: (LowStockIngredientAlert) -> Unit,
    onAcknowledgeAll: () -> Unit,
    onOpenInventoryTab: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (autoAlertsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (alerts.isNotEmpty()) ChiliCrimson else HerbEmerald
                    )
                    Column {
                        Text("Ingredient Alert Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "AUTOMATED LOW-STOCK MONITOR",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = if (alerts.isEmpty()) "ALL OK" else "${alerts.size} ACTIVE",
                    accent = if (alerts.isEmpty()) HerbEmerald else ChiliCrimson
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Automated Notification Engine Control Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Automated Ingredient Alerts",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Auto-notifies whenever dish ingredients hit or cross threshold",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoAlertsEnabled,
                                onCheckedChange = onToggleAutoAlerts,
                                modifier = Modifier.testTag("toggle_auto_stock_alerts_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!hasOsNotificationPermission) {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("enable_push_alerts_button")
                                ) {
                                    Text("Enable Android Push", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                StatusPill(text = "ANDROID PUSH ON", accent = HerbEmerald)
                                Spacer(Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = onSendTestAlert,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("send_test_low_stock_alert_button")
                            ) {
                                Text("Test Alert", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Active Low-Stock Dish Ingredient Alerts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Dish Ingredient Alerts (${alerts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (alerts.any { !it.acknowledged }) {
                        TextButton(
                            onClick = onAcknowledgeAll,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("acknowledge_all_alerts_button")
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ack All", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (alerts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HerbEmerald.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HerbEmerald)
                            Column {
                                Text(
                                    text = "All Dish Ingredients Healthy",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HerbEmerald
                                )
                                Text(
                                    text = "Every monitored ingredient is safely above its reorder threshold.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    alerts.forEach { alert ->
                        val accent = if (alert.severity == StockAlertSeverity.CRITICAL_OUT) ChiliCrimson else BrassAmber
                        val item = alert.inventoryItem
                        val liveLinkedDishes = alert.affectedMenuItems.filter { it.inStock }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("low_stock_alert_card_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${item.sku} • Supplier: ${item.supplierName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = MonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(text = alert.severity.label, accent = accent)
                                }

                                LinearProgressIndicator(
                                    progress = { item.stockRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = accent,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "On hand: ${String.format(Locale.US, "%.1f", item.quantity)} ${item.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = "Alert <= ${String.format(Locale.US, "%.1f", item.reorderThreshold)} ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (alert.affectedDishNames.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.RestaurantMenu,
                                            contentDescription = null,
                                            tint = EmberSaffron,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Affected Dishes:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmberSaffron
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        alert.affectedDishNames.forEach { dishName ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = dishName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onRestockToPar(item) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("alert_restock_par_${item.id}")
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restock Par", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (liveLinkedDishes.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = { onPauseAffectedDishes(alert) },
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("alert_pause_dishes_${item.id}")
                                        ) {
                                            Icon(Icons.Filled.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Pause (${liveLinkedDishes.size})", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (!alert.acknowledged) {
                                        TextButton(
                                            onClick = { onAcknowledgeAlert(alert) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Text("Ack", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Automated Alert Activity Log
                if (activityLog.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Recent Automated Notifications (${activityLog.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    activityLog.take(6).forEach { entry ->
                        val logAccent = if (entry.severity == StockAlertSeverity.CRITICAL_OUT) ChiliCrimson else BrassAmber
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = logAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${entry.timestampLabel}${if (entry.systemNotificationSent) " • PUSH" else " • IN-APP"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = CobaltDispatch
                                    )
                                }
                                Text(
                                    text = entry.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onOpenInventoryTab != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenInventoryTab()
                        }
                    ) {
                        Text("Manage Stock")
                    }
                }
                Button(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditIngredientAlertConfigDialog(
    item: InventoryItem,
    menuItems: List<DailyMenuItem>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (reorderThreshold: Double, linkedDishNames: String, alertsEnabled: Boolean) -> Unit
) {
    var thresholdText by remember(item.id) { mutableStateOf(String.format(Locale.US, "%.1f", item.reorderThreshold)) }
    var alertsEnabled by remember(item.id) { mutableStateOf(item.alertsEnabled) }
    var selectedDishNames by remember(item.id) { mutableStateOf(item.linkedDishList.toSet()) }
    var customDishText by remember(item.id) {
        val knownNames = menuItems.map { it.name }.toSet()
        val extra = item.linkedDishList.filter { it !in knownNames }.joinToString(", ")
        mutableStateOf(extra)
    }

    val parsedThreshold = thresholdText.toDoubleOrNull()
    val willTriggerNow = alertsEnabled && parsedThreshold != null && item.quantity <= parsedThreshold

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = EmberSaffron)
                Column {
                    Text("Ingredient Alert Rule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${item.name} (${item.sku})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Automated Alert", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Current stock: ${String.format(Locale.US, "%.1f", item.quantity)} / ${String.format(Locale.US, "%.1f", item.parLevel)} ${item.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = alertsEnabled,
                        onCheckedChange = { alertsEnabled = it },
                        modifier = Modifier.testTag("edit_rule_alerts_switch")
                    )
                }

                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it },
                    label = { Text("Low-Stock Alert Threshold (${item.unit})") },
                    supportingText = {
                        Text("Alert triggers automatically when stock drops to or below this amount (max par: ${String.format(Locale.US, "%.1f", item.parLevel)} ${item.unit}).")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_rule_threshold_input")
                )

                if (willTriggerNow) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ChiliCrimson.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = ChiliCrimson, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Current stock (${String.format(Locale.US, "%.1f", item.quantity)} ${item.unit}) is already at or below this threshold — alert will trigger immediately.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChiliCrimson
                            )
                        }
                    }
                }

                Text(
                    text = "Link Specific Dishes Using This Ingredient",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                if (menuItems.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        menuItems.forEach { dish ->
                            val selected = dish.name in selectedDishNames
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedDishNames = if (selected) {
                                        selectedDishNames - dish.name
                                    } else {
                                        selectedDishNames + dish.name
                                    }
                                },
                                label = { Text(dish.name, maxLines = 1) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customDishText,
                    onValueChange = { customDishText = it },
                    label = { Text("Additional Dish Names (Comma-separated)") },
                    placeholder = { Text("e.g., Paneer Tikka Masala, Dal Makhani") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && parsedThreshold != null && parsedThreshold >= 0.0,
                onClick = {
                    val combined = (selectedDishNames + customDishText.split(",").map { it.trim() })
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .joinToString(", ")
                    onSave(parsedThreshold ?: item.reorderThreshold, combined, alertsEnabled)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier.testTag("save_ingredient_alert_rule_button")
            ) {
                Text("Save Alert Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
