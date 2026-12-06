package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KitchenOrder
import com.example.data.OrderStatus
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

// USP #6: True Outlet-Level Profit-Per-Order Dashboard
fun LazyListScope.chefProfitLedgerItems(
    orders: List<KitchenOrder>,
    isBusy: Boolean,
    onIngestSample: () -> Unit,
    onBootstrapWorkspace: () -> Unit
) {
    val validOrders = orders.filter { it.statusEnum != OrderStatus.CANCELLED }
    val totalGross = validOrders.sumOf { it.subtotalCents }
    val totalCogs = validOrders.sumOf { it.resolvedCogsCents }
    val totalComm = validOrders.sumOf { it.commissionCents }
    val totalPkg = validOrders.sumOf { it.packagingFeeCents }
    val totalDiscount = validOrders.sumOf { it.discountCents }
    val totalNetProfit = validOrders.sumOf { it.outletNetProfitCents }
    val avgMarginPct = if (totalGross > 0L) ((totalNetProfit * 100L) / totalGross).toInt() else 0
    val savedVsAggregator = validOrders.sumOf { it.partnerCommissionSavedCents }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = HerbEmerald.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "True Outlet Profit-Per-Order Ledger",
                        style = MaterialTheme.typography.titleSmall,
                        color = HerbEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Every rupee accounted for: Gross − Ingredient COGS − Fair 0–8% Commission − Packaging − Promo = Real Take-Home Profit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (validOrders.isEmpty()) {
        item {
            EmptyWorkspaceCard(
                icon = Icons.Filled.TrendingUp,
                title = "No Order Economics Recorded Yet",
                subtitle = "Place a customer order or initialize the ApniRasoi starter workspace to inspect true outlet-level net profit per order vs 15–30% aggregator commissions.",
                primaryActionLabel = "Ingest Live Order",
                onPrimaryAction = onIngestSample,
                showBootstrapAction = true,
                onBootstrapWorkspace = onBootstrapWorkspace,
                isBusy = isBusy
            )
        }
        return
    }

    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                label = "True Net Profit",
                value = formatCurrency(totalNetProfit),
                subtitle = "$avgMarginPct% outlet margin",
                accent = if (totalNetProfit >= 0) HerbEmerald else ChiliCrimson,
                icon = Icons.Filled.TrendingUp,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                label = "Comm. Saved",
                value = formatCurrency(savedVsAggregator),
                subtitle = "vs 25% aggregators",
                accent = EmberSaffron,
                icon = Icons.Filled.Savings,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Aggregate Waterfall Summary Card
    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Outlet P&L Summary (${validOrders.size} Orders)", style = MaterialTheme.typography.titleMedium)
                ProfitRow("Gross Food Sales (Counter Parity)", formatCurrency(totalGross), MaterialTheme.colorScheme.onSurface)
                ProfitRow("− Ingredient COGS (Est. / Measured)", "-${formatCurrency(totalCogs)}", MaterialTheme.colorScheme.onSurfaceVariant)
                ProfitRow("− ApniRasoi Fair Commission (0–8%)", "-${formatCurrency(totalComm)}", CobaltDispatch)
                ProfitRow("− Packaging (₹0 on Steel Tiffins)", "-${formatCurrency(totalPkg)}", BrassAmber)
                if (totalDiscount > 0) {
                    ProfitRow("− Promo Co-Pay", "-${formatCurrency(totalDiscount)}", EmberSaffron)
                }
                HorizontalDivider()
                ProfitRow(
                    "= True Outlet Net Take-Home",
                    "${formatCurrency(totalNetProfit)} ($avgMarginPct%)",
                    if (totalNetProfit >= 0) HerbEmerald else ChiliCrimson,
                    bold = true
                )
            }
        }
    }

    item {
        Text("Per-Order Profit Breakdown", style = MaterialTheme.typography.titleMedium)
    }

    items(validOrders, key = { "profit_${it.id}" }) { order ->
        OrderUnitProfitCard(order)
    }
}

@Composable
private fun OrderUnitProfitCard(order: KitchenOrder) {
    val profitAccent = if (order.outletNetProfitCents >= 0L) HerbEmerald else ChiliCrimson
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, profitAccent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${order.orderNumber} • ${order.kitchenName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${order.itemsSummary} • ${order.packagingEnum.shortLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "${order.outletMarginPercent}% MARGIN",
                    accent = profitAccent
                )
            }

            HorizontalDivider()

            ProfitRow("Gross Food Value", formatCurrency(order.subtotalCents), MaterialTheme.colorScheme.onSurface)
            ProfitRow("− Ingredient COGS", "-${formatCurrency(order.resolvedCogsCents)}", MaterialTheme.colorScheme.onSurfaceVariant)
            ProfitRow("− Fair Platform Fee", "-${formatCurrency(order.commissionCents)}", CobaltDispatch)
            ProfitRow("− Packaging (${order.packagingEnum.shortLabel})", "-${formatCurrency(order.packagingFeeCents)}", BrassAmber)
            if (order.discountCents > 0L) {
                ProfitRow("− Promo Discount", "-${formatCurrency(order.discountCents)}", EmberSaffron)
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = profitAccent.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("True Net Profit", style = MaterialTheme.typography.labelLarge, color = profitAccent, fontWeight = FontWeight.Bold)
                        Text(
                            "Saved ${formatCurrency(order.partnerCommissionSavedCents)} vs 25% aggregator cut",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = formatCurrency(order.outletNetProfitCents),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = MonoFontFamily,
                        color = profitAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfitRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontFamily = MonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
