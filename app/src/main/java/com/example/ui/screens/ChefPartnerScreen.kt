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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.data.DiningReservation
import com.example.data.InventoryCategory
import com.example.data.InventoryItem
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.KitchenReview
import com.example.data.KitchenStation
import com.example.data.MealSlot
import com.example.data.MealSubscriptionPlan
import com.example.data.OrderChannel
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.PartnerPricingModel
import com.example.data.PayoutSettlement
import com.example.data.RegionalStyle
import com.example.data.ReservationStatus
import com.example.data.SpiceLevel
import com.example.data.SubscriptionCadence
import com.example.data.UserAccountProfile
import com.example.delivery.HyperlocalMarketplaceEngine
import com.example.delivery.KptAndJitPlan
import com.example.notifications.IngredientStockAlertEngine
import com.example.notifications.LowStockIngredientAlert
import com.example.R
import com.example.ui.components.DietaryBadge
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.FramedDishPhoto
import com.example.ui.components.PortalVisualHeaderBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatElapsedTimer
import com.example.ui.components.orderStatusColor
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay

@Composable
fun ChefPartnerScreen(
    kitchens: List<KitchenPartner>,
    menuItems: List<DailyMenuItem>,
    orders: List<KitchenOrder>,
    inventory: List<InventoryItem>,
    subscriptions: List<MealSubscriptionPlan>,
    settlements: List<PayoutSettlement> = emptyList(),
    userProfile: UserAccountProfile? = null,
    lowStockAlerts: List<LowStockIngredientAlert>,
    autoStockAlertsEnabled: Boolean,
    hasOsNotificationPermission: Boolean,
    initialTab: Int = 0,
    isBusy: Boolean,
    onIngestPartnerOrder: (
        kitchen: KitchenPartner?,
        channel: OrderChannel,
        customerName: String,
        itemsSummary: String,
        itemCount: Int,
        totalCents: Int,
        station: KitchenStation,
        priority: OrderPriority,
        instructions: String
    ) -> Unit,
    onAdvanceOrder: (KitchenOrder, OrderStatus) -> Unit,
    onPublishMenuItem: (DishEditorPayload) -> Unit,
    onUpdateMenuItem: (DailyMenuItem, DishEditorPayload) -> Unit,
    onToggleDishStock: (DailyMenuItem) -> Unit,
    onToggleDishSpecial: (DailyMenuItem) -> Unit,
    onDeleteMenuItem: (DailyMenuItem) -> Unit,
    onSaveChefStoryAndPreOrder: (
        kitchen: KitchenPartner,
        story: String,
        instagramHandle: String,
        preOrderCutoff: String,
        pricingModel: PartnerPricingModel,
        kitchenCamCaption: String
    ) -> Unit,
    onCreateSubscriptionPlan: (
        kitchen: KitchenPartner,
        title: String,
        cadence: SubscriptionCadence,
        mealType: String,
        priceCents: Int,
        deliveryWindow: String,
        dietaryTag: DietaryTag
    ) -> Unit,
    onAddInventory: (
        sku: String,
        name: String,
        category: InventoryCategory,
        unit: String,
        qty: Double,
        par: Double,
        reorder: Double,
        costCents: Int,
        supplier: String,
        linkedDishNames: String,
        alertsEnabled: Boolean
    ) -> Unit,
    onUpdateInventoryAlertConfig: (InventoryItem, Double, String, Boolean) -> Unit,
    onAdjustInventory: (InventoryItem, Double) -> Unit,
    onRestockToPar: (InventoryItem) -> Unit,
    onDeleteInventory: (InventoryItem) -> Unit,
    onOpenAlertCenter: () -> Unit,
    onToggleAutoStockAlerts: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestAlert: () -> Unit,
    onSaveBankDetails: (rawAccount: String, ifsc: String, upi: String) -> Unit = { _, _, _ -> },
    onGenerateWeeklySettlement: (KitchenPartner) -> Unit = {},
    onFeedback: (String) -> Unit = {},
    onBootstrapWorkspace: () -> Unit,
    kitchenReviews: List<KitchenReview> = emptyList(),
    reservations: List<DiningReservation> = emptyList(),
    onRejectOrder: (KitchenOrder, String) -> Unit = { _, _ -> },
    onSaveSponsoredAd: (KitchenPartner, Boolean, Long) -> Unit = { _, _, _ -> },
    onUpdateReservationStatus: (DiningReservation, ReservationStatus) -> Unit = { _, _ -> }
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0 = KDS, 1 = Daily Menu, 2 = Inventory, 3 = Payouts & Profit
    var selectedStation by remember { mutableStateOf<KitchenStation?>(null) }
    var showIntakeDialog by remember { mutableStateOf(false) }
    var showPublishDishDialog by remember { mutableStateOf(false) }
    var editingDish by remember { mutableStateOf<DailyMenuItem?>(null) }
    var deletingDish by remember { mutableStateOf<DailyMenuItem?>(null) }
    var showAddSkuDialog by remember { mutableStateOf(false) }
    var showStoryPreOrderDialog by remember { mutableStateOf(false) }
    var showCreateSubscriptionDialog by remember { mutableStateOf(false) }
    var kotOrder by remember { mutableStateOf<KitchenOrder?>(null) }
    var rejectTargetOrder by remember { mutableStateOf<KitchenOrder?>(null) }
    var alertConfigItem by remember { mutableStateOf<InventoryItem?>(null) }
    var showBankDetailsDialog by remember { mutableStateOf(false) }
    var previewSettlement by remember { mutableStateOf<PayoutSettlement?>(null) }
    var previewOrderInvoice by remember { mutableStateOf<KitchenOrder?>(null) }

    // Real-time 1s KDS ticker
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeKdsOrders = remember(orders, selectedStation) {
        orders.filter {
            it.statusEnum in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY) &&
                (selectedStation == null || it.stationEnum == selectedStation)
        }.sortedWith(
            compareByDescending<KitchenOrder> { it.priorityEnum == OrderPriority.RUSH }
                .thenBy { it.statusEnum.stepIndex }
        )
    }

    val lowStockCount = remember(inventory) { inventory.count { it.isLowStock || it.isOutOfStock } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PortalVisualHeaderBanner(
                imageRes = R.drawable.img_indian_chef_kitchen_banner_1796566394045,
                badge = "CHEF PARTNER STUDIO • ${activeKdsOrders.size} LIVE KDS",
                title = kitchens.firstOrNull()?.name?.ifBlank { "ApniRasoi Home Chef KDS" } ?: "ApniRasoi Home Chef KDS",
                subtitle = "${menuItems.size} menu dishes • Flat 5% fee • Live KPT & JIT rider dispatch",
                accent = HerbEmerald,
                contentDescription = "Sunlit Indian home chef kitchen banner",
                modifier = Modifier.testTag("chef_portal_hero_banner")
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, EmberSaffron.copy(alpha = 0.35f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    val segColors = SegmentedButtonDefaults.colors(
                        activeContainerColor = EmberSaffron.copy(alpha = 0.16f),
                        activeContentColor = EmberSaffron,
                        activeBorderColor = EmberSaffron.copy(alpha = 0.65f),
                        inactiveContainerColor = Color.Transparent,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 4),
                        colors = segColors,
                        modifier = Modifier.testTag("chef_tab_kds")
                    ) {
                        Text("KDS (${activeKdsOrders.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 4),
                        colors = segColors,
                        modifier = Modifier.testTag("chef_tab_menu")
                    ) {
                        Text("Menu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 4),
                        colors = segColors,
                        modifier = Modifier.testTag("chef_tab_inventory")
                    ) {
                        Text(if (lowStockCount > 0) "Stock (!$lowStockCount)" else "Stock", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        shape = SegmentedButtonDefaults.itemShape(3, 4),
                        colors = segColors,
                        modifier = Modifier.testTag("chef_tab_payouts")
                    ) {
                        Text("Payouts", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (selectedTab) {
            // 0. REAL-TIME KITCHEN DISPLAY SCREEN (KDS)
            0 -> {
                if (lowStockAlerts.isNotEmpty()) {
                    item {
                        LowStockAlertStripBanner(
                            alerts = lowStockAlerts,
                            autoAlertsEnabled = autoStockAlertsEnabled,
                            onOpenAlertCenter = onOpenAlertCenter,
                            onQuickRestockTop = onRestockToPar
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Live Kitchen Display", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${orders.count { it.statusEnum == OrderStatus.CONFIRMED }} New • ${orders.count { it.statusEnum == OrderStatus.PREPARING }} Firing • ${orders.count { it.statusEnum == OrderStatus.READY }} Ready",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showIntakeDialog = true },
                            modifier = Modifier.testTag("kds_ingest_order_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Intake")
                        }
                    }
                }

                // Station Filter Row
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedStation == null,
                                onClick = { selectedStation = null },
                                label = { Text("All Stations") }
                            )
                        }
                        items(KitchenStation.entries) { station ->
                            FilterChip(
                                selected = selectedStation == station,
                                onClick = { selectedStation = if (selectedStation == station) null else station },
                                label = { Text(station.label) }
                            )
                        }
                    }
                }

                if (activeKdsOrders.isEmpty()) {
                    item {
                        EmptyWorkspaceCard(
                            icon = Icons.Filled.Restaurant,
                            title = "Pass Rail Clear",
                            subtitle = "Ingest an incoming partner order (Uber Eats, DoorDash, Grubhub), place an order from Customer view, or load the starter cloud kitchen ecosystem.",
                            primaryActionLabel = "Ingest Live Ticket",
                            onPrimaryAction = { showIntakeDialog = true },
                            showBootstrapAction = kitchens.isEmpty(),
                            onBootstrapWorkspace = onBootstrapWorkspace,
                            isBusy = isBusy
                        )
                    }
                } else {
                    items(activeKdsOrders, key = { it.id }) { order ->
                        val kptPlan = remember(order.id, order.status, orders.size) {
                            HyperlocalMarketplaceEngine.computeKptAndJitPlan(order, orders)
                        }
                        KdsTicketCard(
                            order = order,
                            kptPlan = kptPlan,
                            nowMillis = nowMillis,
                            onAdvance = { nextStatus -> onAdvanceOrder(order, nextStatus) },
                            onReject = { rejectTargetOrder = order },
                            onPreviewKot = { kotOrder = order }
                        )
                    }
                }
            }

            // 1. CHEF DAILY MENU PUBLISHER
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Daily Menu Publisher", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${menuItems.count { it.inStock }} In Stock • ${menuItems.count { !it.inStock }} Sold Out",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingDish = null
                                showPublishDishDialog = true
                            },
                            enabled = kitchens.isNotEmpty(),
                            modifier = Modifier.testTag("publish_dish_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Post Dish")
                        }
                    }
                }

                // Phase 2A: Flexible Commission Model, Pre-Order Cutoff Engine, Chef Story & Meal Subscriptions
                if (kitchens.isNotEmpty()) {
                    val primaryKitchen = kitchens.first()
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Partner Studio • ${primaryKitchen.name}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Beat 18–30% aggregator cuts with flat subscription or low flex fees",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = primaryKitchen.pricingModelEnum.badge,
                                        accent = HerbEmerald
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Pre-Order Cutoff: ${primaryKitchen.preOrderCutoff}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Kitchen Cam: ${primaryKitchen.kitchenCamCaption}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (primaryKitchen.organisationName.isNotBlank() || primaryKitchen.gstNumber.isNotBlank()) {
                                            Text(
                                                text = listOfNotNull(
                                                    primaryKitchen.organisationName.takeIf { it.isNotBlank() }?.let { "Org: $it" },
                                                    primaryKitchen.gstNumber.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontFamily = MonoFontFamily,
                                                color = HerbEmerald
                                            )
                                        }
                                        if (primaryKitchen.contactEmail.isNotBlank() || primaryKitchen.contactPhone.isNotBlank()) {
                                            Text(
                                                text = listOfNotNull(
                                                    primaryKitchen.contactPhone.takeIf { it.isNotBlank() },
                                                    primaryKitchen.contactEmail.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (primaryKitchen.address.isNotBlank()) {
                                            Text(
                                                text = "Address: ${primaryKitchen.address}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (primaryKitchen.story.isNotBlank()) {
                                            Text(
                                                text = "Profile: ${primaryKitchen.story}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CobaltDispatch
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showStoryPreOrderDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("chef_edit_story_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Story & Plan", maxLines = 1)
                                    }
                                    Button(
                                        onClick = { showCreateSubscriptionDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("chef_new_subscription_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Tiffin Plan", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SponsoredAdBiddingCard(
                            kitchen = primaryKitchen,
                            isBusy = isBusy,
                            onSaveSponsoredAd = onSaveSponsoredAd
                        )
                    }

                    if (reservations.isNotEmpty()) {
                        item {
                            ChefDiningReservationsCard(
                                reservations = reservations,
                                isBusy = isBusy,
                                onUpdateStatus = onUpdateReservationStatus
                            )
                        }
                    }

                    item {
                        ChefCustomerReviewsCard(
                            kitchen = primaryKitchen,
                            reviews = kitchenReviews
                        )
                    }

                    if (subscriptions.isNotEmpty()) {
                        item {
                            Text(
                                text = "Active Recurring Tiffin Subscriptions (${subscriptions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        items(subscriptions, key = { "chef_sub_${it.id}" }) { plan ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(text = plan.cadenceEnum.shortLabel.uppercase(), accent = HerbEmerald)
                                            DietaryBadge(plan.dietaryEnum)
                                        }
                                        Text(plan.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${plan.kitchenName} • ${plan.deliveryWindow} • ${plan.activeSubscribers} active subscribers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatCurrency(plan.priceCents),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = EmberSaffron
                                    )
                                }
                            }
                        }
                    }
                }

                if (menuItems.isEmpty()) {
                    item {
                        EmptyWorkspaceCard(
                            icon = Icons.Filled.RestaurantMenu,
                            title = "No Daily Menu Published",
                            subtitle = if (kitchens.isEmpty()) "Initialize the starter workspace or register a kitchen in Admin first, then publish rotating daily dishes."
                            else "Publish your first daily dish with pricing, dietary tags, spice levels, and live stock availability.",
                            primaryActionLabel = if (kitchens.isEmpty()) "Initialize Starter Ecosystem" else "Publish First Dish",
                            onPrimaryAction = {
                                if (kitchens.isEmpty()) onBootstrapWorkspace() else showPublishDishDialog = true
                            },
                            isBusy = isBusy
                        )
                    }
                } else {
                    items(menuItems, key = { it.id }) { item ->
                        ChefMenuItemCard(
                            item = item,
                            onEdit = {
                                editingDish = item
                                showPublishDishDialog = true
                            },
                            onToggleStock = { onToggleDishStock(item) },
                            onToggleSpecial = { onToggleDishSpecial(item) },
                            onDelete = { deletingDish = item }
                        )
                    }
                }
            }

            // 2. PANTRY INVENTORY TRACKER & AUTOMATED INGREDIENT ALERTS
            2 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dish Ingredients & Stock", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "$lowStockCount Low/Critical SKUs out of ${inventory.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = if (lowStockCount > 0) ChiliCrimson else HerbEmerald
                            )
                        }
                        Button(
                            onClick = { showAddSkuDialog = true },
                            modifier = Modifier.testTag("add_inventory_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add SKU")
                        }
                    }
                }

                // Automated Notification Engine Status Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (autoStockAlertsEnabled) HerbEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                        )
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
                                        imageVector = if (autoStockAlertsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                        contentDescription = "Automated stock notifications",
                                        tint = if (autoStockAlertsEnabled) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column {
                                        Text(
                                            text = "Auto Low-Stock Alerts",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Auto-notifies on threshold breach & order recipe usage",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = autoStockAlertsEnabled,
                                    onCheckedChange = onToggleAutoStockAlerts,
                                    modifier = Modifier.testTag("inventory_auto_alerts_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onOpenAlertCenter,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("inventory_open_alert_center_button")
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Alert Center (${lowStockAlerts.size})", maxLines = 1)
                                }
                                if (!hasOsNotificationPermission) {
                                    Button(
                                        onClick = onRequestNotificationPermission,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("inventory_enable_push_button")
                                    ) {
                                        Text("Enable Push", maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onSendTestAlert,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("inventory_test_alert_button")
                                    ) {
                                        Text("Test Alert", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                if (lowStockAlerts.isNotEmpty()) {
                    item {
                        LowStockAlertStripBanner(
                            alerts = lowStockAlerts,
                            autoAlertsEnabled = autoStockAlertsEnabled,
                            onOpenAlertCenter = onOpenAlertCenter,
                            onQuickRestockTop = onRestockToPar
                        )
                    }
                }

                if (inventory.isEmpty()) {
                    item {
                        EmptyWorkspaceCard(
                            icon = Icons.Filled.Inventory2,
                            title = "No Inventory SKUs Tracked",
                            subtitle = "Track dish ingredients against par levels with automated low-stock notifications.",
                            primaryActionLabel = "Add First SKU",
                            onPrimaryAction = { showAddSkuDialog = true },
                            showBootstrapAction = kitchens.isEmpty(),
                            onBootstrapWorkspace = onBootstrapWorkspace,
                            isBusy = isBusy
                        )
                    }
                } else {
                    items(inventory, key = { it.id }) { item ->
                        val affectedDishes = remember(item, menuItems) {
                            IngredientStockAlertEngine.resolveAffectedDishes(item, menuItems).first
                        }
                        InventorySkuCard(
                            item = item,
                            affectedDishes = affectedDishes,
                            onDecrement = { onAdjustInventory(item, -1.0) },
                            onIncrement = { onAdjustInventory(item, 1.0) },
                            onRestockPar = { onRestockToPar(item) },
                            onConfigureAlerts = { alertConfigItem = item },
                            onDelete = { onDeleteInventory(item) }
                        )
                    }
                }
            }

            // 3. WEEKLY PAYOUTS, SETTLEMENT LEDGER, GST INVOICES & OUTLET PROFIT
            3 -> {
                partnerPayoutsLedgerItems(
                    kitchens = kitchens,
                    orders = orders,
                    settlements = settlements,
                    userProfile = userProfile,
                    isBusy = isBusy,
                    onOpenBankDetailsDialog = { showBankDetailsDialog = true },
                    onGenerateWeeklySettlement = onGenerateWeeklySettlement,
                    onOpenSettlementPdf = { previewSettlement = it },
                    onOpenOrderGstInvoice = { previewOrderInvoice = it }
                )
                chefProfitLedgerItems(
                    orders = orders,
                    isBusy = isBusy,
                    onIngestSample = { showIntakeDialog = true },
                    onBootstrapWorkspace = onBootstrapWorkspace
                )
            }
        }
    }

    if (showIntakeDialog) {
        IngestPartnerOrderDialog(
            kitchens = kitchens,
            isBusy = isBusy,
            onDismiss = { showIntakeDialog = false },
            onSubmit = { kitchen, channel, customer, summary, qty, totalCents, station, priority, notes ->
                onIngestPartnerOrder(kitchen, channel, customer, summary, qty, totalCents, station, priority, notes)
                showIntakeDialog = false
            }
        )
    }

    if (showPublishDishDialog && kitchens.isNotEmpty()) {
        ChefDishEditorDialog(
            kitchens = kitchens,
            editingItem = editingDish,
            isBusy = isBusy,
            onDismiss = {
                showPublishDishDialog = false
                editingDish = null
            },
            onSubmit = { payload ->
                val target = editingDish
                if (target == null) {
                    onPublishMenuItem(payload)
                } else {
                    onUpdateMenuItem(target, payload)
                }
                showPublishDishDialog = false
                editingDish = null
            }
        )
    }

    deletingDish?.let { targetDish ->
        DeleteDishConfirmDialog(
            dish = targetDish,
            isBusy = isBusy,
            onDismiss = { deletingDish = null },
            onConfirmDelete = {
                onDeleteMenuItem(targetDish)
                deletingDish = null
            }
        )
    }

    if (showAddSkuDialog) {
        AddInventorySkuDialog(
            menuItems = menuItems,
            isBusy = isBusy,
            onDismiss = { showAddSkuDialog = false },
            onSubmit = { sku, name, cat, unit, qty, par, reorder, cost, supplier, linkedDishes, alertsOn ->
                onAddInventory(sku, name, cat, unit, qty, par, reorder, cost, supplier, linkedDishes, alertsOn)
                showAddSkuDialog = false
            }
        )
    }

    alertConfigItem?.let { targetItem ->
        EditIngredientAlertConfigDialog(
            item = targetItem,
            menuItems = menuItems,
            isBusy = isBusy,
            onDismiss = { alertConfigItem = null },
            onSave = { newThreshold, linkedDishes, alertsOn ->
                onUpdateInventoryAlertConfig(targetItem, newThreshold, linkedDishes, alertsOn)
                alertConfigItem = null
            }
        )
    }

    if (showStoryPreOrderDialog && kitchens.isNotEmpty()) {
        ChefStoryAndPreOrderDialog(
            kitchens = kitchens,
            isBusy = isBusy,
            onDismiss = { showStoryPreOrderDialog = false },
            onSubmit = { k, story, insta, cutoff, pricing, camCaption ->
                onSaveChefStoryAndPreOrder(k, story, insta, cutoff, pricing, camCaption)
                showStoryPreOrderDialog = false
            }
        )
    }

    if (showCreateSubscriptionDialog && kitchens.isNotEmpty()) {
        CreateSubscriptionPlanDialog(
            kitchens = kitchens,
            isBusy = isBusy,
            onDismiss = { showCreateSubscriptionDialog = false },
            onSubmit = { k, title, cadence, mealType, priceCents, window, dietary ->
                onCreateSubscriptionPlan(k, title, cadence, mealType, priceCents, window, dietary)
                showCreateSubscriptionDialog = false
            }
        )
    }

    kotOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { kotOrder = null },
            title = { Text("KOT • ${order.orderNumber}", fontFamily = MonoFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("KITCHEN: ${order.kitchenName}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall)
                    Text("STATION: ${order.stationEnum.label} | ${order.channelEnum.label}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall)
                    Text("PRIORITY: ${order.priorityEnum.label} | SLA: ${order.targetPrepMinutes}m", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text(order.itemsSummary, style = MaterialTheme.typography.titleSmall, fontFamily = MonoFontFamily)
                    if (order.cookingInstructions.isNotBlank()) {
                        Text("NOTE: ${order.cookingInstructions}", color = BrassAmber, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                    }
                    HorizontalDivider()
                    Text("CUSTOMER: ${order.customerName}", style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                    Text("HANDOFF OTP: ${order.deliveryOtp}", style = MaterialTheme.typography.titleSmall, fontFamily = MonoFontFamily, color = EmberSaffron)
                }
            },
            confirmButton = {
                Button(onClick = { kotOrder = null }) { Text("Done") }
            }
        )
    }

    if (showBankDetailsDialog) {
        PartnerBankDetailsDialog(
            initialAccountMask = userProfile?.bankAccountMask.orEmpty(),
            initialIfsc = userProfile?.ifscCode.orEmpty(),
            initialUpi = userProfile?.upiId.orEmpty(),
            onDismiss = { showBankDetailsDialog = false },
            onSave = { rawAccount, ifsc, upi ->
                onSaveBankDetails(rawAccount, ifsc, upi)
                showBankDetailsDialog = false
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

    previewOrderInvoice?.let { order ->
        CustomerGstInvoiceDialog(
            order = order,
            kitchen = kitchens.firstOrNull { it.id == order.kitchenId },
            onDismiss = { previewOrderInvoice = null },
            onFeedback = onFeedback
        )
    }

    rejectTargetOrder?.let { target ->
        KdsRejectOrderDialog(
            order = target,
            onDismiss = { rejectTargetOrder = null },
            onConfirmReject = { reason ->
                onRejectOrder(target, reason)
                rejectTargetOrder = null
            }
        )
    }
}

@Composable
private fun KdsTicketCard(
    order: KitchenOrder,
    kptPlan: KptAndJitPlan,
    nowMillis: Long,
    onAdvance: (OrderStatus) -> Unit,
    onReject: () -> Unit,
    onPreviewKot: () -> Unit
) {
    val (timerText, elapsedMins) = formatElapsedTimer(order.createdAt?.toDate()?.time, nowMillis)
    val slaColor = when {
        elapsedMins >= order.targetPrepMinutes -> ChiliCrimson
        elapsedMins >= (order.targetPrepMinutes * 0.7).toLong() -> BrassAmber
        else -> HerbEmerald
    }
    val status = order.statusEnum

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (order.priorityEnum == OrderPriority.RUSH) 1.5.dp else 1.dp,
            color = if (order.priorityEnum == OrderPriority.RUSH) EmberSaffron else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = MonoFontFamily
                    )
                    StatusPill(text = order.stationEnum.label.uppercase(), accent = CobaltDispatch)
                    if (order.priorityEnum == OrderPriority.RUSH) {
                        StatusPill(text = "RUSH", accent = ChiliCrimson)
                    }
                }
                Surface(
                    color = slaColor.copy(alpha = 0.16f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, slaColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "$timerText / ${order.targetPrepMinutes}m",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = slaColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.kitchenName} • ${order.packagingEnum.shortLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HerbEmerald
                )
                StatusPill(
                    text = "NET +${formatCurrency(order.outletNetProfitCents)}",
                    accent = if (order.outletNetProfitCents >= 0L) HerbEmerald else ChiliCrimson
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = order.itemsSummary,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.cookingInstructions.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = order.cookingInstructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrassAmber
                            )
                        }
                    }
                }
            }

            // ML KPT & Just-in-Time Rider Dispatch Telemetry Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CobaltDispatch.copy(alpha = 0.09f),
                border = BorderStroke(0.9.dp, CobaltDispatch.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KPT ${kptPlan.predictedKptMinutes}m • JIT Dispatch ${if (kptPlan.isReadyForJitDispatch) "NOW" else "in ${kptPlan.jitDispatchWaitMinutes}m"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = CobaltDispatch
                    )
                    Text(
                        text = "${kptPlan.bipartiteMatchScore}% Match",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = HerbEmerald
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPreviewKot,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Print, contentDescription = "Preview KOT", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("KOT")
                }

                when (status) {
                    OrderStatus.CONFIRMED -> {
                        OutlinedButton(
                            onClick = onReject,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("kds_reject_${order.id}")
                        ) {
                            Text("Reject", color = ChiliCrimson, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onAdvance(OrderStatus.PREPARING) },
                            modifier = Modifier.weight(1f).testTag("kds_start_${order.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron)
                        ) {
                            Text("Accept & Fire", maxLines = 1)
                        }
                    }
                    OrderStatus.PREPARING -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.READY) },
                            modifier = Modifier.weight(1f).testTag("kds_ready_${order.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald)
                        ) {
                            Text("Mark Ready for Pickup")
                        }
                    }
                    OrderStatus.READY -> {
                        Surface(
                            color = HerbEmerald.copy(alpha = 0.14f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Awaiting Rider Pickup • OTP ${order.deliveryOtp}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = MonoFontFamily,
                                color = HerbEmerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
private fun ChefMenuItemCard(
    item: DailyMenuItem,
    onEdit: () -> Unit,
    onToggleStock: () -> Unit,
    onToggleSpecial: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chef_menu_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (item.inStock) BrassAmber.copy(alpha = 0.42f) else ChiliCrimson.copy(alpha = 0.35f)
        ),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FramedDishPhoto(
                    dish = item,
                    modifier = Modifier.size(84.dp),
                    shape = RoundedCornerShape(14.dp),
                    borderColor = if (item.inStock) BrassAmber.copy(alpha = 0.65f) else ChiliCrimson.copy(alpha = 0.45f),
                    borderWidth = 1.5.dp,
                    shadowElevation = 2.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DietaryBadge(item.dietaryEnum)
                        Text(
                            text = item.mealSlotEnum.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        if (item.photoData.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = HerbEmerald.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, HerbEmerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "PHOTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = HerbEmerald,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${formatCurrency(item.effectivePriceCents)} • ${item.portionSize} • Qty ${item.stockQty}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = EmberSaffron,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(
                        checked = item.inStock,
                        onCheckedChange = { onToggleStock() },
                        modifier = Modifier.testTag("toggle_stock_${item.id}")
                    )
                    Text(
                        text = if (item.inStock) "IN STOCK" else "SOLD OUT",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.inStock) HerbEmerald else ChiliCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    border = BorderStroke(1.2.dp, EmberSaffron.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("edit_dish_${item.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Modify dish", tint = EmberSaffron, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Modify", color = EmberSaffron, maxLines = 1)
                }
                FilterChip(
                    selected = item.todaysSpecial,
                    onClick = onToggleSpecial,
                    leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(14.dp)) },
                    label = { Text(if (item.todaysSpecial) "Special" else "Feature", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ChiliCrimson.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.35f))
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_dish_${item.id}")
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete dish",
                            tint = ChiliCrimson
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InventorySkuCard(
    item: InventoryItem,
    affectedDishes: List<String>,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRestockPar: () -> Unit,
    onConfigureAlerts: () -> Unit,
    onDelete: () -> Unit
) {
    val barColor = when {
        item.isOutOfStock -> ChiliCrimson
        item.isLowStock -> BrassAmber
        else -> HerbEmerald
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_sku_card_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (item.isLowStock || item.isOutOfStock) barColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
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
                        text = "${item.sku} • ${item.categoryEnum.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Supplier: ${item.supplierName} • ${formatCurrency(item.unitCostCents)}/${item.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = when {
                        item.isOutOfStock -> "OUT"
                        item.isLowStock -> "LOW"
                        else -> "OK"
                    },
                    accent = barColor
                )
            }

            // Threshold & Alert Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (item.alertsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (item.alertsEnabled) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (item.alertsEnabled) {
                            "Auto-alert at <= ${String.format("%.1f", item.reorderThreshold)} ${item.unit}"
                        } else {
                            "Auto-alert muted"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = if (item.alertsEnabled) MaterialTheme.colorScheme.onSurfaceVariant else ChiliCrimson
                    )
                }
                TextButton(
                    onClick = onConfigureAlerts,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("configure_alert_${item.id}")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = "Configure alert threshold", modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Alert Rule", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (affectedDishes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    affectedDishes.take(3).forEach { dishName ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmberSaffron.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.RestaurantMenu,
                                    contentDescription = null,
                                    tint = EmberSaffron,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = dishName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { item.stockRatio },
                modifier = Modifier.fillMaxWidth().height(7.dp),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${String.format("%.1f", item.quantity)} / ${String.format("%.1f", item.parLevel)} ${item.unit}",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = MonoFontFamily,
                    color = barColor
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.testTag("decrement_stock_${item.id}")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease stock")
                    }
                    IconButton(
                        onClick = onIncrement,
                        modifier = Modifier.testTag("increment_stock_${item.id}")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase stock")
                    }
                    OutlinedButton(
                        onClick = onRestockPar,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("restock_par_${item.id}")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Par")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete SKU", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun IngestPartnerOrderDialog(
    kitchens: List<KitchenPartner>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (KitchenPartner?, OrderChannel, String, String, Int, Int, KitchenStation, OrderPriority, String) -> Unit
) {
    var selectedKitchen by remember { mutableStateOf(kitchens.firstOrNull()) }
    var channel by remember { mutableStateOf(OrderChannel.UBER_EATS) }
    var customer by remember { mutableStateOf("Samir Kulkarni") }
    var items by remember { mutableStateOf("2x Gochujang Crispy Bowl, 1x Miso Slaw") }
    var totalDollars by remember { mutableStateOf("299") }
    var station by remember { mutableStateOf(KitchenStation.WOK) }
    var priority by remember { mutableStateOf(OrderPriority.RUSH) }
    var notes by remember { mutableStateOf("Pack in steel tiffin, zero onion/garlic") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ingest Partner Order") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Order Source", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OrderChannel.entries) { ch ->
                        FilterChip(selected = channel == ch, onClick = { channel = ch }, label = { Text(ch.label) })
                    }
                }
                Text("Station & Priority", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KitchenStation.entries) { st ->
                        FilterChip(selected = station == st, onClick = { station = st }, label = { Text(st.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrderPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = items, onValueChange = { items = it }, label = { Text("Order Items") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = totalDollars, onValueChange = { totalDollars = it }, label = { Text("Order Total (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Kitchen Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && items.isNotBlank(),
                onClick = {
                    val paise = ((totalDollars.toDoubleOrNull() ?: 249.0) * 100.0).toInt().coerceIn(100, 1000000)
                    onSubmit(selectedKitchen, channel, customer, items, 2, paise, station, priority, notes)
                }
            ) {
                Text("Send to KDS")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}



@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddInventorySkuDialog(
    menuItems: List<DailyMenuItem>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, InventoryCategory, String, Double, Double, Double, Int, String, String, Boolean) -> Unit
) {
    var sku by remember { mutableStateOf("ING-NEW-01") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(InventoryCategory.PRODUCE) }
    var unit by remember { mutableStateOf("kg") }
    var qty by remember { mutableStateOf("10") }
    var par by remember { mutableStateOf("20") }
    var reorder by remember { mutableStateOf("5") }
    var costRupees by remember { mutableStateOf("180") }
    var supplier by remember { mutableStateOf("Pune APMC Fresh Wholesale") }
    var selectedDishNames by remember { mutableStateOf<Set<String>>(emptySet()) }
    var customDishes by remember { mutableStateOf("") }
    var alertsEnabled by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Dish Ingredient SKU") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ingredient / Packaging Name") }, placeholder = { Text("e.g., Fresh Malai Paneer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(InventoryCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("On Hand") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = par, onValueChange = { par = it }, label = { Text("Par Level") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reorder, onValueChange = { reorder = it }, label = { Text("Alert At <= ") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = costRupees, onValueChange = { costRupees = it }, label = { Text("Unit Cost (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Supplier") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto Low-Stock Alert", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Switch(checked = alertsEnabled, onCheckedChange = { alertsEnabled = it })
                }

                if (menuItems.isNotEmpty()) {
                    Text("Link Specific Dishes (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        menuItems.take(8).forEach { dish ->
                            val picked = dish.name in selectedDishNames
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedDishNames = if (picked) selectedDishNames - dish.name else selectedDishNames + dish.name
                                },
                                label = { Text(dish.name, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customDishes,
                    onValueChange = { customDishes = it },
                    label = { Text("Other Linked Dishes (Comma-separated)") },
                    placeholder = { Text("e.g., Paneer Tikka, Dal Tadka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && name.isNotBlank() && sku.isNotBlank(),
                onClick = {
                    val costPaise = ((costRupees.toDoubleOrNull() ?: 150.0) * 100.0).toInt().coerceIn(0, 1000000)
                    val linked = (selectedDishNames + customDishes.split(",").map { it.trim() })
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .joinToString(", ")
                    onSubmit(
                        sku, name, category, unit,
                        qty.toDoubleOrNull() ?: 10.0,
                        par.toDoubleOrNull() ?: 20.0,
                        reorder.toDoubleOrNull() ?: 5.0,
                        costPaise, supplier, linked, alertsEnabled
                    )
                }
            ) { Text("Save SKU") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChefStoryAndPreOrderDialog(
    kitchens: List<KitchenPartner>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        kitchen: KitchenPartner,
        story: String,
        instagramHandle: String,
        preOrderCutoff: String,
        pricingModel: PartnerPricingModel,
        kitchenCamCaption: String
    ) -> Unit
) {
    var selectedKitchen by remember { mutableStateOf(kitchens.first()) }
    var story by remember(selectedKitchen.id) { mutableStateOf(selectedKitchen.story) }
    var insta by remember(selectedKitchen.id) { mutableStateOf(selectedKitchen.instagramHandle) }
    var cutoff by remember(selectedKitchen.id) { mutableStateOf(selectedKitchen.preOrderCutoff) }
    var pricing by remember(selectedKitchen.id) { mutableStateOf(selectedKitchen.pricingModelEnum) }
    var camCaption by remember(selectedKitchen.id) { mutableStateOf(selectedKitchen.kitchenCamCaption) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chef Story, Pre-Order & Plan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (kitchens.size > 1) {
                    Text("Select Kitchen", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(kitchens, key = { it.id }) { k ->
                            FilterChip(
                                selected = selectedKitchen.id == k.id,
                                onClick = { selectedKitchen = k },
                                label = { Text(k.name) }
                            )
                        }
                    }
                }
                Text("Low & Flexible Commission Plan", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PartnerPricingModel.entries.forEach { model ->
                        FilterChip(
                            selected = pricing == model,
                            onClick = { pricing = model },
                            label = { Text(model.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = cutoff,
                    onValueChange = { cutoff = it },
                    label = { Text("Pre-Order Cutoff (e.g. Order by 9 AM for 1 PM Lunch)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = insta,
                    onValueChange = { insta = it },
                    label = { Text("Instagram / Social Handle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = camCaption,
                    onValueChange = { camCaption = it },
                    label = { Text("Kitchen Cam Live Prep Caption") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = story,
                    onValueChange = { story = it },
                    label = { Text("Authentic Chef Story & Family Recipe Origin") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && cutoff.isNotBlank(),
                onClick = {
                    onSubmit(selectedKitchen, story, insta, cutoff, pricing, camCaption)
                }
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateSubscriptionPlanDialog(
    kitchens: List<KitchenPartner>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        kitchen: KitchenPartner,
        title: String,
        cadence: SubscriptionCadence,
        mealType: String,
        priceCents: Int,
        deliveryWindow: String,
        dietaryTag: DietaryTag
    ) -> Unit
) {
    var selectedKitchen by remember { mutableStateOf(kitchens.first()) }
    var title by remember { mutableStateOf("Homestyle Steel Tiffin Lunch Pass") }
    var cadence by remember { mutableStateOf(SubscriptionCadence.MONTHLY) }
    var mealType by remember { mutableStateOf("4 Phulka, Seasonal Sabzi, Dal Tadka, Jeera Rice") }
    var priceRupees by remember { mutableStateOf("3299") }
    var deliveryWindow by remember { mutableStateOf("12:45 PM – 1:15 PM (Mon–Sat)") }
    var dietary by remember { mutableStateOf(DietaryTag.PURE_VEG) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Meal Subscription Plan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (kitchens.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(kitchens, key = { it.id }) { k ->
                            FilterChip(
                                selected = selectedKitchen.id == k.id,
                                onClick = { selectedKitchen = k },
                                label = { Text(k.name) }
                            )
                        }
                    }
                }
                Text("Billing Cadence", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionCadence.entries.forEach { cad ->
                        FilterChip(
                            selected = cadence == cad,
                            onClick = {
                                cadence = cad
                                priceRupees = if (cad == SubscriptionCadence.WEEKLY) "899" else "3299"
                            },
                            label = { Text(cad.label) }
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Plan Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mealType, onValueChange = { mealType = it }, label = { Text("What's Inside Each Tiffin") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceRupees, onValueChange = { priceRupees = it }, label = { Text("Plan Price (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = deliveryWindow, onValueChange = { deliveryWindow = it }, label = { Text("Delivery Slot") }, singleLine = true, modifier = Modifier.weight(1.4f))
                }
                Text("Dietary Seal", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DietaryTag.entries) { tag ->
                        FilterChip(selected = dietary == tag, onClick = { dietary = tag }, label = { Text(tag.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && title.isNotBlank(),
                onClick = {
                    val paise = ((priceRupees.toDoubleOrNull() ?: 3299.0) * 100.0).toInt().coerceIn(10000, 5000000)
                    onSubmit(selectedKitchen, title, cadence, mealType, paise, deliveryWindow, dietary)
                }
            ) {
                Text("Publish Plan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
