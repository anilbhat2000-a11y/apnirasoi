package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CityTier
import com.example.data.DeliveryPartnerApplication
import com.example.data.FleetProvider
import com.example.data.GrievanceStatus
import com.example.data.GrievanceTicket
import com.example.data.InventoryItem
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.KitchenStation
import com.example.data.OrderChannel
import com.example.data.OrderStatus
import com.example.data.PackagingType
import com.example.data.PayoutSettlement
import com.example.data.PayoutStatus
import com.example.data.PromoCode
import com.example.data.RiderBgvStatus
import com.example.data.VerificationStatus
import com.example.delivery.HyperlocalMarketplaceEngine
import com.example.R
import com.example.ui.components.BarDatum
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PortalVisualHeaderBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.orderStatusColor
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

private enum class AdminKitchenFilter(val label: String) {
    ALL("All"),
    PENDING("Pending KYC"),
    APPROVED("Approved"),
    FLAGSHIP("1P Flagship")
}

private enum class AdminOrderFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DELIVERED("Delivered"),
    DISPUTED("Disputed")
}

@Composable
fun AdminControlScreen(
    kitchens: List<KitchenPartner>,
    orders: List<KitchenOrder>,
    inventory: List<InventoryItem>,
    promos: List<PromoCode>,
    grievances: List<GrievanceTicket>,
    settlements: List<PayoutSettlement> = emptyList(),
    selectedFleetProvider: FleetProvider,
    isBusy: Boolean,
    onSelectFleetProvider: (FleetProvider) -> Unit,
    onRegisterKitchen: (
        name: String,
        chefName: String,
        cuisine: String,
        story: String,
        firstParty: Boolean,
        fssaiLicense: String,
        commissionPercent: Double,
        prepTimeMinutes: Int,
        city: String,
        cityTier: CityTier
    ) -> Unit,
    onSetVerification: (KitchenPartner, VerificationStatus) -> Unit,
    onUpdateCommission: (KitchenPartner, Double) -> Unit,
    onToggleKitchenOnline: (KitchenPartner) -> Unit,
    onToggleKitchenAutoDispatch: (KitchenPartner) -> Unit,
    onToggleKitchenFeatured: (KitchenPartner) -> Unit,
    onAddPromo: (code: String, title: String, discountPercent: Int, minOrderCents: Int) -> Unit,
    onTogglePromo: (PromoCode) -> Unit,
    onToggleDispute: (KitchenOrder) -> Unit,
    onAssignHumanSpecialist: (GrievanceTicket) -> Unit,
    onResolveGrievance: (GrievanceTicket) -> Unit,
    onUpdateSettlementStatus: (PayoutSettlement, PayoutStatus, String) -> Unit = { _, _, _ -> },
    onFeedback: (String) -> Unit = {},
    onBootstrapWorkspace: () -> Unit,
    surgeMultiplier: Double = 1.0,
    onSelectSurgeMultiplier: (Double) -> Unit = {},
    riderApplications: List<DeliveryPartnerApplication> = emptyList(),
    onReviewRiderBgv: (DeliveryPartnerApplication, RiderBgvStatus, String) -> Unit = { _, _, _ -> }
) {
    // 4 clean, focused Admin sections: 0 = Overview, 1 = Kitchens, 2 = Orders, 3 = Desk & Ops
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddKitchenDialog by remember { mutableStateOf(false) }
    var showAddPromoDialog by remember { mutableStateOf(false) }
    var previewSettlement by remember { mutableStateOf<PayoutSettlement?>(null) }
    var settleTarget by remember { mutableStateOf<PayoutSettlement?>(null) }
    var utrInput by remember { mutableStateOf("") }

    // Search & filter state for Kitchens and Orders
    var kitchenQuery by remember { mutableStateOf("") }
    var kitchenFilter by remember { mutableStateOf(AdminKitchenFilter.ALL) }
    var orderQuery by remember { mutableStateOf("") }
    var orderFilter by remember { mutableStateOf(AdminOrderFilter.ALL) }

    val pendingCount = remember(kitchens) { kitchens.count { it.verificationEnum == VerificationStatus.PENDING } }
    val openGrievancesCount = remember(grievances) { grievances.count { it.statusEnum != GrievanceStatus.REFUNDED_RESOLVED } }
    val disputedOrdersCount = remember(orders) { orders.count { it.disputeFlagged } }
    val activeOrdersCount = remember(orders) {
        orders.count { it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED }
    }
    val gmvCents = remember(orders) {
        orders.filter { it.statusEnum != OrderStatus.CANCELLED }.sumOf { it.totalCents }
    }
    val platformCommissionCents = remember(orders) {
        orders.filter { it.statusEnum != OrderStatus.CANCELLED }.sumOf { it.commissionCents }
    }
    val totalCustomerSavings = remember(orders) {
        orders.filter { it.statusEnum != OrderStatus.CANCELLED }.sumOf { it.customerSavingsVsAggregatorCents }
    }
    val totalPlasticSavedGrams = remember(orders) {
        orders.filter { it.statusEnum != OrderStatus.CANCELLED }.sumOf { it.packagingEnum.plasticSavedGrams }
    }
    val reusableTiffinPct = remember(orders) {
        val valid = orders.filter { it.statusEnum != OrderStatus.CANCELLED }
        if (valid.isEmpty()) 0 else (valid.count { it.packagingEnum == PackagingType.REUSABLE_TIFFIN } * 100) / valid.size
    }
    val avgPrepMins = remember(orders) {
        val measured = orders.filter { it.actualPrepMinutes > 0 }
        if (measured.isEmpty()) 0 else measured.map { it.actualPrepMinutes }.average().toInt()
    }
    val onTimePct = remember(orders) {
        val measured = orders.filter { it.actualPrepMinutes > 0 }
        if (measured.isEmpty()) 100
        else (measured.count { it.actualPrepMinutes <= it.targetPrepMinutes } * 100) / measured.size
    }
    val lowStockAlerts = remember(inventory) { inventory.count { it.isLowStock || it.isOutOfStock } }

    val filteredKitchens = remember(kitchens, kitchenQuery, kitchenFilter) {
        val q = kitchenQuery.trim().lowercase()
        kitchens.filter { k ->
            val matchesFilter = when (kitchenFilter) {
                AdminKitchenFilter.ALL -> true
                AdminKitchenFilter.PENDING -> k.verificationEnum == VerificationStatus.PENDING
                AdminKitchenFilter.APPROVED -> k.verificationEnum == VerificationStatus.APPROVED
                AdminKitchenFilter.FLAGSHIP -> k.firstParty
            }
            val matchesQuery = q.isEmpty() ||
                k.name.lowercase().contains(q) ||
                k.chefName.lowercase().contains(q) ||
                k.city.lowercase().contains(q) ||
                k.fssaiLicense.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val filteredOrders = remember(orders, orderQuery, orderFilter) {
        val q = orderQuery.trim().lowercase()
        orders.filter { o ->
            val matchesFilter = when (orderFilter) {
                AdminOrderFilter.ALL -> true
                AdminOrderFilter.ACTIVE -> o.statusEnum != OrderStatus.DELIVERED && o.statusEnum != OrderStatus.CANCELLED
                AdminOrderFilter.DELIVERED -> o.statusEnum == OrderStatus.DELIVERED
                AdminOrderFilter.DISPUTED -> o.disputeFlagged
            }
            val matchesQuery = q.isEmpty() ||
                o.orderNumber.lowercase().contains(q) ||
                o.customerName.lowercase().contains(q) ||
                o.kitchenName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sunlit Indian Culinary Ops Visual Banner
            item {
                PortalVisualHeaderBanner(
                    imageRes = R.drawable.img_apnirasoi_ops_banner_1796566428023,
                    badge = "PUNE CONTROL TOWER • ${kitchens.size} KITCHENS",
                    title = "ApniRasoi Operations",
                    subtitle = "$activeOrdersCount live orders • $pendingCount KYC pending • ${selectedFleetProvider.shortLabel}",
                    accent = CobaltDispatch,
                    contentDescription = "Indian brass masala dabba and stainless steel tiffin operations banner",
                    modifier = Modifier.testTag("admin_portal_hero_banner")
                )
            }
            // Executive Admin Operations Header + Instant Quick Actions
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Admin Command Center",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "${kitchens.size} Kitchens • $activeOrdersCount Active Orders • ${selectedFleetProvider.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = if (openGrievancesCount == 0 && pendingCount == 0) "ALL CLEAR" else "ATTENTION",
                                accent = if (openGrievancesCount == 0 && pendingCount == 0) HerbEmerald else BrassAmber
                            )
                        }

                        // One-tap Action Row (always reachable from any tab)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddKitchenDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_add_kitchen_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Kitchen", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showAddPromoDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_add_promo_button")
                            ) {
                                Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Promo", maxLines = 1)
                            }
                        }

                        // Action-Needed Shortcut Strip
                        if (pendingCount > 0 || openGrievancesCount > 0 || disputedOrdersCount > 0 || lowStockAlerts > 0) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (pendingCount > 0) {
                                    item {
                                        AdminAlertPill(
                                            text = "$pendingCount Pending KYC",
                                            accent = BrassAmber,
                                            onClick = {
                                                selectedTab = 1
                                                kitchenFilter = AdminKitchenFilter.PENDING
                                            }
                                        )
                                    }
                                }
                                if (openGrievancesCount > 0) {
                                    item {
                                        AdminAlertPill(
                                            text = "$openGrievancesCount Human Support",
                                            accent = ChiliCrimson,
                                            onClick = { selectedTab = 3 }
                                        )
                                    }
                                }
                                if (disputedOrdersCount > 0) {
                                    item {
                                        AdminAlertPill(
                                            text = "$disputedOrdersCount Disputed Orders",
                                            accent = ChiliCrimson,
                                            onClick = {
                                                selectedTab = 2
                                                orderFilter = AdminOrderFilter.DISPUTED
                                            }
                                        )
                                    }
                                }
                                if (lowStockAlerts > 0) {
                                    item {
                                        AdminAlertPill(
                                            text = "$lowStockAlerts Low Pantry SKUs",
                                            accent = CobaltDispatch,
                                            onClick = { selectedTab = 0 }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clean 4-Tab Segmented Navigation
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 4),
                        modifier = Modifier.testTag("admin_tab_analytics")
                    ) { Text("Overview", maxLines = 1) }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 4),
                        modifier = Modifier.testTag("admin_tab_kitchens")
                    ) {
                        Text(if (pendingCount > 0) "Kitchens ($pendingCount)" else "Kitchens", maxLines = 1)
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 4),
                        modifier = Modifier.testTag("admin_tab_orders")
                    ) {
                        Text(if (disputedOrdersCount > 0) "Orders (!$disputedOrdersCount)" else "Orders", maxLines = 1)
                    }
                    SegmentedButton(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        shape = SegmentedButtonDefaults.itemShape(3, 4),
                        modifier = Modifier.testTag("admin_tab_promos")
                    ) { Text(if (openGrievancesCount > 0) "Desk ($openGrievancesCount)" else "Desk", maxLines = 1) }
                }
            }

            when (selectedTab) {
                // TAB 0: EXECUTIVE OVERVIEW & ANALYTICS
                0 -> {
                    if (kitchens.isEmpty() && orders.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                icon = Icons.Filled.Analytics,
                                title = "Analytics Ready For Live Data",
                                subtitle = "Launch your first flagship cloud kitchen or initialize the starter ecosystem to track live GMV, commission payouts, channel mix, and SLA velocity.",
                                primaryActionLabel = "Launch Flagship Kitchen",
                                onPrimaryAction = { showAddKitchenDialog = true },
                                showBootstrapAction = true,
                                onBootstrapWorkspace = onBootstrapWorkspace,
                                isBusy = isBusy
                            )
                        }
                    } else {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard(
                                    label = "Gross Sales (GMV)",
                                    value = formatCurrency(gmvCents),
                                    subtitle = "${orders.size} total orders",
                                    accent = EmberSaffron,
                                    icon = Icons.Filled.AttachMoney,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    label = "Platform Earnings",
                                    value = formatCurrency(platformCommissionCents),
                                    subtitle = "Fair low-fee pool",
                                    accent = HerbEmerald,
                                    icon = Icons.Filled.Percent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard(
                                    label = "Customer Savings",
                                    value = formatCurrency(totalCustomerSavings),
                                    subtitle = "₹0 platform fee vs ₹17.58",
                                    accent = HerbEmerald,
                                    icon = Icons.Filled.Savings,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    label = "Plastic Prevented",
                                    value = "${totalPlasticSavedGrams}g",
                                    subtitle = "$reusableTiffinPct% steel tiffins",
                                    accent = CobaltDispatch,
                                    icon = Icons.Filled.Eco,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard(
                                    label = "Avg Prep Time",
                                    value = if (avgPrepMins > 0) "${avgPrepMins}m" else "22m",
                                    subtitle = "$onTimePct% on-time SLA",
                                    accent = BrassAmber,
                                    icon = Icons.Filled.Speed,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    label = "Human Support",
                                    value = "$openGrievancesCount open",
                                    subtitle = "<15m NCH SLA • 0 bots",
                                    accent = if (openGrievancesCount > 0) ChiliCrimson else HerbEmerald,
                                    icon = Icons.Filled.SupportAgent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Live Pune Demand vs. Rider Supply Heatmap & Dynamic Surge Control
                        item {
                            val heatmapMetrics = remember(orders, surgeMultiplier) {
                                HyperlocalMarketplaceEngine.computePuneHeatmapZones(
                                    orders = orders,
                                    baseSurgeMultiplier = surgeMultiplier
                                )
                            }
                            PuneDemandHeatmapCard(
                                metrics = heatmapMetrics,
                                surgeMultiplier = surgeMultiplier,
                                onSelectSurgeMultiplier = onSelectSurgeMultiplier
                            )
                        }

                        // Automated Fraud, COD Risk & KPT SLA Anomaly Radar
                        item {
                            val fraudAlerts = remember(orders, grievances) {
                                HyperlocalMarketplaceEngine.detectMarketplaceAnomalies(
                                    orders = orders,
                                    grievances = grievances
                                )
                            }
                            AdminFraudRadarCard(
                                alerts = fraudAlerts,
                                onInspectOrders = {
                                    selectedTab = 2
                                    orderFilter = if (disputedOrdersCount > 0) AdminOrderFilter.DISPUTED else AdminOrderFilter.ACTIVE
                                }
                            )
                        }

                        // City Tier Parity Bar Chart
                        item {
                            val tierData = CityTier.entries.map { tier ->
                                val count = orders.count { it.cityTierEnum == tier }
                                val kCount = kitchens.count { it.cityTierEnum == tier }
                                val color = when (tier) {
                                    CityTier.METRO -> CobaltDispatch
                                    CityTier.TIER_2 -> EmberSaffron
                                    CityTier.TIER_3 -> HerbEmerald
                                }
                                BarDatum(
                                    label = "${tier.label} ($kCount kitchens • ${tier.slaBadge})",
                                    value = (count + kCount).toFloat(),
                                    displayValue = "$count orders",
                                    color = color
                                )
                            }
                            HorizontalBarChart(
                                title = "City Tier Reach (Metro, Tier-2 & Tier-3 Parity)",
                                data = tierData
                            )
                        }

                        // Channel Revenue Chart
                        item {
                            val channelData = OrderChannel.entries.map { ch ->
                                val rev = orders.filter { it.channelEnum == ch && it.statusEnum != OrderStatus.CANCELLED }
                                    .sumOf { it.totalCents }
                                val color = when (ch) {
                                    OrderChannel.DIRECT_APP -> EmberSaffron
                                    OrderChannel.UBER_EATS -> HerbEmerald
                                    OrderChannel.DOORDASH -> ChiliCrimson
                                    OrderChannel.GRUBHUB -> CobaltDispatch
                                }
                                BarDatum(
                                    label = ch.label,
                                    value = rev.toFloat(),
                                    displayValue = formatCurrency(rev),
                                    color = color
                                )
                            }
                            HorizontalBarChart(
                                title = "Revenue by Order Channel",
                                data = channelData
                            )
                        }

                        // Station Load Chart
                        item {
                            val stationData = KitchenStation.entries.map { st ->
                                val count = orders.count { it.stationEnum == st }
                                BarDatum(
                                    label = "${st.label} Station",
                                    value = count.toFloat(),
                                    displayValue = "$count tickets",
                                    color = if (count >= 3) BrassAmber else CobaltDispatch
                                )
                            }
                            HorizontalBarChart(
                                title = "Kitchen Station Load",
                                data = stationData
                            )
                        }

                        // Partner Payout Settlements Card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Partner Payout Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Net settlement owed to each cloud kitchen",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(text = "${kitchens.size} OUTLETS", accent = HerbEmerald)
                                    }
                                    kitchens.forEachIndexed { idx, kitchen ->
                                        val kOrders = orders.filter { it.kitchenId == kitchen.id && it.statusEnum != OrderStatus.CANCELLED }
                                        val gross = kOrders.sumOf { it.totalCents }
                                        val comm = kOrders.sumOf { it.commissionCents }
                                        val netPayout = (gross - comm).coerceAtLeast(0L)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(kitchen.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${if (kitchen.firstParty) "1P Flagship (0%)" else "${kitchen.commissionPercent.toInt()}% comm"} • ${kOrders.size} orders • ${kitchen.city}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatCurrency(netPayout),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HerbEmerald
                                                )
                                                Text(
                                                    text = "Fee ${formatCurrency(comm)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = MonoFontFamily,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (idx < kitchens.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: KITCHENS & KYC ONBOARDING (WITH SEARCH + STATUS FILTERS)
                1 -> {
                    item {
                        OutlinedTextField(
                            value = kitchenQuery,
                            onValueChange = { kitchenQuery = it },
                            placeholder = { Text("Search kitchen, chef, city, or FSSAI #...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = if (kitchenQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { kitchenQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_kitchen_search")
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdminKitchenFilter.entries) { filter ->
                                val count = when (filter) {
                                    AdminKitchenFilter.ALL -> kitchens.size
                                    AdminKitchenFilter.PENDING -> kitchens.count { it.verificationEnum == VerificationStatus.PENDING }
                                    AdminKitchenFilter.APPROVED -> kitchens.count { it.verificationEnum == VerificationStatus.APPROVED }
                                    AdminKitchenFilter.FLAGSHIP -> kitchens.count { it.firstParty }
                                }
                                FilterChip(
                                    selected = kitchenFilter == filter,
                                    onClick = { kitchenFilter = filter },
                                    label = { Text("${filter.label} ($count)") },
                                    modifier = Modifier.testTag("admin_kitchen_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (kitchens.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                icon = Icons.Filled.Store,
                                title = "No Cloud Kitchens Registered",
                                subtitle = "Launch your Admin First-Party Flagship kitchen or onboard third-party chef partners for FSSAI verification.",
                                primaryActionLabel = "Register First Kitchen",
                                onPrimaryAction = { showAddKitchenDialog = true },
                                showBootstrapAction = true,
                                onBootstrapWorkspace = onBootstrapWorkspace,
                                isBusy = isBusy
                            )
                        }
                    } else if (filteredKitchens.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "No kitchens match your current filter. Clear search or switch filter above.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredKitchens, key = { it.id }) { kitchen ->
                            AdminKitchenCard(
                                kitchen = kitchen,
                                onApprove = { onSetVerification(kitchen, VerificationStatus.APPROVED) },
                                onReject = { onSetVerification(kitchen, VerificationStatus.REJECTED) },
                                onDecreaseComm = { onUpdateCommission(kitchen, (kitchen.commissionPercent - 1.0).coerceAtLeast(0.0)) },
                                onIncreaseComm = { onUpdateCommission(kitchen, (kitchen.commissionPercent + 1.0).coerceAtMost(50.0)) },
                                onToggleOnline = { onToggleKitchenOnline(kitchen) },
                                onToggleAutoDispatch = { onToggleKitchenAutoDispatch(kitchen) },
                                onToggleFeatured = { onToggleKitchenFeatured(kitchen) }
                            )
                        }
                    }
                }

                // TAB 2: DEDICATED LIVE ORDERS & DISPUTE OVERSIGHT
                2 -> {
                    item {
                        OutlinedTextField(
                            value = orderQuery,
                            onValueChange = { orderQuery = it },
                            placeholder = { Text("Search order #, customer, or kitchen...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = if (orderQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { orderQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_order_search")
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdminOrderFilter.entries) { filter ->
                                val count = when (filter) {
                                    AdminOrderFilter.ALL -> orders.size
                                    AdminOrderFilter.ACTIVE -> activeOrdersCount
                                    AdminOrderFilter.DELIVERED -> orders.count { it.statusEnum == OrderStatus.DELIVERED }
                                    AdminOrderFilter.DISPUTED -> disputedOrdersCount
                                }
                                FilterChip(
                                    selected = orderFilter == filter,
                                    onClick = { orderFilter = filter },
                                    label = { Text("${filter.label} ($count)") },
                                    modifier = Modifier.testTag("admin_order_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (orders.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                icon = Icons.Filled.ReceiptLong,
                                title = "No Orders Yet",
                                subtitle = "Live customer and partner orders will stream here in real time with full commission, fleet, and dispute controls.",
                                primaryActionLabel = "Initialize Starter Data",
                                onPrimaryAction = onBootstrapWorkspace,
                                isBusy = isBusy
                            )
                        }
                    } else if (filteredOrders.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "No orders match this filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredOrders, key = { it.id }) { order ->
                            AdminOrderOverviewCard(
                                order = order,
                                onToggleDispute = { onToggleDispute(order) }
                            )
                        }
                    }
                }

                // TAB 3: HUMAN SUPPORT DESK, FLEET ROUTING & PLATFORM PROMOS
                3 -> {
                    // Hyperlocal Fleet Routing Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("Hyperlocal Fleet Routing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${selectedFleetProvider.label} • ${selectedFleetProvider.feeNote}",
                                            style = MaterialTheme.typography.bodySmall,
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
                                            modifier = Modifier.testTag("admin_fleet_${provider.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Human Support Grievance Desk
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Human Support Desk (${grievances.size})",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "15-min human resolution SLA • Zero chatbot loops",
                                style = MaterialTheme.typography.bodySmall,
                                color = HerbEmerald
                            )
                        }
                    }

                    if (grievances.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = HerbEmerald.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "All clear! Zero open customer grievances right now.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(grievances, key = { "admin_g_${it.id}" }) { ticket ->
                            AdminGrievanceCard(
                                ticket = ticket,
                                onAssignHumanSpecialist = { onAssignHumanSpecialist(ticket) },
                                onResolveGrievance = { onResolveGrievance(ticket) }
                            )
                        }
                    }

                    // Platform Promo Codes
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Platform Promo Codes", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${promos.count { it.active }} active out of ${promos.size} campaigns",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { showAddPromoDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }

                    items(promos, key = { it.id }) { promo ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${promo.code} • ${promo.discountPercent}% OFF",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${promo.title} • Min ${formatCurrency(promo.minOrderCents)} • ${promo.usageCount} uses",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = promo.active,
                                    onCheckedChange = { onTogglePromo(promo) }
                                )
                            }
                        }
                    }

                    // Partner Payout Settlements & Bank UTR Approval Desk
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Partner Payout Settlements (${settlements.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Review weekly kitchen payouts, enter NEFT/IMPS UTR numbers & download GST statements",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (settlements.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    text = "No weekly partner payout statements generated yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(settlements, key = { "admin_settlement_${it.id}" }) { settlement ->
                            PartnerSettlementCard(
                                settlement = settlement,
                                onOpenGstPdf = { previewSettlement = settlement },
                                adminActions = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (settlement.statusEnum == PayoutStatus.PENDING_REVIEW) {
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateSettlementStatus(settlement, PayoutStatus.PROCESSING, "")
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_process_payout_${settlement.id}")
                                            ) {
                                                Text("Mark Processing", maxLines = 1)
                                            }
                                        }
                                        if (settlement.statusEnum != PayoutStatus.SETTLED) {
                                            Button(
                                                onClick = {
                                                    settleTarget = settlement
                                                    utrInput = settlement.utrNumber.ifBlank {
                                                        "HDFCN${System.currentTimeMillis().toString().takeLast(11)}"
                                                    }
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_settle_payout_${settlement.id}")
                                            ) {
                                                Text("Settle + UTR", maxLines = 1)
                                            }
                                        } else {
                                            Text(
                                                text = "Settled to partner bank • UTR ${settlement.utrNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HerbEmerald,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // --- DELIVERY PARTNER BGV VERIFICATION DESK ---
                    item {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Delivery Partner BGV Approvals",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Verify Aadhaar/PAN KYC, mode-specific DL/RC, fee receipts & 100% training before activating rider IDs.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "${riderApplications.count { it.bgvEnum == RiderBgvStatus.BGV_IN_PROGRESS }} Pending",
                                accent = if (riderApplications.any { it.bgvEnum == RiderBgvStatus.BGV_IN_PROGRESS }) BrassAmber else HerbEmerald
                            )
                        }
                    }

                    if (riderApplications.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "No delivery partner registration applications submitted yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(riderApplications, key = { "admin_rider_bgv_${it.id}" }) { app ->
                            val bgvAccent = when (app.bgvEnum) {
                                RiderBgvStatus.APPROVED -> HerbEmerald
                                RiderBgvStatus.BGV_IN_PROGRESS -> BrassAmber
                                RiderBgvStatus.REJECTED -> ChiliCrimson
                                RiderBgvStatus.DRAFT -> CobaltDispatch
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, bgvAccent.copy(alpha = 0.4f))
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
                                                text = app.fullName.ifBlank { "Delivery Partner Applicant" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${app.deliveryZone} (${app.city}) • ${app.vehicleEnum.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(text = app.bgvEnum.shortLabel, accent = bgvAccent)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPill(
                                            text = if (app.isKycComplete) "KYC OK" else "KYC Draft",
                                            accent = if (app.isKycComplete) HerbEmerald else BrassAmber
                                        )
                                        StatusPill(
                                            text = if (app.feePaid) "Fee Paid" else "Fee Due",
                                            accent = if (app.feePaid) HerbEmerald else ChiliCrimson
                                        )
                                        StatusPill(
                                            text = "Train ${app.trainingPercent}%",
                                            accent = if (app.trainingPercent >= 100) HerbEmerald else CobaltDispatch
                                        )
                                    }

                                    Text(
                                        text = buildString {
                                            append("Phone: +91 ${app.mobileNumber.ifBlank { "—" }} • Age ${app.ageYears}")
                                            if (app.ifscCode.isNotBlank()) append(" • IFSC ${app.ifscCode}")
                                            if (app.feeReceiptId.isNotBlank()) append(" • Receipt ${app.feeReceiptId}")
                                            if (!app.vehicleEnum.requiresLicenseAndRc) append(" • No DL/RC required")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (app.bgvEnum != RiderBgvStatus.APPROVED) {
                                            Button(
                                                onClick = {
                                                    onReviewRiderBgv(
                                                        app,
                                                        RiderBgvStatus.APPROVED,
                                                        "BGV & KYC approved by ApniRasoi Admin. Active in ${app.deliveryZone}."
                                                    )
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_approve_rider_bgv_${app.id}")
                                            ) {
                                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Approve BGV", maxLines = 1)
                                            }
                                        }
                                        if (app.bgvEnum != RiderBgvStatus.REJECTED) {
                                            OutlinedButton(
                                                onClick = {
                                                    onReviewRiderBgv(
                                                        app,
                                                        RiderBgvStatus.REJECTED,
                                                        "Please re-upload clearer Aadhaar/selfie or bank cheque photo for BGV."
                                                    )
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_reject_rider_bgv_${app.id}")
                                            ) {
                                                Text("Request Re-Submit", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddKitchenDialog) {
        RegisterKitchenDialog(
            isBusy = isBusy,
            onDismiss = { showAddKitchenDialog = false },
            onSubmit = { name, chef, cuisine, story, firstParty, fssai, comm, prep, city, tier ->
                onRegisterKitchen(name, chef, cuisine, story, firstParty, fssai, comm, prep, city, tier)
                showAddKitchenDialog = false
            }
        )
    }

    if (showAddPromoDialog) {
        CreatePromoDialog(
            isBusy = isBusy,
            onDismiss = { showAddPromoDialog = false },
            onSubmit = { code, title, disc, minCents ->
                onAddPromo(code, title, disc, minCents)
                showAddPromoDialog = false
            }
        )
    }

    previewSettlement?.let { settlement ->
        PartnerSettlementInvoiceDialog(
            settlement = settlement,
            onDismiss = { previewSettlement = null },
            onFeedback = onFeedback
        )
    }

    settleTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { settleTarget = null },
            title = { Text("Confirm Bank Settlement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.kitchenName} • ${target.weekLabel}\nNet Bank Payout: ${formatCurrency(target.netPayoutCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.uppercase().take(32) },
                        label = { Text("NEFT / IMPS Bank UTR Reference") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_settlement_utr_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettlementStatus(target, PayoutStatus.SETTLED, utrInput.trim())
                        settleTarget = null
                    },
                    enabled = utrInput.isNotBlank() && !isBusy,
                    modifier = Modifier.testTag("admin_confirm_settle_button")
                ) {
                    Text("Mark Settled")
                }
            },
            dismissButton = {
                TextButton(onClick = { settleTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminAlertPill(
    text: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
        }
    }
}

@Composable
private fun AdminOrderOverviewCard(
    order: KitchenOrder,
    onToggleDispute: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (order.disputeFlagged) 1.5.dp else 1.dp,
            color = if (order.disputeFlagged) ChiliCrimson else MaterialTheme.colorScheme.outlineVariant
        )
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
                        text = "${order.orderNumber} • ${order.kitchenName}",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${order.customerName} • ${order.channelEnum.label} • ${order.fleetProviderEnum.shortLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = order.statusEnum.label.uppercase(),
                    accent = orderStatusColor(order.statusEnum)
                )
            }

            Text(
                text = "${order.itemCount} items: ${order.itemsSummary}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatCurrency(order.totalCents),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Platform fee ${formatCurrency(order.commissionCents)} • ${order.packagingEnum.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onToggleDispute,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        if (order.disputeFlagged) Icons.Filled.Warning else Icons.Filled.Flag,
                        contentDescription = null,
                        tint = if (order.disputeFlagged) ChiliCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (order.disputeFlagged) "Resolve Dispute" else "Flag Dispute")
                }
            }
        }
    }
}

@Composable
private fun AdminGrievanceCard(
    ticket: GrievanceTicket,
    onAssignHumanSpecialist: () -> Unit,
    onResolveGrievance: () -> Unit
) {
    val accent = when (ticket.statusEnum) {
        GrievanceStatus.OPEN_HUMAN_DESK -> ChiliCrimson
        GrievanceStatus.HUMAN_ASSIGNED -> CobaltDispatch
        GrievanceStatus.REFUNDED_RESOLVED -> HerbEmerald
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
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
                        "${ticket.orderNumber} • ${ticket.categoryEnum.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${ticket.kitchenName} • Lead: ${ticket.assignedSpecialist}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = ticket.statusEnum.label, accent = accent)
            }
            Text(ticket.description, style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Eligible Refund: ${formatCurrency(ticket.refundCents)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
                Text(
                    text = "SLA: ${ticket.slaMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = accent
                )
            }
            if (ticket.statusEnum != GrievanceStatus.REFUNDED_RESOLVED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ticket.statusEnum == GrievanceStatus.OPEN_HUMAN_DESK) {
                        OutlinedButton(
                            onClick = onAssignHumanSpecialist,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Connect Human")
                        }
                    }
                    Button(
                        onClick = onResolveGrievance,
                        colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("resolve_grievance_${ticket.id}")
                    ) {
                        Text("Refund & Resolve")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKitchenCard(
    kitchen: KitchenPartner,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDecreaseComm: () -> Unit,
    onIncreaseComm: () -> Unit,
    onToggleOnline: () -> Unit,
    onToggleAutoDispatch: () -> Unit,
    onToggleFeatured: () -> Unit
) {
    val verColor = when (kitchen.verificationEnum) {
        VerificationStatus.APPROVED -> HerbEmerald
        VerificationStatus.PENDING -> BrassAmber
        VerificationStatus.REJECTED -> ChiliCrimson
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (kitchen.verificationEnum == VerificationStatus.PENDING) 1.5.dp else 1.dp,
            color = if (kitchen.verificationEnum == VerificationStatus.PENDING) BrassAmber else MaterialTheme.colorScheme.outlineVariant
        )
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = if (kitchen.firstParty) "1P FLAGSHIP" else "3P PARTNER",
                        accent = if (kitchen.firstParty) EmberSaffron else CobaltDispatch
                    )
                    StatusPill(text = kitchen.verificationEnum.label.uppercase(), accent = verColor)
                }
                Text(
                    text = "Hygiene ${kitchen.hygieneScore}/100",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(kitchen.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${kitchen.chefName} • ${kitchen.cuisine} • ${kitchen.city} (${kitchen.cityTierEnum.label})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(14.dp), tint = verColor)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = buildString {
                            append("FSSAI: ${kitchen.fssaiLicense}")
                            if (kitchen.gstNumber.isNotBlank()) append(" • GST: ${kitchen.gstNumber}")
                            append(" • Prep: ${kitchen.prepTimeMinutes}m")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (kitchen.organisationName.isNotBlank() || kitchen.contactEmail.isNotBlank() || kitchen.address.isNotBlank()) {
                    Text(
                        text = listOfNotNull(
                            kitchen.organisationName.takeIf { it.isNotBlank() },
                            kitchen.contactPhone.takeIf { it.isNotBlank() },
                            kitchen.contactEmail.takeIf { it.isNotBlank() },
                            kitchen.address.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${kitchen.pricingModelEnum.badge} • ${kitchen.preOrderCutoff}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (kitchen.verificationEnum == VerificationStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("approve_kitchen_${kitchen.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve KYC")
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = ChiliCrimson)
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Commission Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Commission Rate", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        text = "Fair partner model (vs 18–30% industry)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecreaseComm) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease commission")
                    }
                    Text(
                        text = "${kitchen.commissionPercent.toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onIncreaseComm) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase commission")
                    }
                }
            }

            // Clear Operational Toggle Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = kitchen.onlineOpen,
                        onClick = onToggleOnline,
                        label = { Text(if (kitchen.onlineOpen) "Store Open" else "Store Paused") }
                    )
                }
                item {
                    FilterChip(
                        selected = kitchen.autoDispatchEnabled,
                        onClick = onToggleAutoDispatch,
                        label = { Text("Auto-Dispatch") }
                    )
                }
                item {
                    FilterChip(
                        selected = kitchen.featured,
                        onClick = onToggleFeatured,
                        label = { Text("Featured Home") }
                    )
                }
            }
        }
    }
}

@Composable
private fun RegisterKitchenDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, Boolean, String, Double, Int, String, CityTier) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var chefName by remember { mutableStateOf("") }
    var cuisine by remember { mutableStateOf("Home-Style Thali & Low-Oil Bowls") }
    var city by remember { mutableStateOf("Indore") }
    var cityTier by remember { mutableStateOf(CityTier.TIER_2) }
    var story by remember { mutableStateOf("") }
    var firstParty by remember { mutableStateOf(true) }
    var fssai by remember { mutableStateOf("FSSAI-2026-77120") }
    var commission by remember { mutableStateOf("0") }
    var prepMins by remember { mutableStateOf("16") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Cloud Kitchen") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = firstParty,
                        onClick = { firstParty = true; commission = "0" },
                        label = { Text("Admin 1P (0%)") }
                    )
                    FilterChip(
                        selected = !firstParty,
                        onClick = { firstParty = false; commission = "6" },
                        label = { Text("3P Partner (6%)") }
                    )
                }
                Text("City Tier (Bharat Parity)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = cityTier == tier,
                            onClick = { cityTier = tier },
                            label = { Text(tier.label) }
                        )
                    }
                }
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Kitchen Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chefName, onValueChange = { chefName = it }, label = { Text("Lead Chef Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cuisine, onValueChange = { cuisine = it }, label = { Text("Cuisine Specialty") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fssai, onValueChange = { fssai = it }, label = { Text("FSSAI / Safety License #") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = commission, onValueChange = { commission = it }, label = { Text("Fair Comm %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = prepMins, onValueChange = { prepMins = it }, label = { Text("Prep Min") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = story, onValueChange = { story = it }, label = { Text("Kitchen Story") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && name.isNotBlank() && chefName.isNotBlank(),
                onClick = {
                    onSubmit(
                        name,
                        chefName,
                        cuisine,
                        story.ifBlank { "Fresh home-cooked meals prepared daily with verified counter-price parity." },
                        firstParty,
                        fssai,
                        commission.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: if (firstParty) 0.0 else 6.0,
                        prepMins.toIntOrNull()?.coerceIn(5, 90) ?: 16,
                        city.ifBlank { "Indore" },
                        cityTier
                    )
                }
            ) { Text("Register") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreatePromoDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Int, Int) -> Unit
) {
    var code by remember { mutableStateOf("GHAR15") }
    var title by remember { mutableStateOf("15% off homestyle steel tiffin orders") }
    var discount by remember { mutableStateOf("15") }
    var minOrderRupees by remember { mutableStateOf("250") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Platform Promo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Promo Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Campaign Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minOrderRupees, onValueChange = { minOrderRupees = it }, label = { Text("Min Order (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && code.isNotBlank(),
                onClick = {
                    val minPaise = ((minOrderRupees.toDoubleOrNull() ?: 250.0) * 100.0).toInt().coerceIn(0, 1000000)
                    onSubmit(code, title, discount.toIntOrNull()?.coerceIn(5, 70) ?: 15, minPaise)
                }
            ) { Text("Publish Promo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
