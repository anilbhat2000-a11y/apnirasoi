package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.IndianToranDivider
import com.example.data.KitchenOrder
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.maps.OrderLiveTrackingMapCard
import com.google.android.gms.maps.model.LatLng
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TrackingStage(
    val stageIndex: Int,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val targetOrderStatus: OrderStatus,
    val icon: ImageVector,
    val accent: Color
) {
    RECEIVED(
        stageIndex = 0,
        title = "Received",
        shortTitle = "Received",
        subtitle = "Order received at ApniRasoi kitchen pass",
        targetOrderStatus = OrderStatus.CONFIRMED,
        icon = Icons.Filled.ReceiptLong,
        accent = BrassAmber
    ),
    PREPARING(
        stageIndex = 1,
        title = "Preparing",
        shortTitle = "Preparing",
        subtitle = "Chef cooking fresh & packing hot steel dabba",
        targetOrderStatus = OrderStatus.PREPARING,
        icon = Icons.Filled.SoupKitchen,
        accent = EmberSaffron
    ),
    OUT_FOR_DELIVERY(
        stageIndex = 2,
        title = "Out for Delivery",
        shortTitle = "On the Way",
        subtitle = "Verified delivery partner en route to your door",
        targetOrderStatus = OrderStatus.OUT_FOR_DELIVERY,
        icon = Icons.Filled.DeliveryDining,
        accent = CobaltDispatch
    ),
    DELIVERED(
        stageIndex = 3,
        title = "Delivered",
        shortTitle = "Delivered",
        subtitle = "Handoff OTP verified & meal delivered hot",
        targetOrderStatus = OrderStatus.DELIVERED,
        icon = Icons.Filled.TaskAlt,
        accent = HerbEmerald
    );

    companion object {
        fun fromOrderStatus(status: OrderStatus): TrackingStage = when (status) {
            OrderStatus.CONFIRMED -> RECEIVED
            OrderStatus.PREPARING, OrderStatus.READY -> PREPARING
            OrderStatus.OUT_FOR_DELIVERY -> OUT_FOR_DELIVERY
            OrderStatus.DELIVERED -> DELIVERED
            OrderStatus.CANCELLED -> RECEIVED
        }
    }
}

