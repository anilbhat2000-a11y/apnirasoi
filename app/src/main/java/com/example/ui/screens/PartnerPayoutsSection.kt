package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.OrderStatus
import com.example.data.PartnerPricingModel
import com.example.data.PayoutSettlement
import com.example.data.PayoutStatus
import com.example.data.UserAccountProfile
import com.example.data.formatInr
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlin.math.max

fun LazyListScope.partnerPayoutsLedgerItems(
    kitchens: List<KitchenPartner>,
    orders: List<KitchenOrder>,
    settlements: List<PayoutSettlement>,
    userProfile: UserAccountProfile?,
    isBusy: Boolean,
    onOpenBankDetailsDialog: () -> Unit,
    onGenerateWeeklySettlement: (KitchenPartner) -> Unit,
    onOpenSettlementPdf: (PayoutSettlement) -> Unit,
    onOpenOrderGstInvoice: (KitchenOrder) -> Unit
) {
    val activeKitchen = kitchens.firstOrNull()
    val validOrders = orders.filter { it.statusEnum != OrderStatus.CANCELLED }
    val grossSalesCents = validOrders.sumOf { it.subtotalCents }
    val platformFeeCents = validOrders.sumOf { it.commissionCents }
    val gstOnFeeCents = (platformFeeCents * 18L) / 100L
    val tdsCents = (grossSalesCents * 1L) / 100L
    val estimatedNetBankPayoutCents = max(grossSalesCents - platformFeeCents - gstOnFeeCents - tdsCents, 0L)
    val settledTotalCents = settlements
        .filter { it.statusEnum == PayoutStatus.SETTLED }
        .sumOf { it.netPayoutCents }

    item(key = "partner_payout_hero") {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.2.dp, HerbEmerald.copy(alpha = 0.4f))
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
                            text = "Weekly Payout & GST Ledger",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Transparent bank payouts • 18% GST on platform fee (SAC 998599) • 1% TDS u/s 194-O",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (settledTotalCents > 0L) "BANK VERIFIED" else "WEEKLY CYCLE",
                        accent = HerbEmerald
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PayoutKpiTile(
                        label = "Gross Sales",
                        value = formatInr(grossSalesCents),
                        caption = "${validOrders.size} billable orders",
                        modifier = Modifier.weight(1f)
                    )
                    PayoutKpiTile(
                        label = "Fees + GST + TDS",
                        value = formatInr(platformFeeCents + gstOnFeeCents + tdsCents),
                        caption = "Fee ${formatInr(platformFeeCents)} • Tax ${formatInr(gstOnFeeCents + tdsCents)}",
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Estimated Net Bank Payout",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatInr(estimatedNetBankPayoutCents),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = HerbEmerald,
                                fontFamily = MonoFontFamily
                            )
                        }
                        if (activeKitchen != null) {
                            Button(
                                onClick = { onGenerateWeeklySettlement(activeKitchen) },
                                enabled = !isBusy && validOrders.isNotEmpty(),
                                modifier = Modifier.testTag("generate_weekly_settlement_button")
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Generate Cycle")
                            }
                        }
                    }
                }
            }
        }
    }

    // Bank / UPI Payout Account Setup Card
    item(key = "partner_bank_account_card") {
        val bankMask = userProfile?.bankAccountMask.orEmpty()
        val ifsc = userProfile?.ifscCode.orEmpty()
        val upi = userProfile?.upiId.orEmpty()
        val hasPayoutDetails = bankMask.isNotBlank() || upi.isNotBlank()

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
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
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = "Settlement Bank Account",
                        tint = EmberSaffron,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (hasPayoutDetails) "Verified Settlement Account" else "Link Bank / UPI for Payouts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hasPayoutDetails) {
                                listOfNotNull(
                                    bankMask.takeIf { it.isNotBlank() },
                                    ifsc.takeIf { it.isNotBlank() }?.let { "IFSC $it" },
                                    upi.takeIf { it.isNotBlank() }?.let { "UPI $it" }
                                ).joinToString(" • ")
                            } else {
                                "Add your masked bank account, IFSC, or UPI ID for automatic Monday payouts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenBankDetailsDialog,
                    modifier = Modifier.testTag("edit_partner_bank_details_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (hasPayoutDetails) "Edit" else "Link")
                }
            }
        }
    }

    // Settlement History Ledger
    item(key = "partner_settlement_history_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settlement Statements (${settlements.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (settledTotalCents > 0L) {
                Text(
                    text = "Settled: ${formatInr(settledTotalCents)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HerbEmerald,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (settlements.isEmpty()) {
        item(key = "partner_settlements_empty") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No weekly payout cycles generated yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap 'Generate Cycle' above once you have orders to create a GST-compliant weekly settlement statement and downloadable PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(settlements, key = { it.id }) { settlement ->
            PartnerSettlementCard(
                settlement = settlement,
                onOpenGstPdf = { onOpenSettlementPdf(settlement) }
            )
        }
    }

    // Outlet Commission Model & Recent Order GST Invoices
    if (validOrders.isNotEmpty()) {
        item(key = "partner_order_invoices_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Recent Order GST Tax Invoices",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Download or share SAC 996331 customer GST invoices for individual orders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(validOrders.take(6), key = { "gst_order_${it.id}" }) { order ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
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
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "#${order.orderNumber} • ${order.customerName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatInr(order.totalCents)} • ${order.statusEnum.label} • ${order.kitchenName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenOrderGstInvoice(order) },
                        modifier = Modifier.testTag("partner_order_gst_invoice_${order.id}")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GST PDF")
                    }
                }
            }
        }
    }

    // Outlet Pricing Summary
    if (kitchens.isNotEmpty()) {
        item(key = "partner_pricing_summary") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Registered Kitchen GST & Commission Terms",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    kitchens.forEach { k ->
                        val planText = if (k.pricingModelEnum == PartnerPricingModel.FLAT_SUBSCRIPTION_999) {
                            "₹999/mo Flat Zero-Commission"
                        } else {
                            "${k.commissionPercent.toInt()}% Low-Flex Partner Fee"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(k.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "GSTIN: ${k.gstNumber.ifBlank { "Composition" }} • $planText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = k.verificationEnum.label,
                                accent = if (k.verificationEnum.name == "APPROVED") HerbEmerald else BrassAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutKpiTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PartnerSettlementCard(
    settlement: PayoutSettlement,
    onOpenGstPdf: () -> Unit,
    adminActions: (@Composable () -> Unit)? = null
) {
    val statusAccent = when (settlement.statusEnum) {
        PayoutStatus.SETTLED -> HerbEmerald
        PayoutStatus.PROCESSING -> CobaltDispatch
        PayoutStatus.PENDING_REVIEW -> BrassAmber
    }
    val statusIcon = when (settlement.statusEnum) {
        PayoutStatus.SETTLED -> Icons.Default.CheckCircle
        else -> Icons.Default.Schedule
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payout_settlement_card_${settlement.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.4f))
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
                        text = settlement.weekLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${settlement.kitchenName} • ${settlement.orderCount} orders • ${settlement.invoiceNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(text = settlement.statusEnum.label, accent = statusAccent)
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Gross Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatInr(settlement.grossSalesCents), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("Fee + 18% GST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "-${formatInr(settlement.platformFeeCents + settlement.gstOnFeeCents)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Column {
                    Text("1% TDS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "-${formatInr(settlement.tdsCents)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Net Payout", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatInr(settlement.netPayoutCents),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = HerbEmerald,
                        fontFamily = MonoFontFamily
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (settlement.utrNumber.isNotBlank()) {
                            "UTR: ${settlement.utrNumber}"
                        } else {
                            "A/C: ${settlement.bankAccountMask.ifBlank { "Pending Bank Setup" }}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenGstPdf,
                    modifier = Modifier.testTag("settlement_gst_pdf_button_${settlement.id}")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("GST PDF")
                }
            }

            if (adminActions != null) {
                HorizontalDivider()
                adminActions()
            }
        }
    }
}

@Composable
fun PartnerBankDetailsDialog(
    initialAccountMask: String,
    initialIfsc: String,
    initialUpi: String,
    onDismiss: () -> Unit,
    onSave: (rawAccountNumber: String, ifscCode: String, upiId: String) -> Unit
) {
    var accountInput by remember(initialAccountMask) { mutableStateOf(initialAccountMask) }
    var ifscInput by remember(initialIfsc) { mutableStateOf(initialIfsc) }
    var upiInput by remember(initialUpi) { mutableStateOf(initialUpi) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Partner Payout Bank / UPI Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only the masked last 4 digits are stored in Firestore for security.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = accountInput,
                    onValueChange = { accountInput = it; errorMsg = null },
                    label = { Text("Bank Account Number") },
                    placeholder = { Text("e.g., 501002348821") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_account_input")
                )
                OutlinedTextField(
                    value = ifscInput,
                    onValueChange = { ifscInput = it.uppercase().take(11); errorMsg = null },
                    label = { Text("IFSC Code") },
                    placeholder = { Text("e.g., HDFC0000148") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_ifsc_input")
                )
                OutlinedTextField(
                    value = upiInput,
                    onValueChange = { upiInput = it; errorMsg = null },
                    label = { Text("Business UPI ID (Optional)") },
                    placeholder = { Text("e.g., kitchen.pune@okhdfcbank") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_upi_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (accountInput.isBlank() && upiInput.isBlank()) {
                        errorMsg = "Enter a bank account number or UPI ID."
                    } else {
                        onSave(accountInput, ifscInput, upiInput)
                    }
                },
                modifier = Modifier.testTag("save_partner_bank_button")
            ) {
                Text("Save Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
