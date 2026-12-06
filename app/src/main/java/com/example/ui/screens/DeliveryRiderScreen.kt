package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryPartnerApplication
import com.example.data.FleetProvider
import com.example.data.KitchenOrder
import com.example.data.OrderStatus
import com.example.data.PackagingType
import com.example.data.RiderBgvStatus
import com.example.delivery.ActiveDispatchSimulation
import com.example.delivery.CourierPartner
import com.example.delivery.DispatchAssignmentEvent
import com.example.delivery.HyperlocalMarketplaceEngine
import com.example.delivery.KptAndJitPlan
import com.example.delivery.PuneHyperlocalZone
import com.example.delivery.PuneZoneHeatmapMetric
import com.example.maps.OrderGeoTracker
import com.example.maps.OrderLiveTrackingMapCard
import com.google.android.gms.maps.model.LatLng
import java.util.Locale
import com.example.R
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PortalVisualHeaderBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun DeliveryRiderScreen(
    orders: List<KitchenOrder>,
    riderOnline: Boolean,
    riderName: String,
    weatherSurgeActive: Boolean,
    riderRestBreak: Boolean,
    selectedFleetProvider: FleetProvider,
    withdrawnRiderCents: Long,
    dispatchFleetFilter: FleetProvider?,
    pinnedCourierId: String?,
    activeDispatchSimulations: Map<String, ActiveDispatchSimulation>,
    lastDispatchAssignment: DispatchAssignmentEvent?,
    isBusy: Boolean,
    streamingOrderIds: Set<String> = emptySet(),
    onToggleOnline: (Boolean) -> Unit,
    onToggleWeatherSurge: (Boolean) -> Unit,
    onToggleRestBreak: () -> Unit,
    onSelectFleetProvider: (FleetProvider) -> Unit,
    onSelectDispatchFleetFilter: (FleetProvider?) -> Unit,
    onSelectPinnedCourier: (String?) -> Unit,
    onDispatchOrder: (KitchenOrder, CourierPartner?) -> Unit,
    onStepCourierLocation: ((KitchenOrder) -> Unit)? = null,
    onToggleLiveGpsStream: ((KitchenOrder) -> Unit)? = null,
    onPushDeviceGps: ((KitchenOrder, LatLng) -> Unit)? = null,
    onCreatePendingOrder: () -> Unit,
    onDismissLastAssignment: () -> Unit,
    onAcceptDispatch: (KitchenOrder) -> Unit,
    onAcceptPooledBatch: (List<KitchenOrder>) -> Unit,
    onInstantWithdraw: (Long) -> Unit,
    onCompleteDelivery: (KitchenOrder) -> Unit,
    onSwitchToChef: () -> Unit,
    selectedZone: PuneHyperlocalZone = PuneHyperlocalZone.BANER_BALEWADI,
    onSelectZone: (PuneHyperlocalZone) -> Unit = {},
    zoneMetrics: List<PuneZoneHeatmapMetric> = emptyList(),
    deliveryPartnerApplication: DeliveryPartnerApplication? = null,
    isAdmin: Boolean = false,
    onSaveDeliveryPartnerApplication: (DeliveryPartnerApplication, String) -> Unit = { _, _ -> },
    onAdminApproveRiderBgv: (DeliveryPartnerApplication) -> Unit = {}
) {
    // 0 = Partner Dispatch Hub, 1 = Rider Mode, 2 = 6-Step Onboarding
    var selectedModeTab by remember { mutableIntStateOf(0) }
    val pendingDispatchCount = remember(orders) {
        orders.count { it.statusEnum in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY) }
    }
    val activeTrips = remember(orders) { orders.filter { it.statusEnum == OrderStatus.OUT_FOR_DELIVERY } }
    val dispatchQueue = remember(orders) { orders.filter { it.statusEnum == OrderStatus.READY } }
    val completedTrips = remember(orders) { orders.filter { it.statusEnum == OrderStatus.DELIVERED } }

    val totalWalletCents = remember(completedTrips) { completedTrips.sumOf { it.totalRiderEarningsCents } }
    val availableWithdrawCents = (totalWalletCents - withdrawnRiderCents).coerceAtLeast(0L)
    val totalTipsCents = remember(completedTrips) { completedTrips.sumOf { it.riderTipCents } }
    val avgRiderRating = remember(completedTrips) {
        val rated = completedTrips.filter { it.riderRating > 0 }
        if (rated.isEmpty()) 4.9 else rated.map { it.riderRating }.average()
    }

    var countdownSec by remember { mutableIntStateOf(30) }
    LaunchedEffect(dispatchQueue.size, riderOnline, riderRestBreak) {
        countdownSec = 30
        while (riderOnline && !riderRestBreak && dispatchQueue.isNotEmpty()) {
            delay(1000L)
            countdownSec = if (countdownSec > 1) countdownSec - 1 else 30
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PortalVisualHeaderBanner(
            imageRes = R.drawable.img_pune_rider_dispatch_1796566393202,
            badge = "PUNE FLEET • ${selectedZone.shortLabel.uppercase()}",
            title = "Delivery Partner Hub",
            subtitle = "${activeTrips.size} active trips • ${dispatchQueue.size} ready pings • Free ₹5L Insurance",
            accent = BrassAmber,
            contentDescription = "Pune hyperlocal electric scooter delivery partner banner",
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                .testTag("rider_portal_hero_banner")
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedModeTab == 0,
                onClick = { selectedModeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("delivery_tab_dispatch_hub")
            ) {
                Text("Dispatch ($pendingDispatchCount)", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedModeTab == 1,
                onClick = { selectedModeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("delivery_tab_rider_mode")
            ) {
                Text("Rider (${activeTrips.size + dispatchQueue.size})", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedModeTab == 2,
                onClick = { selectedModeTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("delivery_tab_onboarding")
            ) {
                val label = when (deliveryPartnerApplication?.bgvEnum) {
                    RiderBgvStatus.APPROVED -> "Verified ID"
                    RiderBgvStatus.BGV_IN_PROGRESS -> "BGV Live"
                    else -> "Register"
                }
                Text(label, maxLines = 1)
            }
        }

        if (selectedModeTab == 0) {
            DeliveryPartnerDispatchModule(
                orders = orders,
                selectedFleetFilter = dispatchFleetFilter,
                pinnedCourierId = pinnedCourierId,
                activeSimulations = activeDispatchSimulations,
                lastAssignment = lastDispatchAssignment,
                weatherSurgeActive = weatherSurgeActive,
                isBusy = isBusy,
                streamingOrderIds = streamingOrderIds,
                onSelectFleetFilter = onSelectDispatchFleetFilter,
                onSelectPinnedCourier = onSelectPinnedCourier,
                onDispatchOrder = onDispatchOrder,
                onStepCourierLocation = onStepCourierLocation,
                onToggleLiveGpsStream = onToggleLiveGpsStream,
                onPushDeviceGps = onPushDeviceGps,
                onCompleteDelivery = onCompleteDelivery,
                onCreatePendingOrder = onCreatePendingOrder,
                onDismissLastAssignment = onDismissLastAssignment
            )
            return@Column
        }

        if (selectedModeTab == 2) {
            DeliveryPartnerOnboardingScreen(
                existingApplication = deliveryPartnerApplication,
                defaultRiderName = riderName,
                isAdmin = isAdmin,
                isBusy = isBusy,
                onSaveApplication = onSaveDeliveryPartnerApplication,
                onAdminApproveBgv = onAdminApproveRiderBgv,
                onGoLiveRiderMode = {
                    onToggleOnline(true)
                    selectedModeTab = 1
                },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Rider Online / Availability Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    when {
                        riderRestBreak -> BrassAmber.copy(alpha = 0.65f)
                        riderOnline -> HerbEmerald.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = when {
                                riderRestBreak -> "ON PAID REST BREAK • ZERO PENALTY"
                                riderOnline -> "ONLINE • FAIR DISPATCH ACTIVE"
                                else -> "OFFLINE • PAUSED"
                            },
                            accent = when {
                                riderRestBreak -> BrassAmber
                                riderOnline -> HerbEmerald
                                else -> ChiliCrimson
                            }
                        )
                        Text(riderName, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(14.dp), tint = CobaltDispatch)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "GPS Radius: 4.0 km • Zero Rating Pressure Shield",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = riderOnline,
                        onCheckedChange = onToggleOnline,
                        modifier = Modifier.testTag("rider_online_switch")
                    )
                }
            }
        }

        // Onboarding Status + Free Active-Shift Insurance Strip
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = if (riderOnline) "Accidental & Medical Insurance ACTIVE (₹0 Cost)" else "Go Online to Activate Free Shift Insurance",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (riderOnline) HerbEmerald else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Flexible shifts (lunch/dinner/weekend) • Base ₹35 + ₹8/km + surge + 100% tips",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (deliveryPartnerApplication?.bgvEnum != RiderBgvStatus.APPROVED) {
                        OutlinedButton(
                            onClick = { selectedModeTab = 2 },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("rider_open_onboarding_cta")
                        ) {
                            Text("KYC / BGV", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Geofenced Pune Micro-Zone Selector with Live Demand & Surge Multiplier
        item {
            val activeZoneMetric = zoneMetrics.firstOrNull { it.zone == selectedZone }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_pune_zone_selector"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Geofenced Pune Zone • ${selectedZone.shortLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeZoneMetric?.let {
                                    "PIN ${selectedZone.pincodePrefix} • ${it.activeOrders} live orders • ${it.availableRiders} riders"
                                } ?: "PIN ${selectedZone.pincodePrefix} • Hyperlocal geofence locked",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = "${String.format(Locale.US, "%.1fx", activeZoneMetric?.recommendedSurgeMultiplier ?: 1.0)} PAY",
                            accent = if ((activeZoneMetric?.recommendedSurgeMultiplier ?: 1.0) > 1.0) EmberSaffron else HerbEmerald
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PuneHyperlocalZone.entries) { zone ->
                            val zMetric = zoneMetrics.firstOrNull { it.zone == zone }
                            val suffix = if (zMetric != null && zMetric.activeOrders > 0) " (${zMetric.activeOrders})" else ""
                            FilterChip(
                                selected = selectedZone == zone,
                                onClick = { onSelectZone(zone) },
                                label = { Text("${zone.shortLabel}$suffix") },
                                modifier = Modifier.testTag("rider_zone_${zone.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // USP #10: ApniRasoi Delivery Partner Welfare Charter Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = HerbEmerald.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ApniRasoi Rider Welfare Charter",
                                style = MaterialTheme.typography.titleSmall,
                                color = HerbEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹55 Guaranteed Base • 100% Customer Tips • Free Accident & Health Cover",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = HerbEmerald.copy(alpha = 0.25f))

                    // Weather / Traffic Surge Protection Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Rain / Heatwave Surge Shield (+₹25/trip)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Traffic & weather delays never cut ratings or payouts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = weatherSurgeActive,
                            onCheckedChange = onToggleWeatherSurge,
                            modifier = Modifier.testTag("rider_weather_surge_switch")
                        )
                    }

                    // Guilt-Free Paid Rest & Hydration Break Button
                    OutlinedButton(
                        onClick = onToggleRestBreak,
                        enabled = riderOnline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rider_rest_break_button")
                    ) {
                        Icon(Icons.Filled.LocalCafe, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (riderRestBreak) "Resume Dispatch from Rest Break"
                            else "Take 15-Min Paid Hydration Break (No Rating Penalty)"
                        )
                    }
                }
            }
        }

        // Phase 2C: Independent Rider Network Option (Own Fleet / Dunzo / Porter / Shadowfax)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Hub, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Hyperlocal Fleet Dispatch Network",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${selectedFleetProvider.label} • ${selectedFleetProvider.feeNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FleetProvider.entries) { provider ->
                            FilterChip(
                                selected = selectedFleetProvider == provider,
                                onClick = { onSelectFleetProvider(provider) },
                                label = { Text(provider.shortLabel) },
                                modifier = Modifier.testTag("rider_fleet_${provider.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Instant Trip Earnings Wallet (Base + Surge + 100% Tips) + Instant UPI Withdrawal
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    label = "Available UPI",
                    value = formatCurrency(availableWithdrawCents),
                    subtitle = "${completedTrips.size} trips • ${formatCurrency(totalTipsCents)} tips",
                    accent = HerbEmerald,
                    icon = Icons.Filled.AccountBalanceWallet,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Protected Rating",
                    value = String.format("%.1f★", avgRiderRating),
                    subtitle = "Traffic delays shielded",
                    accent = BrassAmber,
                    icon = Icons.Filled.Star,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = EmberSaffron.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Instant Payout to UPI / Bank",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Zero weekly wait • Withdrawn today: ${formatCurrency(withdrawnRiderCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onInstantWithdraw(availableWithdrawCents) },
                        colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("rider_instant_withdraw_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Withdraw")
                    }
                }
            }
        }

        // Active Trips Requiring OTP Proof of Delivery
        if (activeTrips.isNotEmpty()) {
            item {
                Text(
                    text = "Active Delivery (${activeTrips.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(activeTrips, key = { it.id }) { trip ->
                ActiveDeliveryCard(
                    order = trip,
                    isStreamingGps = streamingOrderIds.contains(trip.id),
                    onStepCourierLocation = onStepCourierLocation?.let { cb -> { cb(trip) } },
                    onToggleLiveGpsStream = onToggleLiveGpsStream?.let { cb -> { cb(trip) } },
                    onPushDeviceGps = onPushDeviceGps?.let { cb -> { loc -> cb(trip, loc) } },
                    onVerifiedDelivery = { onCompleteDelivery(trip) }
                )
            }
        }

        // Incoming Smart Auto-Dispatch Jobs
        item {
            Text(
                text = "Fair-Pay Pickup Queue (${dispatchQueue.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (!riderOnline || riderRestBreak) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (riderRestBreak) {
                            "Enjoy your 15-minute paid rest & hydration break. Your acceptance score and rating remain 100% protected."
                        } else {
                            "Toggle Online above to receive proximity-matched ApniRasoi dispatches with guaranteed ₹55 base pay."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (dispatchQueue.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Filled.DeliveryDining,
                    title = "No Ready Pickups Right Now",
                    subtitle = "Once a Chef marks an order READY on the Kitchen Display Screen, it appears here with transparent base pay, weather bonus, and 100% customer tip.",
                    primaryActionLabel = "Open Chef KDS",
                    onPrimaryAction = onSwitchToChef
                )
            }
        } else {
            // Phase 2C: Optimized Order Pooling (Batched clustered pickups in one route)
            if (dispatchQueue.size >= 2) {
                item {
                    val pooledBatch = dispatchQueue.take(3)
                    val combinedKm = pooledBatch.sumOf { it.riderDistanceKm } * 0.72
                    val combinedPayout = pooledBatch.sumOf { order ->
                        val surge = if (order.weatherBonusCents > 0L) order.weatherBonusCents else if (weatherSurgeActive) 2500L else 0L
                        order.riderPayoutCents + surge + order.riderTipCents
                    } + 2000L // ₹20 multi-stop efficiency bonus
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = CobaltDispatch.copy(alpha = 0.10f),
                        border = BorderStroke(1.5.dp, CobaltDispatch.copy(alpha = 0.65f))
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Route, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                                    StatusPill(text = "OPTIMIZED POOL • ${pooledBatch.size} ORDERS", accent = CobaltDispatch)
                                }
                                Text(
                                    text = "+${formatCurrency(combinedPayout)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = HerbEmerald
                                )
                            }
                            Text(
                                text = "Clustered Route (${String.format("%.1f", combinedKm)} km total • Saves 28% fuel + ₹20 pool bonus)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = pooledBatch.joinToString("  •  ") { "${it.orderNumber} (${it.kitchenName})" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onAcceptPooledBatch(pooledBatch) },
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rider_accept_pooled_batch")
                            ) {
                                Icon(Icons.Filled.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Accept Pooled ${pooledBatch.size}-Order Route")
                            }
                        }
                    }
                }
            }

            items(dispatchQueue, key = { it.id }) { job ->
                val jitPlan = remember(job.id, orders.size) {
                    HyperlocalMarketplaceEngine.computeKptAndJitPlan(job, orders)
                }
                DispatchJobCard(
                    order = job,
                    jitPlan = jitPlan,
                    weatherSurgeActive = weatherSurgeActive,
                    countdownSec = countdownSec,
                    onAccept = { onAcceptDispatch(job) }
                )
            }
        }

        // Completed Trips Log
        if (completedTrips.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Completed Trips",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(completedTrips.take(5), key = { it.id }) { done ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("${done.orderNumber} • ${done.kitchenName}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Base ${formatCurrency(done.riderPayoutCents)} + Surge ${formatCurrency(done.weatherBonusCents)} + Tip ${formatCurrency(done.riderTipCents)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "+${formatCurrency(done.totalRiderEarningsCents)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = HerbEmerald
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun DispatchJobCard(
    order: KitchenOrder,
    jitPlan: KptAndJitPlan,
    weatherSurgeActive: Boolean,
    countdownSec: Int,
    onAccept: () -> Unit
) {
    val effectiveSurge = if (order.weatherBonusCents > 0L) order.weatherBonusCents else if (weatherSurgeActive) 2500L else 0L
    val totalEarning = order.riderPayoutCents + effectiveSurge + order.riderTipCents

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, EmberSaffron.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = "JIT MATCH ${jitPlan.bipartiteMatchScore}%", accent = HerbEmerald)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", order.riderDistanceKm)} km",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = MonoFontFamily,
                        color = CobaltDispatch
                    )
                }
                Text(
                    text = "+${formatCurrency(totalEarning)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = HerbEmerald
                )
            }

            // Transparent Rider Pay Breakdown Strip (USP #10)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = HerbEmerald.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "Base ${formatCurrency(order.riderPayoutCents)} • Weather Shield +${formatCurrency(effectiveSurge)} • 100% Tip +${formatCurrency(order.riderTipCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            LinearProgressIndicator(
                progress = { countdownSec / 30f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = EmberSaffron,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )

            Text(
                text = "Pickup: ${order.kitchenName} (${order.orderNumber})",
                style = MaterialTheme.typography.titleMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmberSaffron)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = buildString {
                        append("Drop-off: ${order.customerName} — ${order.deliveryAddress}")
                        if (order.landmark.isNotBlank()) append(" (Near ${order.landmark})")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.packagingEnum == PackagingType.REUSABLE_TIFFIN) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Eco, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Returnable Steel Tiffin Loop • Check for empty tiffin return at drop-off",
                        style = MaterialTheme.typography.labelSmall,
                        color = HerbEmerald
                    )
                }
            }
            Text(
                text = "${order.itemCount} items • ${order.itemsSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Button(
                onClick = onAccept,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_accept_${order.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron)
            ) {
                Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Accept Fair-Pay Trip (${countdownSec}s)")
            }
        }
    }
}

