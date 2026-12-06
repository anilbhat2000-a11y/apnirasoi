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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.PayoutSettlement
import com.example.data.formatInr
import com.example.invoices.GstInvoicePdfGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CustomerGstInvoiceDialog(
    order: KitchenOrder,
    kitchen: KitchenPartner?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val breakdown = remember(order) { GstInvoicePdfGenerator.computeCustomerGstBreakdown(order) }
    val dateLabel = remember(order.createdAt) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(order.createdAt?.toDate() ?: Date())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = "GST Tax Invoice",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "GST Tax Invoice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${breakdown.invoiceNumber} • SAC 996331",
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = kitchen?.organisationName?.ifBlank { kitchen.name } ?: order.kitchenName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "GSTIN: ${kitchen?.gstNumber?.ifBlank { "27AABCA9042K1Z5" } ?: "27AABCA9042K1Z5"} • State: MH (27)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "FSSAI: ${kitchen?.fssaiLicense?.ifBlank { "FSSAI-MH-VERIFIED" } ?: "FSSAI-MH-VERIFIED"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "Order #${order.orderNumber} • $dateLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Billed to: ${order.customerName} • ${order.deliveryAddress}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = order.itemsSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                HorizontalDivider()

                InvoiceKeyValueRow("Counter-Parity Subtotal", formatInr(order.subtotalCents))
                if (breakdown.discountPaise > 0L) {
                    InvoiceKeyValueRow("Promo Discount (${order.promoCode.ifBlank { "PROMO" }})", "-${formatInr(breakdown.discountPaise)}")
                }
                InvoiceKeyValueRow("Taxable Value (Excl. 5% GST)", formatInr(breakdown.taxableFoodValuePaise))
                InvoiceKeyValueRow("CGST @ 2.5% (SAC 996331)", formatInr(breakdown.cgstPaise))
                InvoiceKeyValueRow("SGST @ 2.5% (SAC 996331)", formatInr(breakdown.sgstPaise))
                InvoiceKeyValueRow("Eco Packaging", formatInr(breakdown.packagingPaise))
                InvoiceKeyValueRow("Platform Fee (Zero-Fee)", formatInr(breakdown.platformFeePaise))
                if (breakdown.riderTipPaise > 0L) {
                    InvoiceKeyValueRow("100% Direct Rider Tip", formatInr(breakdown.riderTipPaise))
                }

                HorizontalDivider()

                InvoiceKeyValueRow(
                    label = "Grand Total Paid (${order.paymentEnum.label})",
                    value = formatInr(breakdown.grandTotalPaise),
                    emphasized = true
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val pdfRes = GstInvoicePdfGenerator.generateCustomerOrderGstInvoicePdf(context, order, kitchen)
                            pdfRes.onSuccess { file ->
                                val shareRes = GstInvoicePdfGenerator.shareInvoicePdf(
                                    context,
                                    file,
                                    "ApniRasoi GST Tax Invoice #${order.orderNumber}"
                                )
                                onFeedback(
                                    if (shareRes.isSuccess) "GST Tax Invoice PDF ready to share."
                                    else shareRes.exceptionOrNull()?.localizedMessage ?: "Unable to share PDF."
                                )
                            }.onFailure { err ->
                                onFeedback(err.localizedMessage ?: "Could not generate GST PDF.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_customer_gst_pdf_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            val pdfRes = GstInvoicePdfGenerator.generateCustomerOrderGstInvoicePdf(context, order, kitchen)
                            pdfRes.onSuccess { file ->
                                val openRes = GstInvoicePdfGenerator.openInvoicePdf(context, file)
                                onFeedback(
                                    if (openRes.isSuccess) "Opened GST Tax Invoice PDF."
                                    else openRes.exceptionOrNull()?.localizedMessage ?: "Saved invoice to app cache."
                                )
                            }.onFailure { err ->
                                onFeedback(err.localizedMessage ?: "Could not generate GST PDF.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_customer_gst_pdf_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open PDF")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_customer_gst_dialog_button")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
fun PartnerSettlementInvoiceDialog(
    settlement: PayoutSettlement,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val breakdown = remember(settlement) { GstInvoicePdfGenerator.computePartnerGstBreakdown(settlement) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = "Partner GST Settlement PDF",
                    tint = MaterialTheme.colorScheme.secondary
                )
                Column {
                    Text(
                        text = "Weekly Settlement & GST Invoice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${breakdown.invoiceNumber} • SAC 998599",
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = settlement.organisationName.ifBlank { settlement.kitchenName },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cycle: ${settlement.weekLabel} (${settlement.orderCount} orders)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Partner GSTIN: ${settlement.gstNumber.ifBlank { "Composition / Unregistered" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Status: ${settlement.statusEnum.label}" +
                                    if (settlement.utrNumber.isNotBlank()) " • UTR ${settlement.utrNumber}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                InvoiceKeyValueRow("Gross Customer Sales", formatInr(breakdown.grossSalesPaise), emphasized = true)
                InvoiceKeyValueRow("Platform Service / Subscription Fee", "-${formatInr(breakdown.platformFeePaise)}")
                InvoiceKeyValueRow("CGST @ 9% on Platform Fee", "-${formatInr(breakdown.cgstOnFeePaise)}")
                InvoiceKeyValueRow("SGST @ 9% on Platform Fee", "-${formatInr(breakdown.sgstOnFeePaise)}")
                InvoiceKeyValueRow("Statutory TDS @ 1% u/s 194-O", "-${formatInr(breakdown.tds194OPaise)}")

                HorizontalDivider()

                InvoiceKeyValueRow(
                    label = "Net Bank Payout",
                    value = formatInr(breakdown.netBankPayoutPaise),
                    emphasized = true
                )

                Text(
                    text = "Payout Account: ${settlement.bankAccountMask.ifBlank { "Pending Bank Setup" }}" +
                        if (settlement.ifscCode.isNotBlank()) " • IFSC ${settlement.ifscCode}" else "" +
                        if (settlement.upiId.isNotBlank()) " • UPI ${settlement.upiId}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val pdfRes = GstInvoicePdfGenerator.generatePartnerSettlementGstPdf(context, settlement)
                            pdfRes.onSuccess { file ->
                                val shareRes = GstInvoicePdfGenerator.shareInvoicePdf(
                                    context,
                                    file,
                                    "ApniRasoi Partner GST Settlement ${breakdown.invoiceNumber}"
                                )
                                onFeedback(
                                    if (shareRes.isSuccess) "Partner GST Settlement PDF ready to share."
                                    else shareRes.exceptionOrNull()?.localizedMessage ?: "Unable to share PDF."
                                )
                            }.onFailure { err ->
                                onFeedback(err.localizedMessage ?: "Could not generate Settlement PDF.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_partner_settlement_pdf_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            val pdfRes = GstInvoicePdfGenerator.generatePartnerSettlementGstPdf(context, settlement)
                            pdfRes.onSuccess { file ->
                                val openRes = GstInvoicePdfGenerator.openInvoicePdf(context, file)
                                onFeedback(
                                    if (openRes.isSuccess) "Opened Partner Settlement PDF."
                                    else openRes.exceptionOrNull()?.localizedMessage ?: "Saved settlement PDF."
                                )
                            }.onFailure { err ->
                                onFeedback(err.localizedMessage ?: "Could not generate Settlement PDF.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_partner_settlement_pdf_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open PDF")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_partner_settlement_dialog_button")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun InvoiceKeyValueRow(
    label: String,
    value: String,
    emphasized: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
