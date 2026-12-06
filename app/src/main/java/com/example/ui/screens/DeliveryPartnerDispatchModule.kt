package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.ElectricMoped
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FleetProvider
import com.example.data.KitchenOrder
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.delivery.ActiveDispatchSimulation
import com.example.delivery.CourierPartner
import com.example.delivery.DeliveryPartnerDispatcher
import com.example.delivery.DispatchAssignmentEvent
import com.example.maps.OrderLiveTrackingMapCard
import com.google.android.gms.maps.model.LatLng
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.orderStatusColor
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

private enum class PendingStatusFilter(val label: String) {
    ALL("All Pending"),
    READY("Ready"),
    PREPARING("Preparing"),
    RECEIVED("Received")
}

@Composable
fun DeliveryPartnerDispatchModule(
    orders: List<KitchenOrder>,
    selectedFleetFilter: FleetProvider?,
    pinnedCourierId: String?,
    activeSimulations: Map<String, ActiveDispatchSimulation>,
    lastAssignment: DispatchAssignmentEvent?,
    weatherSurgeActive: Boolean,
    isBusy: Boolean,
    streamingOrderIds: Set<String> = emptySet(),
    onSelectFleetFilter: (FleetProvider?) -> Unit,
    onSelectPinnedCourier: (String?) -> Unit,
    onDispatchOrder: (KitchenOrder, CourierPartner?) -> Unit,
    onStepCourierLocation: ((KitchenOrder) -> Unit)? = null,
    onToggleLiveGpsStream: ((KitchenOrder) -> Unit)? = null,
    onPushDeviceGps: ((KitchenOrder, LatLng) -> Unit)? = null,
    onCompleteDelivery: (KitchenOrder) -> Unit,
    onCreatePendingOrder: () -> Unit,
    onDismissLastAssignment: () -> Unit
) {
    var statusFilter by remember { mutableStateOf(PendingStatusFilter.ALL) }

    val pendingOrders = remember(orders) {
        orders.filter {
            it.statusEnum in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY)
        }.sortedWith(
            compareByDescending<KitchenOrder> { it.statusEnum == OrderStatus.READY }
                .thenByDescending { it.priorityEnum == OrderPriority.RUSH }
                .thenByDescending { it.statusEnum == OrderStatus.PREPARING }
        )
    }

    val filteredPendingOrders = remember(pendingOrders, statusFilter) {
        when (statusFilter) {
            PendingStatusFilter.ALL -> pendingOrders
            PendingStatusFilter.READY -> pendingOrders.filter { it.statusEnum == OrderStatus.READY }
            PendingStatusFilter.PREPARING -> pendingOrders.filter { it.statusEnum == OrderStatus.PREPARING }
            PendingStatusFilter.RECEIVED -> pendingOrders.filter { it.statusEnum == OrderStatus.CONFIRMED }
        }
    }

    val dispatchedOrders = remember(orders) {
        orders.filter { it.statusEnum == OrderStatus.OUT_FOR_DELIVERY }
    }

    val activeRiderNames = remember(dispatchedOrders) {
        dispatchedOrders.mapNotNull { it.riderName.takeIf { name -> name.isNotBlank() } }.toSet()
    }

    val visibleCouriers = remember(selectedFleetFilter) {
        if (selectedFleetFilter == null) {
            DeliveryPartnerDispatcher.fleetRoster
        } else {
            DeliveryPartnerDispatcher.fleetRoster.filter { it.fleetProvider == selectedFleetFilter }
        }
    }

    val availableCourierCount = remember(visibleCouriers, activeRiderNames) {
        visibleCouriers.count { !DeliveryPartnerDispatcher.isCourierBusy(it, activeRiderNames) }
    }

    val pinnedCourier = remember(pinnedCourierId) {
        pinnedCourierId?.let { id -> DeliveryPartnerDispatcher.fleetRoster.firstOrNull { it.id == id } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("delivery_partner_dispatch_module"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Dispatch Interface Hero Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    EmberSaffron.copy(alpha = 0.14f),
                                    CobaltDispatch.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                text = "FIRESTORE LIVE DISPATCH ENGINE",
                                accent = HerbEmerald
                            )
                            Text(
                                text = "Delivery Partner Dispatch Hub",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dispatch pending orders, auto-assign nearby couriers, and sync live status to Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = EmberSaffron.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.LocalShipping,
                                    contentDescription = "Delivery Partner Dispatch Hub",
                                    tint = EmberSaffron,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DispatchStatTile(
                            label = "Pending",
                            value = "${pendingOrders.size}",
                            accent = EmberSaffron,
                            modifier = Modifier.weight(1f)
                        )
                        DispatchStatTile(
                            label = "Couriers Free",
                            value = "$availableCourierCount/${visibleCouriers.size}",
                            accent = HerbEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        DispatchStatTile(
                            label = "In Transit",
                            value = "${dispatchedOrders.size}",
                            accent = CobaltDispatch,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Live Courier Assignment Confirmation Banner
        item {
            AnimatedVisibility(
                visible = lastAssignment != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                lastAssignment?.let { event ->
                    CourierAssignedConfirmationCard(
                        event = event,
                        onDismiss = onDismissLastAssignment
                    )
                }
            }
        }

        // 3. Connected Delivery Partner Network & Live Courier Roster
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Delivery Partner Fleet (${visibleCouriers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (pinnedCourier != null) {
                                "Pinned Courier: ${pinnedCourier.name} (tap card to switch to Auto-Match)"
                            } else {
                                "Smart Auto-Match active • Tap any partner to pin for next dispatch"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFleetFilter == null,
                            onClick = { onSelectFleetFilter(null) },
                            label = { Text("All Partners") },
                            modifier = Modifier.testTag("dispatch_fleet_all")
                        )
                    }
                    items(FleetProvider.entries) { provider ->
                        FilterChip(
                            selected = selectedFleetFilter == provider,
                            onClick = { onSelectFleetFilter(provider) },
                            label = { Text(provider.shortLabel) },
                            modifier = Modifier.testTag("dispatch_fleet_${provider.name.lowercase()}")
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleCouriers, key = { it.id }) { courier ->
                        val isOnTrip = DeliveryPartnerDispatcher.isCourierBusy(courier, activeRiderNames)
                        val isPinned = pinnedCourierId == courier.id
                        CourierRosterCard(
                            courier = courier,
                            isOnTrip = isOnTrip,
                            isPinned = isPinned,
                            onClick = {
                                onSelectPinnedCourier(if (isPinned) null else courier.id)
                            }
                        )
                    }
                }
            }
        }

        // 4. Pending Orders Queue Header & Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pending Orders to Dispatch (${pendingOrders.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onCreatePendingOrder,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("dispatch_create_sample_order_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Order", style = MaterialTheme.typography.labelMedium)
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PendingStatusFilter.entries) { filter ->
                        val count = when (filter) {
                            PendingStatusFilter.ALL -> pendingOrders.size
                            PendingStatusFilter.READY -> pendingOrders.count { it.statusEnum == OrderStatus.READY }
                            PendingStatusFilter.PREPARING -> pendingOrders.count { it.statusEnum == OrderStatus.PREPARING }
                            PendingStatusFilter.RECEIVED -> pendingOrders.count { it.statusEnum == OrderStatus.CONFIRMED }
                        }
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { statusFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier.testTag("dispatch_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredPendingOrders.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Filled.DeliveryDining,
                    title = if (pendingOrders.isEmpty()) "All Orders Dispatched!" else "No ${statusFilter.label} Orders",
                    subtitle = if (pendingOrders.isEmpty()) {
                        "There are no pending orders awaiting courier dispatch right now. Create a live pending order to test Firestore dispatch & courier assignment."
                    } else {
                        "Switch to 'All Pending' or create a new order to dispatch a delivery partner."
                    },
                    primaryActionLabel = "Create Sample Pending Order",
                    onPrimaryAction = onCreatePendingOrder
                )
            }
        } else {
            items(filteredPendingOrders, key = { it.id }) { order ->
                PendingOrderDispatchCard(
                    order = order,
                    simulation = activeSimulations[order.id],
                    pinnedCourier = pinnedCourier,
                    weatherSurgeActive = weatherSurgeActive,
                    onDispatch = { onDispatchOrder(order, pinnedCourier) }
                )
            }
        }

        // 5. Dispatched / Out for Delivery Orders (showing persisted Firestore courier assignment)
        if (dispatchedOrders.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Dispatched & In Transit (${dispatchedOrders.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            items(dispatchedOrders, key = { "dispatched_${it.id}" }) { order ->
                DispatchedOrderSummaryCard(
                    order = order,
                    isStreamingGps = streamingOrderIds.contains(order.id),
                    onStepCourierLocation = onStepCourierLocation?.let { cb -> { cb(order) } },
                    onToggleLiveGpsStream = onToggleLiveGpsStream?.let { cb -> { cb(order) } },
                    onPushDeviceGps = onPushDeviceGps?.let { cb -> { loc -> cb(order, loc) } },
                    onMarkDelivered = { onCompleteDelivery(order) }
                )
            }
        }
    }
}

@Composable
private fun DispatchStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun CourierAssignedConfirmationCard(
    event: DispatchAssignmentEvent,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("courier_assigned_confirmation_card"),
        shape = MaterialTheme.shapes.medium,
        color = HerbEmerald.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, HerbEmerald.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Courier assigned",
                        tint = HerbEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Courier Assigned • ${event.orderNumber}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HerbEmerald
                        )
                        Text(
                            text = "Firestore synced to OUT FOR DELIVERY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_assignment_banner")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss dispatch confirmation")
                }
            }

            HorizontalDivider(color = HerbEmerald.copy(alpha = 0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${event.courier.name} (${event.courier.fleetProvider.shortLabel})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${event.courier.vehicleLabel} • ${event.courier.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "ETA ${event.estimatedDeliveryMinutes}m",
                    accent = CobaltDispatch
                )
            }
        }
    }
}

