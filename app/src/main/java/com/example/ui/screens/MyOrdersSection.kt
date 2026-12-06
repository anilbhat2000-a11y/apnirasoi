package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.IndianToranDivider
import com.example.data.KitchenOrder
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.orderStatusColor
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MyOrdersFilter(val label: String) {
    ALL("All Orders"),
    PAST("Past Orders"),
    ACTIVE("In Progress"),
    RATED("Rated")
}

private fun KitchenOrder.isPastOrder(): Boolean =
    statusEnum == OrderStatus.DELIVERED || statusEnum == OrderStatus.CANCELLED

@Composable
fun MyOrdersSection(
    orderHistoryState: UiState<List<KitchenOrder>>,
    isRefreshing: Boolean,
    lastSyncMillis: Long?,
    onRefreshOrders: () -> Unit,
    onReorderOrder: (KitchenOrder) -> Unit,
    onTrackOrderLive: (KitchenOrder) -> Unit,
    onRateOrder: (KitchenOrder) -> Unit,
    onReportIssue: (KitchenOrder) -> Unit,
    onOpenGstInvoice: (KitchenOrder) -> Unit = {},
    onExploreMenu: () -> Unit,
    onBootstrapWorkspace: () -> Unit,
    isBusy: Boolean,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(MyOrdersFilter.ALL) }

    val allOrders = (orderHistoryState as? UiState.Success)?.data.orEmpty()
    val pastOrdersAll = remember(allOrders) { allOrders.filter { it.isPastOrder() } }
    val activeOrdersAll = remember(allOrders) { allOrders.filterNot { it.isPastOrder() } }
    val ratedOrdersCount = remember(allOrders) { allOrders.count { it.foodRating > 0L } }

    val filteredOrders = remember(allOrders, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        allOrders.filter { order ->
            val matchesFilter = when (selectedFilter) {
                MyOrdersFilter.ALL -> true
                MyOrdersFilter.PAST -> order.isPastOrder()
                MyOrdersFilter.ACTIVE -> !order.isPastOrder()
                MyOrdersFilter.RATED -> order.foodRating > 0L
            }
            val matchesQuery = q.isEmpty() ||
                order.orderNumber.lowercase().contains(q) ||
                order.kitchenName.lowercase().contains(q) ||
                order.itemsSummary.lowercase().contains(q) ||
                order.deliveryAddress.lowercase().contains(q) ||
                order.landmark.lowercase().contains(q) ||
                order.pincode.contains(q)
            matchesFilter && matchesQuery
        }
    }

    val filteredActive = remember(filteredOrders) { filteredOrders.filterNot { it.isPastOrder() } }
    val filteredPast = remember(filteredOrders) { filteredOrders.filter { it.isPastOrder() } }

    val totalSpentCents = remember(allOrders) {
        allOrders.filter { it.statusEnum != OrderStatus.CANCELLED }.sumOf { it.totalCents }
    }
    val totalSavingsCents = remember(allOrders) {
        allOrders.filter { it.statusEnum != OrderStatus.CANCELLED }.sumOf { it.customerSavingsVsAggregatorCents }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("my_orders_scrollable_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Summary Card
            item(key = "my_orders_header") {
                MyOrdersSummaryHeader(
                    pastCount = pastOrdersAll.size,
                    activeCount = activeOrdersAll.size,
                    totalSpentCents = totalSpentCents,
                    totalSavingsCents = totalSavingsCents,
                    isRefreshing = isRefreshing,
                    lastSyncMillis = lastSyncMillis,
                    onRefreshOrders = onRefreshOrders
                )
            }

            // Search + Status Filter Chips
            item(key = "my_orders_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_orders_search_input"),
                        placeholder = { Text(stringResource(R.string.my_orders_search_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search orders") },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear order search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedFilter == MyOrdersFilter.ALL,
                                onClick = { selectedFilter = MyOrdersFilter.ALL },
                                label = { Text("${MyOrdersFilter.ALL.label} (${allOrders.size})") },
                                modifier = Modifier.testTag("my_orders_filter_all")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedFilter == MyOrdersFilter.PAST,
                                onClick = { selectedFilter = MyOrdersFilter.PAST },
                                label = { Text("${MyOrdersFilter.PAST.label} (${pastOrdersAll.size})") },
                                modifier = Modifier.testTag("my_orders_filter_past")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedFilter == MyOrdersFilter.ACTIVE,
                                onClick = { selectedFilter = MyOrdersFilter.ACTIVE },
                                label = { Text("${MyOrdersFilter.ACTIVE.label} (${activeOrdersAll.size})") },
                                modifier = Modifier.testTag("my_orders_filter_active")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedFilter == MyOrdersFilter.RATED,
                                onClick = { selectedFilter = MyOrdersFilter.RATED },
                                label = { Text("${MyOrdersFilter.RATED.label} ($ratedOrdersCount)") },
                                modifier = Modifier.testTag("my_orders_filter_rated")
                            )
                        }
                    }
                }
            }

            when (orderHistoryState) {
                is UiState.Loading -> {
                    item(key = "my_orders_loading") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = stringResource(R.string.my_orders_loading_message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "my_orders_error") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ErrorBannerCard(message = orderHistoryState.message)
                            Button(
                                onClick = onRefreshOrders,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("my_orders_retry_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Retry Firestore Fetch")
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (allOrders.isEmpty()) {
                        item(key = "my_orders_empty") {
                            EmptyWorkspaceCard(
                                icon = Icons.Filled.ReceiptLong,
                                title = stringResource(R.string.my_orders_empty_title),
                                subtitle = stringResource(R.string.my_orders_empty_subtitle),
                                primaryActionLabel = stringResource(R.string.my_orders_explore_menu),
                                onPrimaryAction = onExploreMenu,
                                showBootstrapAction = true,
                                onBootstrapWorkspace = onBootstrapWorkspace,
                                isBusy = isBusy
                            )
                        }
                    } else if (filteredOrders.isEmpty()) {
                        item(key = "my_orders_no_matches") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "No matching orders found",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Try clearing your search or switching the order filter above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedFilter = MyOrdersFilter.ALL
                                        },
                                        modifier = Modifier.testTag("my_orders_clear_filters_button")
                                    ) {
                                        Text("Clear Filters")
                                    }
                                }
                            }
                        }
                    } else {
                        if (selectedFilter == MyOrdersFilter.ALL) {
                            if (filteredPast.isNotEmpty()) {
                                item(key = "section_past_orders") {
                                    OrderSectionLabelRow(
                                        title = "Past Orders",
                                        count = filteredPast.size,
                                        accent = HerbEmerald
                                    )
                                }
                                items(filteredPast, key = { "past_${it.id}" }) { order ->
                                    CustomerPastOrderCard(
                                        order = order,
                                        onReorder = { onReorderOrder(order) },
                                        onTrackLive = { onTrackOrderLive(order) },
                                        onRateOrder = { onRateOrder(order) },
                                        onReportIssue = { onReportIssue(order) },
                                        onOpenGstInvoice = { onOpenGstInvoice(order) }
                                    )
                                }
                            }

                            if (filteredActive.isNotEmpty()) {
                                item(key = "section_active_orders") {
                                    OrderSectionLabelRow(
                                        title = "Active & In Progress",
                                        count = filteredActive.size,
                                        accent = EmberSaffron
                                    )
                                }
                                items(filteredActive, key = { "active_${it.id}" }) { order ->
                                    CustomerPastOrderCard(
                                        order = order,
                                        onReorder = { onReorderOrder(order) },
                                        onTrackLive = { onTrackOrderLive(order) },
                                        onRateOrder = { onRateOrder(order) },
                                        onReportIssue = { onReportIssue(order) },
                                        onOpenGstInvoice = { onOpenGstInvoice(order) }
                                    )
                                }
                            }
                        } else {
                            item(key = "section_filtered_orders") {
                                OrderSectionLabelRow(
                                    title = selectedFilter.label,
                                    count = filteredOrders.size,
                                    accent = if (selectedFilter == MyOrdersFilter.PAST) HerbEmerald else EmberSaffron
                                )
                            }
                            items(filteredOrders, key = { it.id }) { order ->
                                CustomerPastOrderCard(
                                    order = order,
                                    onReorder = { onReorderOrder(order) },
                                    onTrackLive = { onTrackOrderLive(order) },
                                    onRateOrder = { onRateOrder(order) },
                                    onReportIssue = { onReportIssue(order) },
                                    onOpenGstInvoice = { onOpenGstInvoice(order) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyOrdersSummaryHeader(
    pastCount: Int,
    activeCount: Int,
    totalSpentCents: Long,
    totalSavingsCents: Long,
    isRefreshing: Boolean,
    lastSyncMillis: Long?,
    onRefreshOrders: () -> Unit
) {
    val syncTimeLabel = remember(lastSyncMillis) {
        if (lastSyncMillis == null) "Live Firestore Sync"
        else "Synced ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(lastSyncMillis))}"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                EmberSaffron.copy(alpha = 0.14f),
                                BrassAmber.copy(alpha = 0.10f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.my_orders_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = HerbEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$syncTimeLabel • $pastCount past, $activeCount active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onRefreshOrders,
                            enabled = !isRefreshing,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_my_orders_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh orders from Firestore",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrderMetricTile(
                            label = "Past Meals",
                            value = "$pastCount",
                            accent = EmberSaffron,
                            modifier = Modifier.weight(1f)
                        )
                        OrderMetricTile(
                            label = "Total Spent",
                            value = formatCurrency(totalSpentCents),
                            accent = CobaltDispatch,
                            modifier = Modifier.weight(1f)
                        )
                        OrderMetricTile(
                            label = "Saved",
                            value = formatCurrency(totalSavingsCents),
                            accent = HerbEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            IndianToranDivider()
        }
    }
}

@Composable
private fun OrderMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrderSectionLabelRow(
    title: String,
    count: Int,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        StatusPill(text = "$count", accent = accent)
    }
}

@Composable
private fun CustomerPastOrderCard(
    order: KitchenOrder,
    onReorder: () -> Unit,
    onTrackLive: () -> Unit,
    onRateOrder: () -> Unit,
    onReportIssue: () -> Unit,
    onOpenGstInvoice: () -> Unit
) {
    var expanded by remember(order.id) { mutableStateOf(false) }
    val statusColor = orderStatusColor(order.statusEnum)
    val isPast = order.isPastOrder()
    val formattedDate = remember(order.createdAt) {
        val date = order.createdAt?.toDate()
        if (date != null) {
            SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(date)
        } else {
            "Just now"
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (order.statusEnum == OrderStatus.DELIVERED) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                statusColor.copy(alpha = 0.45f)
            }
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_order_card_${order.orderNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Kitchen Identity + Order Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (order.statusEnum == OrderStatus.DELIVERED) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Storefront
                                },
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = order.kitchenName.ifBlank { "ApniRasoi Home Kitchen" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#${order.orderNumber} • $formattedDate",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = order.statusEnum.label,
                    accent = statusColor
                )
            }

            // Ordered Items Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = order.itemsSummary.ifBlank { "${order.itemCount} item(s)" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Eco,
                                    contentDescription = null,
                                    tint = HerbEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = order.packagingEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "• ${order.paymentEnum.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatCurrency(order.totalCents),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (order.customerSavingsVsAggregatorCents > 0L) {
                            Text(
                                text = "Saved ${formatCurrency(order.customerSavingsVsAggregatorCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HerbEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Delivery Address Compact Line
            if (order.deliveryAddress.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    val addrLine = buildString {
                        append(order.deliveryAddress)
                        if (order.landmark.isNotBlank()) append(" • ${order.landmark}")
                        if (order.pincode.isNotBlank() && !order.deliveryAddress.contains(order.pincode)) {
                            append(" (${order.pincode})")
                        }
                    }
                    Text(
                        text = addrLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Expandable Bill & Order Details + 1-Tap GST Tax Invoice PDF
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 6.dp)
                        .testTag("toggle_bill_${order.orderNumber}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (expanded) "Hide Receipt" else "Receipt & Details",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse receipt" else "Expand receipt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                OutlinedButton(
                    onClick = onOpenGstInvoice,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("order_gst_pdf_${order.orderNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("GST Invoice", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReceiptLineRow("Item Subtotal", formatCurrency(order.subtotalCents))
                        if (order.discountCents > 0L) {
                            val promoLabel = if (order.promoCode.isNotBlank()) "Promo (${order.promoCode})" else "Discount"
                            ReceiptLineRow(promoLabel, "-${formatCurrency(order.discountCents)}", valueColor = HerbEmerald)
                        }
                        ReceiptLineRow("Platform Fee", "₹0 (Zero Markup)", valueColor = HerbEmerald)
                        ReceiptLineRow(
                            "Packaging (${order.packagingEnum.label})",
                            if (order.packagingFeeCents == 0L) "FREE" else formatCurrency(order.packagingFeeCents),
                            valueColor = if (order.packagingFeeCents == 0L) HerbEmerald else MaterialTheme.colorScheme.onSurface
                        )
                        if (order.riderTipCents > 0L) {
                            ReceiptLineRow("100% Delivery Partner Tip", formatCurrency(order.riderTipCents))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        ReceiptLineRow(
                            label = "Total Paid (${order.paymentEnum.label})",
                            value = formatCurrency(order.totalCents),
                            bold = true
                        )

                        if (order.riderName.isNotBlank()) {
                            Text(
                                text = "Delivery Partner: ${order.riderName} (${order.fleetProviderEnum.shortLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (order.cookingInstructions.isNotBlank()) {
                            Text(
                                text = "Chef Note: \"${order.cookingInstructions}\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (order.foodRating > 0L) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrassAmber.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Your Rating: ★ ${order.foodRating}/5 Food • ★ ${order.riderRating}/5 Delivery",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (order.reviewNote.isNotBlank()) {
                                        Text(
                                            text = "\"${order.reviewNote}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Footer Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPast) {
                    Button(
                        onClick = onReorder,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("reorder_button_${order.orderNumber}"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Reorder", maxLines = 1)
                    }

                    if (order.statusEnum == OrderStatus.DELIVERED) {
                        if (order.foodRating == 0L) {
                            OutlinedButton(
                                onClick = onRateOrder,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("rate_past_order_${order.orderNumber}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = BrassAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Rate", maxLines = 1)
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = BrassAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = BrassAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${order.foodRating}/5",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassAmber
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onTrackLive,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("track_live_button_${order.orderNumber}"),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Track Live", maxLines = 1)
                    }
                }

                TextButton(
                    onClick = onReportIssue,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("help_order_button_${order.orderNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        tint = ChiliCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Help", color = ChiliCrimson, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ReceiptLineRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontFamily = MonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
