package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.delivery.AnomalySeverity
import com.example.delivery.MarketplaceFraudAlert
import com.example.delivery.PuneZoneHeatmapMetric
import com.example.delivery.ZoneHeatLevel
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun PuneDemandHeatmapCard(
    metrics: List<PuneZoneHeatmapMetric>,
    surgeMultiplier: Double,
    onSelectSurgeMultiplier: (Double) -> Unit
) {
    val surgeOptions = listOf(1.0, 1.2, 1.4, 1.5)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_pune_heatmap_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, EmberSaffron.copy(alpha = 0.5f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = EmberSaffron)
                    Column {
                        Text(
                            text = "Live Pune Demand vs. Rider Supply Heatmap",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-time micro-zone balance across 6 Pune hubs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = "${String.format(Locale.US, "%.1fx", surgeMultiplier)} SURGE",
                    accent = if (surgeMultiplier > 1.0) ChiliCrimson else HerbEmerald
                )
            }

            // Dynamic Surge Multiplier Control Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dynamic Surge Floor",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(surgeOptions) { mult ->
                        FilterChip(
                            selected = kotlin.math.abs(surgeMultiplier - mult) < 0.05,
                            onClick = { onSelectSurgeMultiplier(mult) },
                            label = {
                                Text(
                                    text = "${String.format(Locale.US, "%.1fx", mult)}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("admin_surge_${(mult * 10).toInt()}")
                        )
                    }
                }
            }

            // 2-column zone grid (3 rows x 2 columns)
            metrics.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { metric ->
                        val accent = when (metric.heatLevel) {
                            ZoneHeatLevel.SURGE -> ChiliCrimson
                            ZoneHeatLevel.HIGH -> EmberSaffron
                            ZoneHeatLevel.BALANCED -> BrassAmber
                            ZoneHeatLevel.COOL -> HerbEmerald
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("heatmap_zone_${metric.zone.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = metric.zone.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1fx", metric.recommendedSurgeMultiplier)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = "${metric.activeOrders} orders • ${metric.availableRiders} riders",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${metric.heatLevel.label} • Ratio ${String.format(Locale.US, "%.1f", metric.demandSupplyRatio)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminFraudRadarCard(
    alerts: List<MarketplaceFraudAlert>,
    onInspectOrders: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_fraud_radar_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.2.dp,
            if (alerts.isNotEmpty()) ChiliCrimson.copy(alpha = 0.55f) else HerbEmerald.copy(alpha = 0.5f)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (alerts.isNotEmpty()) Icons.Filled.Security else Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = if (alerts.isNotEmpty()) ChiliCrimson else HerbEmerald
                    )
                    Column {
                        Text(
                            text = "Fraud, COD & SLA Anomaly Radar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Automated risk checks across live Pune orders & refund claims",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = if (alerts.isEmpty()) "0 RISKS" else "${alerts.size} ALERTS",
                    accent = if (alerts.isEmpty()) HerbEmerald else ChiliCrimson
                )
            }

            if (alerts.isEmpty()) {
                Text(
                    text = "All active Pune orders pass COD limits, KPT SLA bounds, and refund velocity checks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HerbEmerald
                )
            } else {
                alerts.take(4).forEachIndexed { idx, alert ->
                    if (idx > 0) HorizontalDivider()
                    val accent = when (alert.severity) {
                        AnomalySeverity.HIGH -> ChiliCrimson
                        AnomalySeverity.MEDIUM -> BrassAmber
                        AnomalySeverity.LOW -> CobaltDispatch
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${alert.orderNumber} • ${alert.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(text = alert.severity.label, accent = accent)
                        }
                        Text(
                            text = alert.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Recommended Action: ${alert.autoActionHint}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onInspectOrders,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Spacer(Modifier.width(4.dp))
                    Text("Inspect Flagged Orders in Orders Tab")
                }
            }
        }
    }
}