@Composable
private fun CourierRosterCard(
    courier: CourierPartner,
    isOnTrip: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        isPinned -> EmberSaffron
        isOnTrip -> CobaltDispatch.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier
            .width(214.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("courier_card_${courier.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isPinned) EmberSaffron.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isPinned) 1.5.dp else 1.dp, borderColor)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isOnTrip) CobaltDispatch else HerbEmerald)
                    )
                    Text(
                        text = if (isOnTrip) "ON TRIP" else "AVAILABLE",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isOnTrip) CobaltDispatch else HerbEmerald
                    )
                }
                if (isPinned) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned courier",
                            tint = EmberSaffron,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "PINNED",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmberSaffron,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = BrassAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = String.format("%.1f", courier.rating),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = courier.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.ElectricMoped,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = courier.vehicleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = courier.fleetProvider.shortLabel, accent = CobaltDispatch)
                Text(
                    text = "${String.format("%.1f", courier.distanceKm)} km • ${courier.etaPickupMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PendingOrderDispatchCard(
    order: KitchenOrder,
    simulation: ActiveDispatchSimulation?,
    pinnedCourier: CourierPartner?,
    weatherSurgeActive: Boolean,
    onDispatch: () -> Unit
) {
    val statusColor = orderStatusColor(order.statusEnum)
    val effectiveSurge = if (order.weatherBonusCents > 0L) {
        order.weatherBonusCents
    } else if (weatherSurgeActive) {
        2500L
    } else {
        0L
    }
    val totalRiderPay = order.riderPayoutCents + effectiveSurge + order.riderTipCents

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_order_card_${order.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (order.statusEnum == OrderStatus.READY || simulation != null) 1.5.dp else 1.dp,
            color = when {
                simulation != null -> CobaltDispatch
                order.statusEnum == OrderStatus.READY -> HerbEmerald.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Status + Order Number + Price Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = order.statusEnum.label.uppercase(), accent = statusColor)
                    if (order.priorityEnum == OrderPriority.RUSH) {
                        StatusPill(text = "RUSH", accent = ChiliCrimson)
                    }
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = formatCurrency(order.totalCents),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Kitchen & Items Summary
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Pickup: ${order.kitchenName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${order.itemCount} item(s) • ${order.itemsSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Drop-off Location & Rider Pay Breakdown
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = EmberSaffron,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = buildString {
                        append("Drop: ${order.customerName} — ${order.deliveryAddress}")
                        if (order.landmark.isNotBlank()) append(" (${order.landmark})")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = HerbEmerald.copy(alpha = 0.10f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Partner Payout: ${formatCurrency(totalRiderPay)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = HerbEmerald
                    )
                    Text(
                        text = "${String.format("%.1f", order.riderDistanceKm)} km • OTP ${order.deliveryOtp}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Courier Assignment Simulation Progress OR Primary 'Dispatch' Button
            if (simulation != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = CobaltDispatch.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CobaltDispatch
                            )
                            Text(
                                text = simulation.stepLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = CobaltDispatch
                            )
                        }
                        LinearProgressIndicator(
                            progress = { simulation.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CobaltDispatch,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        simulation.matchedCourier?.let { courier ->
                            Text(
                                text = "Assigned: ${courier.name} • ${courier.vehicleLabel} (${courier.fleetProvider.shortLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = onDispatch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dispatch_order_${order.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (pinnedCourier != null) {
                            "Dispatch • Assign ${pinnedCourier.name}"
                        } else {
                            "Dispatch"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DispatchedOrderSummaryCard(
    order: KitchenOrder,
    isStreamingGps: Boolean,
    onStepCourierLocation: (() -> Unit)?,
    onToggleLiveGpsStream: (() -> Unit)?,
    onPushDeviceGps: ((LatLng) -> Unit)?,
    onMarkDelivered: () -> Unit
) {
    var showMap by remember(order.id) { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dispatched_order_card_${order.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = "OUT FOR DELIVERY", accent = CobaltDispatch)
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPill(text = order.fleetProviderEnum.shortLabel, accent = HerbEmerald)
            }

            Text(
                text = "${order.kitchenName} → ${order.customerName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            // Persisted Courier Assignment Details
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CobaltDispatch.copy(alpha = 0.08f)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ElectricMoped,
                            contentDescription = null,
                            tint = CobaltDispatch,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Courier: ${order.riderName.ifBlank { "Assigned Partner" }}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (order.courierVehicle.isNotBlank()) {
                        Text(
                            text = order.courierVehicle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (order.courierPhone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Phone,
                                    contentDescription = null,
                                    tint = HerbEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = order.courierPhone,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = BrassAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${String.format("%.1f", order.riderDistanceKm)} km • OTP ${order.deliveryOtp}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showMap) {
                OrderLiveTrackingMapCard(
                    order = order,
                    isStreamingGps = isStreamingGps,
                    onStepCourierLocation = onStepCourierLocation,
                    onToggleLiveStream = onToggleLiveGpsStream,
                    onPushDeviceGps = onPushDeviceGps,
                    mapHeight = 195.dp,
                    showRiderGpsControls = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showMap = !showMap },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dispatch_toggle_map_${order.id}")
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showMap) "Hide Map" else "Live Map", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onMarkDelivered,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dispatch_mark_delivered_${order.id}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delivered", maxLines = 1)
                }
            }
        }
    }
}
