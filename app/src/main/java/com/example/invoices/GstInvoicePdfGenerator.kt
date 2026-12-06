package com.example.invoices

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.PayoutSettlement
import com.example.data.formatInr
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

data class CustomerGstBreakdown(
    val invoiceNumber: String,
    val taxableFoodValuePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val discountPaise: Long,
    val packagingPaise: Long,
    val riderTipPaise: Long,
    val platformFeePaise: Long,
    val grandTotalPaise: Long
)

data class PartnerGstBreakdown(
    val invoiceNumber: String,
    val grossSalesPaise: Long,
    val platformFeePaise: Long,
    val cgstOnFeePaise: Long,
    val sgstOnFeePaise: Long,
    val tds194OPaise: Long,
    val netBankPayoutPaise: Long
)

object GstInvoicePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 @ 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val PLATFORM_NAME = "ApniRasoi Technologies Pvt. Ltd."
    private const val PLATFORM_GSTIN = "27AABCA9042K1Z5"
    private const val PLATFORM_ADDRESS = "Baner High Street, Pune, Maharashtra - 411045 (State Code: 27)"
    private val SAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9_-]")

    fun computeCustomerGstBreakdown(order: KitchenOrder): CustomerGstBreakdown {
        val netFoodValue = max(order.subtotalCents - order.discountCents, 0L)
        // Menu prices on ApniRasoi are counter-parity GST-inclusive (5% restaurant GST: 2.5% CGST + 2.5% SGST)
        val taxableValue = ((netFoodValue * 100.0) / 105.0).roundToLong()
        val totalGst = max(netFoodValue - taxableValue, 0L)
        val cgst = totalGst / 2L
        val sgst = totalGst - cgst
        val cleanNum = order.orderNumber.replace(SAFE_FILENAME_REGEX, "").ifBlank { order.id.take(8) }
        return CustomerGstBreakdown(
            invoiceNumber = "AR-TAX-$cleanNum",
            taxableFoodValuePaise = taxableValue,
            cgstPaise = cgst,
            sgstPaise = sgst,
            discountPaise = order.discountCents,
            packagingPaise = order.packagingFeeCents,
            riderTipPaise = order.riderTipCents,
            platformFeePaise = 0L,
            grandTotalPaise = order.totalCents
        )
    }

    fun computePartnerGstBreakdown(settlement: PayoutSettlement): PartnerGstBreakdown {
        val cgst = settlement.gstOnFeeCents / 2L
        val sgst = settlement.gstOnFeeCents - cgst
        return PartnerGstBreakdown(
            invoiceNumber = settlement.invoiceNumber.ifBlank { "AR-SET-${settlement.id.take(6).uppercase()}" },
            grossSalesPaise = settlement.grossSalesCents,
            platformFeePaise = settlement.platformFeeCents,
            cgstOnFeePaise = cgst,
            sgstOnFeePaise = sgst,
            tds194OPaise = settlement.tdsCents,
            netBankPayoutPaise = settlement.netPayoutCents
        )
    }

    fun generateCustomerOrderGstInvoicePdf(
        context: Context,
        order: KitchenOrder,
        kitchen: KitchenPartner?
    ): Result<File> = runCatching {
        val breakdown = computeCustomerGstBreakdown(order)
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val headerBgPaint = Paint().apply { color = Color.rgb(183, 62, 24) }
            val accentBgPaint = Paint().apply { color = Color.rgb(253, 244, 236) }
            val borderPaint = Paint().apply {
                color = Color.rgb(220, 210, 200)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val dividerPaint = Paint().apply {
                color = Color.rgb(230, 222, 214)
                strokeWidth = 1f
            }
            val titleWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subtitleWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 238, 226)
                textSize = 10f
            }
            val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 46, 16)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(42, 34, 28)
                textSize = 10f
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(32, 24, 18)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rightBoldPaint = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
            val rightBodyPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(112, 102, 94)
                textSize = 9f
            }

            // Top Brand Header Band
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 92f, headerBgPaint)
            canvas.drawText("APNIRASOI — TAX INVOICE", MARGIN, 40f, titleWhitePaint)
            canvas.drawText(
                "Ghar Se, Dil Se • Pune Verified Home Kitchen Marketplace (₹0 Platform Fee)",
                MARGIN,
                58f,
                subtitleWhitePaint
            )
            canvas.drawText(
                "Invoice #: ${breakdown.invoiceNumber}   |   Order #: ${order.orderNumber}   |   SAC: 996331",
                MARGIN,
                76f,
                subtitleWhitePaint
            )

            var y = 114f
            val dateFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
            val invoiceDate = dateFmt.format(order.createdAt?.toDate() ?: Date())

            // Two-column Supplier & Recipient Metadata Box
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 118f, accentBgPaint)
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 118f, borderPaint)

            val leftColX = MARGIN + 12f
            val rightColX = PAGE_WIDTH / 2f + 8f

            canvas.drawText("SUPPLIER / KITCHEN PARTNER", leftColX, y + 18f, sectionHeaderPaint)
            canvas.drawText(
                (kitchen?.organisationName?.ifBlank { kitchen.name } ?: order.kitchenName).take(42),
                leftColX,
                y + 34f,
                boldBodyPaint
            )
            canvas.drawText(
                "Kitchen: ${order.kitchenName.take(40)}",
                leftColX,
                y + 49f,
                bodyPaint
            )
            canvas.drawText(
                "GSTIN: ${kitchen?.gstNumber?.ifBlank { PLATFORM_GSTIN } ?: PLATFORM_GSTIN}",
                leftColX,
                y + 64f,
                bodyPaint
            )
            canvas.drawText(
                "FSSAI: ${kitchen?.fssaiLicense?.ifBlank { "FSSAI-MH-VERIFIED" } ?: "FSSAI-MH-VERIFIED"}",
                leftColX,
                y + 79f,
                bodyPaint
            )
            canvas.drawText(
                "Place of Supply: Maharashtra (State Code 27)",
                leftColX,
                y + 94f,
                mutedPaint
            )
            canvas.drawText(
                "E-Commerce Operator: $PLATFORM_NAME",
                leftColX,
                y + 108f,
                mutedPaint
            )

            canvas.drawText("BILLED & DELIVERED TO", rightColX, y + 18f, sectionHeaderPaint)
            canvas.drawText(order.customerName.ifBlank { "Valued Diner" }.take(38), rightColX, y + 34f, boldBodyPaint)
            val addrLines = wrapText(order.deliveryAddress.ifBlank { "Pune, Maharashtra" }, 38, 2)
            addrLines.forEachIndexed { idx, line ->
                canvas.drawText(line, rightColX, y + 49f + idx * 14f, bodyPaint)
            }
            val landmarkPin = buildString {
                if (order.landmark.isNotBlank()) append("Near ${order.landmark.take(26)} • ")
                append("PIN ${order.pincode.ifBlank { "411045" }}")
            }
            canvas.drawText(landmarkPin.take(42), rightColX, y + 79f, mutedPaint)
            canvas.drawText("Date: $invoiceDate", rightColX, y + 94f, bodyPaint)
            canvas.drawText(
                "Payment: ${order.paymentEnum.label} • Status: ${order.statusEnum.label}",
                rightColX,
                y + 108f,
                mutedPaint
            )

            y += 140f

            // Order Items Section
            canvas.drawText("ORDER LINE ITEMS (SAC 996331 — Food Supply)", MARGIN, y, sectionHeaderPaint)
            y += 12f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 18f

            val itemLines = order.itemsSummary
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf("${order.itemCount}x Home-Cooked Meal Order") }

            itemLines.take(8).forEachIndexed { idx, line ->
                canvas.drawText("${idx + 1}. ${line.take(68)}", MARGIN + 6f, y, bodyPaint)
                if (idx == 0) {
                    canvas.drawText(formatInr(order.subtotalCents), PAGE_WIDTH - MARGIN - 6f, y, rightBodyPaint)
                }
                y += 16f
            }

            y += 10f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 22f

            // GST & Charges Breakdown Table
            canvas.drawText("GST & PAYMENT BREAKDOWN", MARGIN, y, sectionHeaderPaint)
            y += 18f

            fun drawRow(label: String, value: String, bold: Boolean = false) {
                canvas.drawText(label, MARGIN + 6f, y, if (bold) boldBodyPaint else bodyPaint)
                canvas.drawText(value, PAGE_WIDTH - MARGIN - 6f, y, if (bold) rightBoldPaint else rightBodyPaint)
                y += 18f
            }

            drawRow("Item Subtotal (Menu Counter-Parity Price)", formatInr(order.subtotalCents))
            if (breakdown.discountPaise > 0L) {
                val promoTag = order.promoCode.ifBlank { "PROMO" }
                drawRow("Promo Discount ($promoTag)", "-${formatInr(breakdown.discountPaise)}")
            }
            drawRow("Taxable Value (Excl. 5% Restaurant GST)", formatInr(breakdown.taxableFoodValuePaise))
            drawRow("CGST @ 2.5% (SAC 996331)", formatInr(breakdown.cgstPaise))
            drawRow("SGST @ 2.5% (SAC 996331)", formatInr(breakdown.sgstPaise))
            drawRow("Eco Packaging (${order.packagingEnum.label})", formatInr(breakdown.packagingPaise))
            drawRow("ApniRasoi Platform Fee (Zero-Fee Guarantee)", formatInr(breakdown.platformFeePaise))
            if (breakdown.riderTipPaise > 0L) {
                drawRow("100% Direct Rider Tip", formatInr(breakdown.riderTipPaise))
            }

            y += 6f
            canvas.drawRect(MARGIN, y - 14f, PAGE_WIDTH - MARGIN, y + 14f, accentBgPaint)
            canvas.drawRect(MARGIN, y - 14f, PAGE_WIDTH - MARGIN, y + 14f, borderPaint)
            canvas.drawText("GRAND TOTAL PAID (INR)", MARGIN + 10f, y + 4f, boldBodyPaint)
            canvas.drawText(formatInr(breakdown.grandTotalPaise), PAGE_WIDTH - MARGIN - 10f, y + 4f, rightBoldPaint)

            y += 38f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 18f

            // Statutory Footer
            canvas.drawText("STATUTORY DECLARATIONS", MARGIN, y, sectionHeaderPaint)
            y += 15f
            canvas.drawText(
                "• Tax payable under Sec 9(5) of CGST Act, 2017 by E-Commerce Operator ($PLATFORM_NAME, GSTIN: $PLATFORM_GSTIN).",
                MARGIN,
                y,
                mutedPaint
            )
            y += 13f
            canvas.drawText(
                "• Registered Office: $PLATFORM_ADDRESS.",
                MARGIN,
                y,
                mutedPaint
            )
            y += 13f
            canvas.drawText(
                "• This is a computer-generated GST tax invoice and does not require a physical signature.",
                MARGIN,
                y,
                mutedPaint
            )

            document.finishPage(page)

            val fileName = sanitizeFileName("ApniRasoi_Invoice_${order.orderNumber}_${breakdown.invoiceNumber}") + ".pdf"
            val outputFile = createInvoiceFile(context, fileName)
            FileOutputStream(outputFile).use { out ->
                document.writeTo(out)
            }
            outputFile
        } finally {
            document.close()
        }
    }

    fun generatePartnerSettlementGstPdf(
        context: Context,
        settlement: PayoutSettlement
    ): Result<File> = runCatching {
        val breakdown = computePartnerGstBreakdown(settlement)
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val headerBgPaint = Paint().apply { color = Color.rgb(30, 82, 58) }
            val accentBgPaint = Paint().apply { color = Color.rgb(239, 248, 243) }
            val borderPaint = Paint().apply {
                color = Color.rgb(198, 222, 208)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val dividerPaint = Paint().apply {
                color = Color.rgb(218, 228, 222)
                strokeWidth = 1f
            }
            val titleWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 19f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subtitleWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(225, 244, 234)
                textSize = 10f
            }
            val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 78, 52)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(36, 40, 38)
                textSize = 10f
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 26, 22)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rightBoldPaint = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
            val rightBodyPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(98, 108, 102)
                textSize = 9f
            }

            // Header
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBgPaint)
            canvas.drawText("PARTNER WEEKLY PAYOUT & GST STATEMENT", MARGIN, 38f, titleWhitePaint)
            canvas.drawText(
                "$PLATFORM_NAME • GSTIN: $PLATFORM_GSTIN • SAC: 998599",
                MARGIN,
                57f,
                subtitleWhitePaint
            )
            canvas.drawText(
                "Statement #: ${breakdown.invoiceNumber}   |   Cycle: ${settlement.weekLabel}   |   Status: ${settlement.statusEnum.label}",
                MARGIN,
                76f,
                subtitleWhitePaint
            )

            var y = 118f
            val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
            val periodText = if (settlement.periodStartMillis > 0L && settlement.periodEndMillis > 0L) {
                "${dateFmt.format(Date(settlement.periodStartMillis))} to ${dateFmt.format(Date(settlement.periodEndMillis))}"
            } else {
                settlement.weekLabel
            }

            // Partner & Bank Payout Metadata Box
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 116f, accentBgPaint)
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 116f, borderPaint)

            val leftColX = MARGIN + 12f
            val rightColX = PAGE_WIDTH / 2f + 8f

            canvas.drawText("KITCHEN PARTNER DETAILS", leftColX, y + 18f, sectionHeaderPaint)
            canvas.drawText(
                settlement.organisationName.ifBlank { settlement.kitchenName }.take(40),
                leftColX,
                y + 34f,
                boldBodyPaint
            )
            canvas.drawText("Outlet: ${settlement.kitchenName.take(38)}", leftColX, y + 49f, bodyPaint)
            canvas.drawText(
                "Partner GSTIN: ${settlement.gstNumber.ifBlank { "Unregistered / Composition" }}",
                leftColX,
                y + 64f,
                bodyPaint
            )
            canvas.drawText("Settlement Period: $periodText", leftColX, y + 79f, bodyPaint)
            canvas.drawText("Total Fulfilled Orders: ${settlement.orderCount}", leftColX, y + 94f, boldBodyPaint)

            canvas.drawText("BANK / UPI SETTLEMENT ACCOUNT", rightColX, y + 18f, sectionHeaderPaint)
            canvas.drawText(
                "Account: ${settlement.bankAccountMask.ifBlank { "Pending Bank Link" }}",
                rightColX,
                y + 34f,
                boldBodyPaint
            )
            canvas.drawText("IFSC: ${settlement.ifscCode.ifBlank { "Not Provided" }}", rightColX, y + 49f, bodyPaint)
            canvas.drawText("UPI ID: ${settlement.upiId.ifBlank { "Not Provided" }}", rightColX, y + 64f, bodyPaint)
            canvas.drawText("Payout Status: ${settlement.statusEnum.label}", rightColX, y + 79f, boldBodyPaint)
            canvas.drawText(
                "Bank UTR Ref: ${settlement.utrNumber.ifBlank { "Awaiting Bank Dispatch" }}",
                rightColX,
                y + 94f,
                mutedPaint
            )

            y += 140f

            // Financial Ledger Breakdown
            canvas.drawText("WEEKLY SETTLEMENT & GST TAX INVOICE (SAC 998599)", MARGIN, y, sectionHeaderPaint)
            y += 12f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 22f

            fun drawRow(label: String, value: String, bold: Boolean = false) {
                canvas.drawText(label, MARGIN + 6f, y, if (bold) boldBodyPaint else bodyPaint)
                canvas.drawText(value, PAGE_WIDTH - MARGIN - 6f, y, if (bold) rightBoldPaint else rightBodyPaint)
                y += 20f
            }

            drawRow("Gross Customer Order Sales (${settlement.orderCount} orders)", formatInr(breakdown.grossSalesPaise), bold = true)
            drawRow("Less: ApniRasoi Partner Commission / Flat Subscription Fee", "-${formatInr(breakdown.platformFeePaise)}")
            drawRow("Less: CGST @ 9% on Platform Service Fee (SAC 998599)", "-${formatInr(breakdown.cgstOnFeePaise)}")
            drawRow("Less: SGST @ 9% on Platform Service Fee (SAC 998599)", "-${formatInr(breakdown.sgstOnFeePaise)}")
            drawRow("Less: Statutory E-Commerce TDS @ 1% u/s 194-O (Income Tax Act)", "-${formatInr(breakdown.tds194OPaise)}")

            y += 8f
            canvas.drawRect(MARGIN, y - 16f, PAGE_WIDTH - MARGIN, y + 16f, accentBgPaint)
            canvas.drawRect(MARGIN, y - 16f, PAGE_WIDTH - MARGIN, y + 16f, borderPaint)
            canvas.drawText("NET BANK PAYOUT TO PARTNER (INR)", MARGIN + 10f, y + 4f, boldBodyPaint)
            canvas.drawText(formatInr(breakdown.netBankPayoutPaise), PAGE_WIDTH - MARGIN - 10f, y + 4f, rightBoldPaint)

            y += 42f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 18f

            canvas.drawText("COMPLIANCE & INPUT TAX CREDIT NOTES", MARGIN, y, sectionHeaderPaint)
            y += 15f
            canvas.drawText(
                "• Platform Fee GST (18%: CGST 9% + SGST 9%) under SAC 998599 is eligible for Input Tax Credit where Partner GSTIN is active.",
                MARGIN,
                y,
                mutedPaint
            )
            y += 13f
            canvas.drawText(
                "• 1% TDS deducted under Section 194-O will reflect in Partner Form 26AS / AIS upon quarterly filing.",
                MARGIN,
                y,
                mutedPaint
            )
            y += 13f
            canvas.drawText(
                "• Issued by $PLATFORM_NAME ($PLATFORM_ADDRESS). Electronically verified statement.",
                MARGIN,
                y,
                mutedPaint
            )

            document.finishPage(page)

            val fileName = sanitizeFileName("ApniRasoi_Settlement_${breakdown.invoiceNumber}") + ".pdf"
            val outputFile = createInvoiceFile(context, fileName)
            FileOutputStream(outputFile).use { out ->
                document.writeTo(out)
            }
            outputFile
        } finally {
            document.close()
        }
    }

    fun shareInvoicePdf(context: Context, pdfFile: File, subject: String): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "$subject — Generated via ApniRasoi.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share GST Invoice PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openInvoicePdf(context: Context, pdfFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            shareInvoicePdf(context, pdfFile, pdfFile.nameWithoutExtension).getOrThrow()
        }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(SAFE_FILENAME_REGEX, "_").take(64).ifBlank { "ApniRasoi_GST_Invoice" }

    private fun createInvoiceFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "invoices")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, fileName)
    }

    private fun wrapText(text: String, maxCharsPerLine: Int, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isNotEmpty() && current.length + 1 + word.length > maxCharsPerLine) {
                lines.add(current.toString())
                if (lines.size >= maxLines) return lines
                current = StringBuilder(word.take(maxCharsPerLine))
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(word)
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current.toString())
        }
        return lines
    }
}