@Composable
fun OrderTrackingDashboardScreen(
    orders: List<KitchenOrder>,
    observeOrderById: (String) -> Flow<UiState<KitchenOrder?>>,
    isBusy: Boolean,
    streamingOrderIds: Set<String> = emptySet(),
    onAdvanceOrderStatus: (KitchenOrder, OrderStatus) -> Unit,
    onStepCourierLocation: ((KitchenOrder) -> Unit)? = null,
    onToggleLiveGpsStream: ((KitchenOrder) -> Unit)? = null,
    onPushDeviceGps: ((KitchenOrder, LatLng) -> Unit)? = null,
    onCreateLiveOrder: () -> Unit,
    onRateOrder: ((KitchenOrder) -> Unit)? = null,
    onReportIssue: ((KitchenOrder) -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var selectedStageFilter by remember { mutableStateOf<TrackingStage?>(null) }
    var focusedOrderId by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    // Automatically focus the latest active order (or latest overall order) when list loads/changes
    val resolvedFocusId = remember(orders, focusedOrderId) {
        val currentValid = focusedOrderId?.takeIf { id -> orders.any { it.id == id } }
        currentValid
            ?: orders.firstOrNull { it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED }?.id
            ?: orders.firstOrNull()?.id
    }

    // Dedicated real-time DocumentReference.snapshots() Firestore listener for the focused order
    val focusedOrderFlow = remember(resolvedFocusId) {
        resolvedFocusId?.let { observeOrderById(it) }
    }
    val focusedOrderUiState by if (focusedOrderFlow != null) {
        focusedOrderFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    } else {
        remember { mutableStateOf<UiState<KitchenOrder?>>(UiState.Success(null)) }
    }

    val liveFocusedOrder: KitchenOrder? = when (val state = focusedOrderUiState) {
        is UiState.Success -> state.data ?: orders.firstOrNull { it.id == resolvedFocusId }
        else -> orders.firstOrNull { it.id == resolvedFocusId }
    }

    // Live pipeline stage counts computed from real-time collection snapshot listener
    val receivedCount = remember(orders) { orders.count { it.statusEnum == OrderStatus.CONFIRMED } }
    val preparingCount = remember(orders) {
        orders.count { it.statusEnum == OrderStatus.PREPARING || it.statusEnum == OrderStatus.READY }
    }
    val outForDeliveryCount = remember(orders) { orders.count { it.statusEnum == OrderStatus.OUT_FOR_DELIVERY } }
    val deliveredCount = remember(orders) { orders.count { it.statusEnum == OrderStatus.DELIVERED } }
    val activeOrdersCount = receivedCount + preparingCount + outForDeliveryCount

    val filteredOrders = remember(orders, selectedStageFilter) {
        val filter = selectedStageFilter ?: return@remember orders
        orders.filter { TrackingStage.fromOrderStatus(it.statusEnum) == filter }
    }

    val lastSyncLabel = remember(orders, liveFocusedOrder) {
        val latestTs = liveFocusedOrder?.updatedAt
            ?: orders.mapNotNull { it.updatedAt ?: it.createdAt }.maxByOrNull { it.seconds }
        if (latestTs != null) {
            SimpleDateFormat("h:mm:ss a", Locale.US).format(latestTs.toDate())
        } else {
            "Listening..."
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("order_tracking_dashboard"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Optional Back Header when launched as dedicated full-screen overlay
        if (onBack != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("tracking_dashboard_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Portal"
                            )
                        }
                        Column {
                            Text(
                                text = "Live Order Tracking",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real-time Firestore status sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = onCreateLiveOrder,
                        enabled = !isBusy,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("create_live_order_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Order", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Live Firestore Connection Pulse Banner
        item {
            FirestoreLiveStatusBanner(
                activeOrdersCount = activeOrdersCount,
                totalOrdersCount = orders.size,
                lastSyncLabel = lastSyncLabel,
                showQuickCreate = onBack == null,
                isBusy = isBusy,
                onCreateLiveOrder = onCreateLiveOrder
            )
        }

        // 4-Stage Pipeline KPI Cards (Received -> Preparing -> Out for Delivery -> Delivered)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Order Pipeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedStageFilter != null) {
                        Text(
                            text = "Clear Filter",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { selectedStageFilter = null }
                                .padding(4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PipelineStageKpiTile(
                        stage = TrackingStage.RECEIVED,
                        count = receivedCount,
                        selected = selectedStageFilter == TrackingStage.RECEIVED,
                        onClick = {
                            selectedStageFilter =
                                if (selectedStageFilter == TrackingStage.RECEIVED) null else TrackingStage.RECEIVED
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PipelineStageKpiTile(
                        stage = TrackingStage.PREPARING,
                        count = preparingCount,
                        selected = selectedStageFilter == TrackingStage.PREPARING,
                        onClick = {
                            selectedStageFilter =
                                if (selectedStageFilter == TrackingStage.PREPARING) null else TrackingStage.PREPARING
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PipelineStageKpiTile(
                        stage = TrackingStage.OUT_FOR_DELIVERY,
                        count = outForDeliveryCount,
                        selected = selectedStageFilter == TrackingStage.OUT_FOR_DELIVERY,
                        onClick = {
                            selectedStageFilter =
                                if (selectedStageFilter == TrackingStage.OUT_FOR_DELIVERY) null else TrackingStage.OUT_FOR_DELIVERY
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PipelineStageKpiTile(
                        stage = TrackingStage.DELIVERED,
                        count = deliveredCount,
                        selected = selectedStageFilter == TrackingStage.DELIVERED,
                        onClick = {
                            selectedStageFilter =
                                if (selectedStageFilter == TrackingStage.DELIVERED) null else TrackingStage.DELIVERED
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (focusedOrderUiState is UiState.Error) {
            item {
                ErrorBannerCard(
                    message = (focusedOrderUiState as UiState.Error).message
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Filled.LocalShipping,
                    title = "No Live Orders Yet",
                    subtitle = "Place an order from the menu or create a live tracking order now to watch real-time Firestore updates from Received to Preparing, Out for Delivery, and Delivered.",
                    primaryActionLabel = "Create Live Order",
                    onPrimaryAction = onCreateLiveOrder,
                    isBusy = isBusy
                )
            }
        } else {
            // Spotlight Real-Time Document Listener Card + Live Google Map
            if (liveFocusedOrder != null) {
                item {
                    SpotlightLiveOrderCard(
                        order = liveFocusedOrder,
                        nowMillis = nowMillis,
                        isStreamingGps = streamingOrderIds.contains(liveFocusedOrder.id),
                        onAdvanceStatus = { nextStatus ->
                            onAdvanceOrderStatus(liveFocusedOrder, nextStatus)
                        },
                        onStepCourierLocation = onStepCourierLocation?.let { cb -> { cb(liveFocusedOrder) } },
                        onToggleLiveGpsStream = onToggleLiveGpsStream?.let { cb -> { cb(liveFocusedOrder) } },
                        onPushDeviceGps = onPushDeviceGps?.let { cb -> { latLng -> cb(liveFocusedOrder, latLng) } },
                        onRateOrder = onRateOrder?.let { cb -> { cb(liveFocusedOrder) } },
                        onReportIssue = onReportIssue?.let { cb -> { cb(liveFocusedOrder) } }
                    )
                }
            }

            item {
                IndianToranDivider()
            }

            // Stage Filter Row + All Live Orders Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedStageFilter?.let { "${it.title} Orders (${filteredOrders.size})" }
                                ?: "All Tracked Orders (${filteredOrders.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap any order to inspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedStageFilter == null,
                                onClick = { selectedStageFilter = null },
                                label = { Text("All (${orders.size})") },
                                modifier = Modifier.testTag("track_filter_all")
                            )
                        }
                        items(TrackingStage.entries) { stage ->
                            val count = when (stage) {
                                TrackingStage.RECEIVED -> receivedCount
                                TrackingStage.PREPARING -> preparingCount
                                TrackingStage.OUT_FOR_DELIVERY -> outForDeliveryCount
                                TrackingStage.DELIVERED -> deliveredCount
                            }
                            FilterChip(
                                selected = selectedStageFilter == stage,
                                onClick = {
                                    selectedStageFilter = if (selectedStageFilter == stage) null else stage
                                },
                                label = { Text("${stage.title} ($count)") },
                                modifier = Modifier.testTag("track_filter_${stage.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredOrders.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No orders currently in '${selectedStageFilter?.title ?: "selected"}' stage.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredOrders, key = { it.id }) { order ->
                    TrackedOrderListRow(
                        order = order,
                        isFocused = order.id == liveFocusedOrder?.id,
                        onSelectFocus = { focusedOrderId = order.id },
                        onAdvanceNext = { next -> onAdvanceOrderStatus(order, next) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FirestoreLiveStatusBanner(
    activeOrdersCount: Int,
    totalOrdersCount: Int,
    lastSyncLabel: String,
    showQuickCreate: Boolean,
    isBusy: Boolean,
    onCreateLiveOrder: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "LiveFirestorePulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "DotAlpha"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("firestore_live_status_banner"),
        shape = MaterialTheme.shapes.large,
        color = HerbEmerald.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, HerbEmerald.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(HerbEmerald)
                )
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "LIVE FIRESTORE LISTENER • REAL-TIME SYNC",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = HerbEmerald
                    )
                    Text(
                        text = "$activeOrdersCount Active • $totalOrdersCount Total • Synced $lastSyncLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (showQuickCreate) {
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onCreateLiveOrder,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, HerbEmerald),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("inline_create_live_order_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Live Order", color = HerbEmerald, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PipelineStageKpiTile(
    stage: TrackingStage,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("kpi_stage_${stage.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) stage.accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) stage.accent else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = stage.accent.copy(alpha = 0.15f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = stage.icon,
                        contentDescription = stage.title,
                        tint = stage.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = stage.accent
                )
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpotlightLiveOrderCard(
    order: KitchenOrder,
    nowMillis: Long,
    isStreamingGps: Boolean,
    onAdvanceStatus: (OrderStatus) -> Unit,
    onStepCourierLocation: (() -> Unit)?,
    onToggleLiveGpsStream: (() -> Unit)?,
    onPushDeviceGps: ((LatLng) -> Unit)?,
    onRateOrder: (() -> Unit)?,
    onReportIssue: (() -> Unit)?
) {
    val currentStage = TrackingStage.fromOrderStatus(order.statusEnum)
    val nextStatus = order.statusEnum.nextTrackingStatus()
    val targetProgress = when (currentStage) {
        TrackingStage.RECEIVED -> 0.16f
        TrackingStage.PREPARING -> 0.48f
        TrackingStage.OUT_FOR_DELIVERY -> 0.80f
        TrackingStage.DELIVERED -> 1.0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "SpotlightOrderProgress"
    )
    val isVip = order.deliverySlot.startsWith("VIP Gold") || order.priorityEnum == OrderPriority.RUSH

    val travelMins = (order.riderDistanceKm * 3.5).toInt().coerceIn(5, 22)
    val totalEstMins = order.targetPrepMinutes.toInt() + travelMins
    val elapsedMins = order.createdAt?.let { ts ->
        ((nowMillis - ts.toDate().time) / 60_000L).toInt().coerceAtLeast(0)
    } ?: 0
    val remainingMins = when (currentStage) {
        TrackingStage.RECEIVED -> (totalEstMins - elapsedMins).coerceIn(10, totalEstMins)
        TrackingStage.PREPARING -> (totalEstMins - elapsedMins - 3).coerceIn(6, totalEstMins)
        TrackingStage.OUT_FOR_DELIVERY -> (travelMins / 2 + 2).coerceIn(2, 12)
        TrackingStage.DELIVERED -> 0
    }
    val arrivalText = remember(remainingMins, nowMillis / 60_000L) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(nowMillis + remainingMins * 60_000L))
    }
    val updatedAtText = remember(order.updatedAt, order.createdAt) {
        val ts = order.updatedAt ?: order.createdAt
        if (ts != null) SimpleDateFormat("h:mm:ss a", Locale.US).format(ts.toDate()) else "Just now"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spotlight_order_card_${order.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.6.dp, currentStage.accent.copy(alpha = 0.65f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "LIVE TRACKING • ${order.orderNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = currentStage.accent
                        )
                        if (isVip) {
                            StatusPill(text = "VIP GOLD", accent = BrassAmber)
                        }
                    }
                    Text(
                        text = order.kitchenName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = order.itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(text = currentStage.title, accent = currentStage.accent)
            }

            // Live ETA / Completion Callout
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = currentStage.accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, currentStage.accent.copy(alpha = 0.35f)),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (currentStage == TrackingStage.DELIVERED) Icons.Filled.CheckCircle else Icons.Filled.Timer,
                                contentDescription = null,
                                tint = currentStage.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (currentStage == TrackingStage.DELIVERED) {
                                    "Delivered hot • Completed at $updatedAtText"
                                } else {
                                    "ETA ~$remainingMins mins ($arrivalText) • Synced $updatedAtText"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = currentStage.accent
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = currentStage.accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    Text(
                        text = currentStage.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Live Google Maps Order Tracking Viewport (Firestore-synced courier & route polyline)
            OrderLiveTrackingMapCard(
                order = order,
                isStreamingGps = isStreamingGps,
                onStepCourierLocation = onStepCourierLocation,
                onToggleLiveStream = onToggleLiveGpsStream,
                onPushDeviceGps = onPushDeviceGps,
                mapHeight = 225.dp,
                showRiderGpsControls = true
            )

            // 4-Stage Visual Real-Time Stepper (Received -> Preparing -> Out for Delivery -> Delivered)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackingStage.entries.forEach { stage ->
                    val isCompleted = currentStage.stageIndex > stage.stageIndex ||
                        (currentStage == TrackingStage.DELIVERED && stage == TrackingStage.DELIVERED)
                    val isCurrent = currentStage == stage
                    val canJumpToStage = order.statusEnum != OrderStatus.DELIVERED &&
                        order.statusEnum != OrderStatus.CANCELLED &&
                        stage.targetOrderStatus != order.statusEnum

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isCurrent) stage.accent.copy(alpha = 0.10f) else Color.Transparent
                            )
                            .clickable(enabled = canJumpToStage) {
                                onAdvanceStatus(stage.targetOrderStatus)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("stage_step_${stage.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isCompleted -> HerbEmerald
                                isCurrent -> stage.accent
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = if (isCurrent) 2.dp else 1.dp,
                                color = if (isCompleted || isCurrent) stage.accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Filled.Check else stage.icon,
                                    contentDescription = stage.title,
                                    tint = if (isCompleted || isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stage.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isCurrent || isCompleted) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) stage.accent else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stage.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isCurrent) {
                            StatusPill(text = "CURRENT", accent = stage.accent)
                        } else if (isCompleted) {
                            Text(
                                text = "DONE",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = HerbEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (canJumpToStage) {
                            Text(
                                text = "TAP TO SET",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Primary Next-Stage Action Button (Updates Firestore directly & triggers live listener!)
            if (nextStatus != null) {
                val nextStage = TrackingStage.fromOrderStatus(nextStatus)
                Button(
                    onClick = { onAdvanceStatus(nextStatus) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("advance_order_status_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = nextStage.accent,
                        contentColor = Color.White
                    )
                ) {
                    Icon(nextStage.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Update Status → ${nextStage.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            HorizontalDivider()

            // Address, Rider, OTP & Packaging Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (order.riderName.isNotBlank()) {
                            buildString {
                                append("Courier: ${order.riderName}")
                                if (order.courierVehicle.isNotBlank()) append(" • ${order.courierVehicle}")
                            }
                        } else {
                            "Courier: Awaiting partner dispatch"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (order.courierPhone.isNotBlank()) {
                        Text(
                            text = "Partner Contact: ${order.courierPhone} • ${order.fleetProviderEnum.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Drop: ${order.deliveryAddress}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "OTP: ${order.deliveryOtp}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmberSaffron
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Eco, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = order.packagingEnum.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = HerbEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Text(
                    text = formatCurrency(order.totalCents),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            // Optional Support / Rate actions when embedded in Customer Portal
            if (onReportIssue != null || (onRateOrder != null && order.statusEnum == OrderStatus.DELIVERED && order.foodRating == 0L)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onReportIssue != null) {
                        OutlinedButton(
                            onClick = onReportIssue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("spotlight_report_issue_${order.id}")
                        ) {
                            Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Human Help (<15m)", maxLines = 1)
                        }
                    }
                    if (onRateOrder != null && order.statusEnum == OrderStatus.DELIVERED && order.foodRating == 0L) {
                        Button(
                            onClick = onRateOrder,
                            colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("spotlight_rate_order_${order.id}")
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rate Order", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackedOrderListRow(
    order: KitchenOrder,
    isFocused: Boolean,
    onSelectFocus: () -> Unit,
    onAdvanceNext: (OrderStatus) -> Unit
) {
    val stage = TrackingStage.fromOrderStatus(order.statusEnum)
    val nextStatus = order.statusEnum.nextTrackingStatus()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onSelectFocus)
            .testTag("tracked_order_row_${order.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isFocused) stage.accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isFocused) 1.6.dp else 1.dp,
            color = if (isFocused) stage.accent else MaterialTheme.colorScheme.outlineVariant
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.orderNumber} • ${order.kitchenName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = order.itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(text = stage.title, accent = stage.accent)
            }

            // Compact 4-stage dot progress strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackingStage.entries.forEach { step ->
                    val reached = stage.stageIndex >= step.stageIndex
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (reached) stage.accent else MaterialTheme.colorScheme.outlineVariant)
                        )
                        Text(
                            text = step.shortTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (step == stage) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.customerName} • ${formatCurrency(order.totalCents)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (nextStatus != null) {
                    val nextStage = TrackingStage.fromOrderStatus(nextStatus)
                    Button(
                        onClick = { onAdvanceNext(nextStatus) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = nextStage.accent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("quick_advance_${order.id}")
                    ) {
                        Text(
                            text = "→ ${nextStage.title}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "✓ Completed",
                        style = MaterialTheme.typography.labelMedium,
                        color = HerbEmerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