@Composable
private fun ActiveDeliveryCard(
    order: KitchenOrder,
    isStreamingGps: Boolean,
    onStepCourierLocation: (() -> Unit)?,
    onToggleLiveGpsStream: (() -> Unit)?,
    onPushDeviceGps: ((LatLng) -> Unit)?,
    onVerifiedDelivery: () -> Unit
) {
    val context = LocalContext.current
    val routeSnapshot = remember(order) { OrderGeoTracker.resolveOrderMapSnapshot(order) }
    var otpInput by remember(order.id) { mutableStateOf("") }
    var otpError by remember(order.id) { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, CobaltDispatch)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = "OUT FOR DELIVERY", accent = CobaltDispatch)
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily
                )
            }
            Text("Delivering to ${order.customerName}", style = MaterialTheme.typography.titleMedium)
            if (order.riderName.isNotBlank()) {
                Text(
                    text = buildString {
                        append("Courier: ${order.riderName}")
                        if (order.courierVehicle.isNotBlank()) append(" • ${order.courierVehicle}")
                        if (order.courierPhone.isNotBlank()) append(" • ${order.courierPhone}")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaltDispatch,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = buildString {
                    append(order.deliveryAddress)
                    if (order.landmark.isNotBlank()) append(" • Landmark: ${order.landmark}")
                    append(" • ${order.fleetProviderEnum.shortLabel}")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Guaranteed Take-Home: ${formatCurrency(order.totalRiderEarningsCents)} (Base ${formatCurrency(order.riderPayoutCents)} + Surge ${formatCurrency(order.weatherBonusCents)} + Tip ${formatCurrency(order.riderTipCents)})",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = MonoFontFamily,
                color = HerbEmerald
            )
            if (order.packagingEnum == PackagingType.REUSABLE_TIFFIN) {
                Text(
                    text = "Zero-Plastic Steel Tiffin • Collect any empty customer tiffin",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassAmber
                )
            }

            OrderLiveTrackingMapCard(
                order = order,
                isStreamingGps = isStreamingGps,
                onStepCourierLocation = onStepCourierLocation,
                onToggleLiveStream = onToggleLiveGpsStream,
                onPushDeviceGps = onPushDeviceGps,
                mapHeight = 200.dp,
                showRiderGpsControls = true
            )

            // One-Tap Turn-by-Turn Google Maps Navigation (Kitchen Pickup & Customer Drop-Off)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        OrderGeoTracker.openGoogleMapsNavigation(
                            context = context,
                            destination = routeSnapshot.kitchenLatLng,
                            origin = routeSnapshot.courierLatLng,
                            label = order.kitchenName
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_kitchen_${order.id}")
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmberSaffron)
                    Spacer(Modifier.width(4.dp))
                    Text("Nav to Kitchen", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Button(
                    onClick = {
                        OrderGeoTracker.openGoogleMapsNavigation(
                            context = context,
                            destination = routeSnapshot.customerLatLng,
                            origin = routeSnapshot.courierLatLng,
                            label = order.customerName
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_customer_${order.id}")
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nav to Customer", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Proof of Delivery OTP (Customer Code: ${order.deliveryOtp})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = otpInput,
                onValueChange = {
                    otpInput = it.filter { ch -> ch.isDigit() }.take(4)
                    otpError = null
                },
                label = { Text("Enter 4-digit Handoff OTP") },
                leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                singleLine = true,
                isError = otpError != null,
                supportingText = otpError?.let { msg -> { Text(msg) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_otp_input_${order.id}")
            )
            Button(
                onClick = {
                    if (otpInput == order.deliveryOtp) {
                        onVerifiedDelivery()
                    } else {
                        otpError = "OTP does not match (${order.deliveryOtp}). Confirm with customer."
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_complete_${order.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Verify OTP & Complete Delivery")
            }
        }
    }
}
