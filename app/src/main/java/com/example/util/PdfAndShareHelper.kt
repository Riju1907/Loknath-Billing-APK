package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.InvoiceWithItems
import com.example.data.local.PaymentEntity
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfAndShareHelper {

    private const val A4_WIDTH = 595 // points (72 dpi)
    private const val A4_HEIGHT = 842 // points

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun generateInvoicePdf(
        context: Context,
        settings: BusinessSettingsEntity,
        invoiceWithItems: InvoiceWithItems
    ): File {
        val inv = invoiceWithItems.invoice
        val items = invoiceWithItems.items
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c: Canvas = page.canvas

        // Pure crisp white background for clean black-and-white HP Smart Tank 515 printing
        c.drawColor(Color.WHITE)

        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val thinLine = Paint().apply {
            color = Color.DKGRAY
            strokeWidth = 0.6f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        val boldLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
        }
        val textRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        val boldRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val headerFill = Paint().apply {
            color = Color.rgb(240, 240, 240)
            style = Paint.Style.FILL
        }

        val left = 28f
        val right = A4_WIDTH - 28f
        var y = 30f

        // Outer box
        c.drawRect(left, 24f, right, A4_HEIGHT - 24f, borderPaint)

        // Tax Invoice / Cash Memo Label
        val docLabel = if (settings.gstin.isNotBlank()) "TAX INVOICE / CASH MEMO" else "INVOICE / CASH MEMO"
        c.drawRect(left, 24f, right, 44f, headerFill)
        c.drawLine(left, 44f, right, 44f, borderPaint)
        c.drawText(docLabel, A4_WIDTH / 2f, 38f, Paint(boldLeft).apply { textAlign = Paint.Align.CENTER; textSize = 10f })

        // Business Header
        y = 66f
        c.drawText(settings.businessName.ifBlank { "JAY BABA LOKNATH FOOD PRODUCTS" }, A4_WIDTH / 2f, y, titlePaint)
        y += 14f
        if (settings.tagline.isNotBlank()) {
            c.drawText(settings.tagline, A4_WIDTH / 2f, y, subCenter)
            y += 12f
        }
        if (settings.address.isNotBlank()) {
            c.drawText(settings.address, A4_WIDTH / 2f, y, subCenter)
            y += 12f
        }
        val contactLine = buildString {
            if (settings.phone.isNotBlank()) append("Phone: ${settings.phone}")
            if (settings.email.isNotBlank()) {
                if (isNotEmpty()) append("  |  ")
                append("Email: ${settings.email}")
            }
        }
        if (contactLine.isNotBlank()) {
            c.drawText(contactLine, A4_WIDTH / 2f, y, subCenter)
            y += 12f
        }
        val taxLine = buildString {
            if (settings.gstin.isNotBlank()) append("GSTIN: ${settings.gstin}")
            if (settings.stateName.isNotBlank()) {
                if (isNotEmpty()) append("  |  ")
                append("State: ${settings.stateName} (${settings.stateCode})")
            }
        }
        if (taxLine.isNotBlank()) {
            c.drawText(taxLine, A4_WIDTH / 2f, y, subCenter)
            y += 10f
        }

        y += 4f
        c.drawLine(left, y, right, y, borderPaint)

        // Bill To & Invoice Metadata split box
        val midX = 335f
        val infoTop = y
        val infoBottom = y + 72f
        c.drawLine(midX, infoTop, midX, infoBottom, borderPaint)

        // Left: Customer details
        var ly = infoTop + 14f
        c.drawText("BILL TO (CUSTOMER DETAILS)", left + 8f, ly, boldLeft)
        ly += 14f
        c.drawText("Name: ${inv.customerName}", left + 8f, ly, boldLeft)
        ly += 13f
        if (inv.customerPhone.isNotBlank()) {
            c.drawText("Mobile: ${inv.customerPhone}", left + 8f, ly, textLeft)
            ly += 12f
        }
        if (inv.customerAddress.isNotBlank()) {
            val addr = if (inv.customerAddress.length > 52) inv.customerAddress.take(52) + "..." else inv.customerAddress
            c.drawText("Addr: $addr", left + 8f, ly, textLeft)
            ly += 12f
        }
        if (inv.customerGstin.isNotBlank()) {
            c.drawText("GSTIN: ${inv.customerGstin}", left + 8f, ly, textLeft)
        }

        // Right: Invoice metadata
        var ry = infoTop + 14f
        c.drawText("Invoice No.:", midX + 8f, ry, boldLeft)
        c.drawText(inv.invoiceNumber, right - 8f, ry, boldRight)
        ry += 14f
        c.drawText("Invoice Date:", midX + 8f, ry, textLeft)
        c.drawText(Formatters.formatDateNumeric(inv.invoiceDate), right - 8f, ry, textRight)
        ry += 14f
        c.drawText("Payment Mode:", midX + 8f, ry, textLeft)
        c.drawText(inv.paymentMode, right - 8f, ry, textRight)
        ry += 14f
        c.drawText("Supply Type:", midX + 8f, ry, textLeft)
        c.drawText(if (inv.supplyType == "INTER_STATE") "Inter-State (IGST)" else "Intra-State (CGST+SGST)", right - 8f, ry, textRight)

        y = infoBottom
        c.drawLine(left, y, right, y, borderPaint)

        // Item Table Header
        val colSl = left
        val colName = left + 26f
        val colHsn = left + 196f
        val colQty = left + 244f
        val colUnit = left + 280f
        val colRate = left + 314f
        val colDisc = left + 368f
        val colGst = left + 414f
        val colAmt = right

        val thTop = y
        val thBottom = y + 22f
        c.drawRect(left, thTop, right, thBottom, headerFill)
        c.drawLine(left, thBottom, right, thBottom, borderPaint)
        val thTextY = thTop + 14f
        c.drawText("Sl", colSl + 5f, thTextY, boldLeft)
        c.drawText("Product Name", colName + 4f, thTextY, boldLeft)
        c.drawText("HSN", colHsn + 3f, thTextY, boldLeft)
        c.drawText("Qty", colQty + 4f, thTextY, boldLeft)
        c.drawText("Unit", colUnit + 2f, thTextY, boldLeft)
        c.drawText("Rate", colRate + 26f, thTextY, Paint(boldRight))
        c.drawText("Disc%", colDisc + 40f, thTextY, Paint(boldRight))
        c.drawText("GST%", colGst + 36f, thTextY, Paint(boldRight))
        c.drawText("Amount", colAmt - 6f, thTextY, boldRight)

        y = thBottom
        val rowHeight = 20f
        val tableMinBottom = 560f
        items.forEachIndexed { idx, item ->
            if (y + rowHeight > tableMinBottom + 40f) return@forEachIndexed
            val rowY = y + 14f
            c.drawText("${idx + 1}", colSl + 5f, rowY, textLeft)
            val name = if (item.productName.length > 30) item.productName.take(29) + "…" else item.productName
            c.drawText(name, colName + 4f, rowY, textLeft)
            c.drawText(item.hsnCode.ifBlank { "-" }, colHsn + 3f, rowY, textLeft)
            c.drawText(Formatters.formatQty(item.qty), colQty + 4f, rowY, textLeft)
            c.drawText(item.unit, colUnit + 2f, rowY, textLeft)
            c.drawText(String.format("%.2f", item.rate), colDisc - 4f, rowY, textRight)
            c.drawText(if (item.discountPercent > 0) "${Formatters.formatQty(item.discountPercent)}%" else "-", colGst - 4f, rowY, textRight)
            c.drawText("${Formatters.formatQty(item.gstRate)}%", colGst + 40f, rowY, textRight)
            c.drawText(String.format("%.2f", item.lineTotal), colAmt - 6f, rowY, textRight)
            y += rowHeight
            c.drawLine(left, y, right, y, Paint().apply { color = Color.LTGRAY; strokeWidth = 0.5f })
        }
        val tableBottom = maxOf(y, tableMinBottom)
        // Column verticals
        listOf(colName, colHsn, colQty, colUnit, colRate, colDisc, colGst, colGst + 46f).forEach { cx ->
            c.drawLine(cx, thTop, cx, tableBottom, thinLine)
        }
        c.drawLine(left, tableBottom, right, tableBottom, borderPaint)

        // Totals section
        val totSplitX = 335f
        val totBottom = tableBottom + 132f
        c.drawLine(totSplitX, tableBottom, totSplitX, totBottom, borderPaint)

        // Left side: Amount in words & Payment info
        var wY = tableBottom + 16f
        c.drawText("AMOUNT IN WORDS:", left + 8f, wY, boldLeft)
        wY += 13f
        val words = Formatters.amountInWords(inv.grandTotal)
        drawWrappedText(c, words, left + 8f, wY, totSplitX - left - 16f, 12f, textLeft)
        wY += 40f
        if (settings.upiId.isNotBlank()) {
            c.drawText("UPI ID: ${settings.upiId}", left + 8f, wY, boldLeft)
            wY += 13f
        }
        if (settings.bankDetails.isNotBlank()) {
            c.drawText("Bank Details:", left + 8f, wY, boldLeft)
            wY += 12f
            drawWrappedText(c, settings.bankDetails, left + 8f, wY, totSplitX - left - 16f, 11f, textLeft)
        }

        // Right side: Breakdown table
        var tY = tableBottom + 15f
        fun drawTotalLine(label: String, value: String, bold: Boolean = false) {
            c.drawText(label, totSplitX + 8f, tY, if (bold) boldLeft else textLeft)
            c.drawText(value, right - 8f, tY, if (bold) boldRight else textRight)
            tY += 13.5f
        }
        drawTotalLine("Subtotal:", Formatters.formatCurrency(inv.subtotal))
        if (inv.totalDiscount > 0.0) {
            drawTotalLine("Discount:", "-${Formatters.formatCurrency(inv.totalDiscount)}")
        }
        drawTotalLine("Taxable Value:", Formatters.formatCurrency(inv.totalTaxable))
        if (inv.supplyType == "INTER_STATE") {
            drawTotalLine("IGST:", Formatters.formatCurrency(inv.igstAmount))
        } else {
            drawTotalLine("CGST:", Formatters.formatCurrency(inv.cgstAmount))
            drawTotalLine("SGST:", Formatters.formatCurrency(inv.sgstAmount))
        }
        if (inv.roundOff != 0.0) {
            drawTotalLine("Round Off:", String.format("%+.2f", inv.roundOff))
        }
        c.drawLine(totSplitX, tY - 8f, right, tY - 8f, borderPaint)
        tY += 2f
        drawTotalLine("GRAND TOTAL:", Formatters.formatCurrency(inv.grandTotal), bold = true)
        drawTotalLine("Previous Due:", Formatters.formatCurrency(inv.previousDue))
        drawTotalLine("Amount Received:", Formatters.formatCurrency(inv.amountReceived))
        drawTotalLine("Remaining Balance:", Formatters.formatCurrency(inv.remainingBalance), bold = true)

        c.drawLine(left, totBottom, right, totBottom, borderPaint)

        // Terms & Signatures
        val sigTop = totBottom + 14f
        c.drawText("Terms & Conditions:", left + 8f, sigTop, boldLeft)
        drawWrappedText(c, settings.termsAndConditions, left + 8f, sigTop + 12f, 260f, 11f, Paint(textLeft).apply { textSize = 8f })

        val sigLineY = A4_HEIGHT - 56f
        c.drawLine(left + 20f, sigLineY, left + 180f, sigLineY, borderPaint)
        c.drawText("Customer Signature", left + 100f, sigLineY + 13f, subCenter)

        c.drawText("For ${settings.businessName.ifBlank { "JAY BABA LOKNATH FOOD PRODUCTS" }}", right - 110f, sigLineY - 34f, Paint(boldLeft).apply { textAlign = Paint.Align.CENTER; textSize = 8f })
        c.drawLine(right - 190f, sigLineY, right - 20f, sigLineY, borderPaint)
        c.drawText("Authorized Signature", right - 105f, sigLineY + 13f, subCenter)

        doc.finishPage(page)

        val safeNo = inv.invoiceNumber.replace("/", "_")
        val outFile = File(exportsDir(context), "Invoice_$safeNo.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateReceiptPdf(
        context: Context,
        settings: BusinessSettingsEntity,
        payment: PaymentEntity,
        updatedBalance: Double?
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val border = Paint().apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 1f }
        val boldCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textSize = 16f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 10.5f }

        c.drawRect(36f, 36f, A4_WIDTH - 36f, 390f, border)
        c.drawText(settings.businessName.ifBlank { "JAY BABA LOKNATH FOOD PRODUCTS" }, A4_WIDTH / 2f, 70f, boldCenter)
        c.drawText("PAYMENT RECEIPT", A4_WIDTH / 2f, 92f, Paint(bold).apply { textAlign = Paint.Align.CENTER; textSize = 12f })
        c.drawLine(36f, 106f, A4_WIDTH - 36f, 106f, border)

        var y = 132f
        c.drawText("Receipt No.: ${payment.receiptNumber}", 54f, y, bold)
        c.drawText("Date: ${Formatters.formatDateNumeric(payment.paymentDate)}", A4_WIDTH - 54f, y, Paint(text).apply { textAlign = Paint.Align.RIGHT })
        y += 26f
        c.drawText("Received With Thanks From: ${payment.customerName}", 54f, y, text)
        y += 24f
        c.drawText("Amount Received: ${Formatters.formatCurrency(payment.amount)}", 54f, y, bold)
        y += 22f
        c.drawText("In Words: ${Formatters.amountInWords(payment.amount)}", 54f, y, text)
        y += 22f
        c.drawText("Payment Mode: ${payment.paymentMode}" + if (payment.referenceNo.isNotBlank()) "  |  Ref: ${payment.referenceNo}" else "", 54f, y, text)
        y += 22f
        if (updatedBalance != null) {
            c.drawText("Updated Customer Balance: ${Formatters.formatCurrency(updatedBalance)}", 54f, y, bold)
            y += 22f
        }
        if (payment.notes.isNotBlank()) {
            c.drawText("Notes: ${payment.notes}", 54f, y, text)
        }

        c.drawLine(A4_WIDTH - 210f, 345f, A4_WIDTH - 54f, 345f, border)
        c.drawText("Authorized Signature", A4_WIDTH - 132f, 362f, Paint(text).apply { textAlign = Paint.Align.CENTER })

        doc.finishPage(page)
        val safeNo = payment.receiptNumber.replace("/", "_")
        val outFile = File(exportsDir(context), "Receipt_$safeNo.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateReportPdf(
        context: Context,
        title: String,
        subtitle: String,
        businessName: String,
        rows: List<Pair<String, String>>
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val boldCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textSize = 15f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        }
        val boldLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val textLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f }
        val textRight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f; textAlign = Paint.Align.RIGHT }
        val line = Paint().apply { color = Color.DKGRAY; strokeWidth = 0.6f }

        c.drawText(businessName, A4_WIDTH / 2f, 44f, boldCenter)
        c.drawText(title, A4_WIDTH / 2f, 64f, Paint(boldLeft).apply { textAlign = Paint.Align.CENTER; textSize = 12f })
        c.drawText(subtitle, A4_WIDTH / 2f, 80f, Paint(textLeft).apply { textAlign = Paint.Align.CENTER; textSize = 9f })
        c.drawLine(36f, 92f, A4_WIDTH - 36f, 92f, line)

        var y = 114f
        rows.forEach { (label, value) ->
            if (y > A4_HEIGHT - 48f) return@forEach
            val safeLabel = if (label.length > 62) label.take(62) + "…" else label
            c.drawText(safeLabel, 40f, y, if (label.startsWith("TOTAL")) boldLeft else textLeft)
            c.drawText(value, A4_WIDTH - 40f, y, if (label.startsWith("TOTAL")) Paint(boldLeft).apply { textAlign = Paint.Align.RIGHT } else textRight)
            y += 18f
            c.drawLine(40f, y - 5f, A4_WIDTH - 40f, y - 5f, Paint().apply { color = Color.LTGRAY; strokeWidth = 0.4f })
        }

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        for (word in words) {
            val testLine = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(testLine) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                line = word
                y += lineHeight
            } else {
                line = testLine
            }
        }
        if (line.isNotEmpty()) canvas.drawText(line, x, y, paint)
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: run {
            Toast.makeText(context, "Print service unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String, text: String, preferWhatsApp: Boolean = false) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (preferWhatsApp) {
                setPackage("com.whatsapp")
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            intent.setPackage(null)
            context.startActivity(Intent.createChooser(intent, subject))
        }
    }

    fun openWhatsAppMessage(context: Context, phone: String, message: String) {
        val digits = phone.filter { it.isDigit() }
        val normalized = when {
            digits.length == 10 -> "91$digits"
            else -> digits
        }
        val encoded = Uri.encode(message)
        val uri = Uri.parse(
            if (normalized.isNotBlank()) "https://wa.me/$normalized?text=$encoded"
            else "https://wa.me/?text=$encoded"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
        }
    }

    fun openSmsComposer(context: Context, phone: String, message: String) {
        val uri = Uri.parse("smsto:${phone.filter { it.isDigit() || it == '+' }}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No SMS app found on device", Toast.LENGTH_SHORT).show()
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Cannot open dialer", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveCsvCacheFile(context: Context, filename: String, content: String): File {
        val file = File(exportsDir(context), filename)
        file.writeText(content)
        return file
    }

    fun buildInvoiceMessage(settings: BusinessSettingsEntity, iwi: InvoiceWithItems): String {
        val inv = iwi.invoice
        return buildString {
            appendLine("*${settings.businessName}*")
            appendLine("Invoice No: ${inv.invoiceNumber}")
            appendLine("Date: ${Formatters.formatDateNumeric(inv.invoiceDate)}")
            appendLine("Customer: ${inv.customerName}")
            appendLine("Grand Total: ${Formatters.formatCurrency(inv.grandTotal)}")
            appendLine("Received: ${Formatters.formatCurrency(inv.amountReceived)}")
            appendLine("Balance Due: ${Formatters.formatCurrency(inv.remainingBalance)}")
            if (settings.upiId.isNotBlank() && inv.remainingBalance > 0) {
                appendLine("Pay via UPI: ${settings.upiId}")
            }
            appendLine("Thank you for your business!")
        }
    }

    fun buildReminderMessage(settings: BusinessSettingsEntity, customerName: String, balance: Double): String {
        return buildString {
            appendLine("Namaskar $customerName,")
            appendLine("Friendly payment reminder from *${settings.businessName}*.")
            appendLine("Your outstanding balance is *${Formatters.formatCurrency(balance)}*.")
            if (settings.upiId.isNotBlank()) {
                appendLine("UPI ID: ${settings.upiId}")
            }
            if (settings.phone.isNotBlank()) {
                appendLine("Contact: ${settings.phone}")
            }
            appendLine("Please ignore if already paid. Thank you!")
        }
    }
}
