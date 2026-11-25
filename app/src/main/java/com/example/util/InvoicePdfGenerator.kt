package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.BusinessProfileEntity
import com.example.data.InvoiceWithItems
import java.io.File
import java.io.FileOutputStream

object InvoicePdfGenerator {
    // Standard A4 Page in points (72 dpi)
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 24f

    private val colorIndigoBand = Color.parseColor("#8C92DC")
    private val colorBorder = Color.parseColor("#7A8099")
    private val colorInk = Color.parseColor("#141726")
    private val colorMuted = Color.parseColor("#44495E")
    private val colorUpiGreen = Color.parseColor("#4CAF50")
    private val colorStampBg = Color.parseColor("#B0B5C4")
    private val colorStampInk = Color.parseColor("#25316D")

    fun generatePdfFile(
        context: Context,
        invoiceWithItems: InvoiceWithItems,
        profile: BusinessProfileEntity
    ): File {
        val invoice = invoiceWithItems.invoice
        val items = invoiceWithItems.sortedItems

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val contentLeft = MARGIN
        val contentRight = PAGE_WIDTH - MARGIN
        val contentWidth = contentRight - contentLeft
        val midX = contentLeft + contentWidth * 0.50f

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = colorBorder
            strokeWidth = 0.85f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val textBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10f
        }
        val textRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8.5f
        }
        val textWhiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 8.5f
        }

        // White page background
        fillPaint.color = Color.WHITE
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)

        var y = 32f

        // 1. Top "Sale Invoice" centered title
        textBold.textSize = 11.5f
        textBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Sale Invoice", PAGE_WIDTH / 2f, y, textBold)
        textBold.textAlign = Paint.Align.LEFT
        y += 10f

        val frameTop = y

        // 2. Seller Header Block (Left: Logo emblem, Right: Company details)
        val headerHeight = 68f
        canvas.drawRect(contentLeft, y, contentRight, y + headerHeight, borderPaint)

        // Draw custom logo if available or built-in stylized SV emblem
        drawCompanyLogo(
            canvas = canvas,
            logoPath = profile.logoPath,
            companyName = profile.companyName,
            left = contentLeft + 10f,
            top = y + 10f,
            size = 48f
        )

        // Right-aligned Company info
        val rightEdge = contentRight - 8f
        textBold.textAlign = Paint.Align.RIGHT
        textBold.textSize = 13f
        canvas.drawText(profile.companyName.uppercase(), rightEdge, y + 17f, textBold)

        textRegular.textAlign = Paint.Align.RIGHT
        textRegular.textSize = 8f
        textRegular.color = colorInk
        canvas.drawText(profile.addressLine, rightEdge, y + 30f, textRegular)
        val contactLine = buildString {
            if (profile.phone.isNotBlank()) append("Phone no.: ${profile.phone}")
            if (profile.email.isNotBlank()) {
                if (isNotEmpty()) append(" ")
                append("Email: ${profile.email}")
            }
        }
        canvas.drawText(contactLine, rightEdge, y + 42f, textRegular)
        val gstLine = buildString {
            if (profile.gstin.isNotBlank()) append("GSTIN: ${profile.gstin}")
            if (profile.stateName.isNotBlank()) {
                if (isNotEmpty()) append(", ")
                append("State: ${profile.stateName}")
            }
        }
        canvas.drawText(gstLine, rightEdge, y + 54f, textRegular)

        textBold.textAlign = Paint.Align.LEFT
        textRegular.textAlign = Paint.Align.LEFT
        y += headerHeight

        // 3. "Bill To" and "Invoice Details" Indigo Band
        val bandHeight = 16f
        fillPaint.color = colorIndigoBand
        canvas.drawRect(contentLeft, y, contentRight, y + bandHeight, fillPaint)
        canvas.drawRect(contentLeft, y, contentRight, y + bandHeight, borderPaint)

        textWhiteBold.textSize = 8.5f
        textWhiteBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Bill To", contentLeft + 6f, y + 11.5f, textWhiteBold)
        textWhiteBold.textAlign = Paint.Align.RIGHT
        canvas.drawText("Invoice Details", contentRight - 6f, y + 11.5f, textWhiteBold)
        textWhiteBold.textAlign = Paint.Align.LEFT
        y += bandHeight

        // 4. Client Info (Left) & Invoice Metadata (Right)
        val detailsHeight = 52f
        canvas.drawRect(contentLeft, y, midX, y + detailsHeight, borderPaint)
        canvas.drawRect(midX, y, contentRight, y + detailsHeight, borderPaint)

        textBold.textSize = 9.5f
        canvas.drawText(invoice.clientName.uppercase(), contentLeft + 6f, y + 14f, textBold)
        textRegular.textSize = 8f
        var clientTextY = y + 26f
        if (invoice.clientAddress.isNotBlank()) {
            canvas.drawText(invoice.clientAddress, contentLeft + 6f, clientTextY, textRegular)
            clientTextY += 11f
        }
        val clientSub = buildString {
            if (invoice.clientPhone.isNotBlank()) append("Ph: ${invoice.clientPhone}")
            if (invoice.clientGstin.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append("GSTIN: ${invoice.clientGstin}")
            }
        }
        if (clientSub.isNotBlank()) {
            canvas.drawText(clientSub, contentLeft + 6f, clientTextY, textRegular)
        }

        textRegular.textAlign = Paint.Align.RIGHT
        textRegular.textSize = 8f
        canvas.drawText("Invoice No.: ${invoice.invoiceNumber}", rightEdge, y + 12f, textRegular)
        canvas.drawText("Date: ${invoice.invoiceDate}", rightEdge, y + 23f, textRegular)
        canvas.drawText("Time: ${invoice.invoiceTime}", rightEdge, y + 34f, textRegular)
        canvas.drawText("PO date: ${invoice.poDate.ifBlank { invoice.invoiceDate }}", rightEdge, y + 45f, textRegular)
        textRegular.textAlign = Paint.Align.LEFT
        y += detailsHeight

        // 5. Line Items Table Columns
        // Columns: # (24pt), DESCRIPTION OF GOODS (200pt), HSN/SAC (65pt), Quantity (76pt), Price/Unit (86pt), Amount (96pt)
        val col1 = contentLeft + 24f
        val col2 = col1 + 200f
        val col3 = col2 + 65f
        val col4 = col3 + 76f
        val col5 = col4 + 86f
        val col6 = contentRight

        // Table Header Band
        fillPaint.color = colorIndigoBand
        canvas.drawRect(contentLeft, y, contentRight, y + bandHeight, fillPaint)
        canvas.drawRect(contentLeft, y, contentRight, y + bandHeight, borderPaint)

        textWhiteBold.textSize = 8f
        textWhiteBold.textAlign = Paint.Align.LEFT
        canvas.drawText("#", contentLeft + 4f, y + 11f, textWhiteBold)
        canvas.drawText("DESCRIPTION OF GOODS", col1 + 5f, y + 11f, textWhiteBold)
        canvas.drawText("HSN/ SAC", col2 + 5f, y + 11f, textWhiteBold)

        textWhiteBold.textAlign = Paint.Align.RIGHT
        canvas.drawText("Quantity", col4 - 5f, y + 11f, textWhiteBold)
        canvas.drawText("Price/ Unit", col5 - 5f, y + 11f, textWhiteBold)
        canvas.drawText("Amount", col6 - 5f, y + 11f, textWhiteBold)
        textWhiteBold.textAlign = Paint.Align.LEFT
        y += bandHeight

        val tableBodyTop = y

        // Render each item row
        items.forEachIndexed { index, item ->
            val hasWarranty = item.warrantyNote.isNotBlank()
            val rowHeight = if (hasWarranty) 24f else 15f

            textRegular.textSize = 8f
            textRegular.textAlign = Paint.Align.LEFT
            canvas.drawText("${index + 1}", contentLeft + 4f, y + 11f, textRegular)

            textBold.textSize = 8f
            textBold.textAlign = Paint.Align.LEFT
            canvas.drawText(item.description.uppercase(), col1 + 5f, y + 10.5f, textBold)

            if (hasWarranty) {
                textRegular.textSize = 7.4f
                textRegular.color = colorInk
                canvas.drawText(item.warrantyNote.uppercase(), col1 + 5f, y + 20.5f, textRegular)
            }

            textRegular.textSize = 8f
            canvas.drawText(item.hsnSac, col2 + 5f, y + 11f, textRegular)

            textRegular.textAlign = Paint.Align.RIGHT
            canvas.drawText("${item.quantity}", col4 - 5f, y + 11f, textRegular)
            canvas.drawText(CurrencyFormatter.formatRupees(item.unitPrice), col5 - 5f, y + 11f, textRegular)
            canvas.drawText(CurrencyFormatter.formatRupees(item.amount), col6 - 5f, y + 11f, textRegular)
            textRegular.textAlign = Paint.Align.LEFT

            y += rowHeight
        }

        // Pad minimum height if few items so table looks well-proportioned
        val minTableHeight = 140f
        if (y - tableBodyTop < minTableHeight) {
            y = tableBodyTop + minTableHeight
        }

        // Table Total Row
        val totalRowHeight = 16f
        canvas.drawRect(contentLeft, y, contentRight, y + totalRowHeight, borderPaint)
        textBold.textSize = 8.5f
        textBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Total", col1 + 5f, y + 11.5f, textBold)

        textBold.textAlign = Paint.Align.RIGHT
        canvas.drawText("${invoiceWithItems.totalQuantity}", col4 - 5f, y + 11.5f, textBold)
        canvas.drawText(CurrencyFormatter.formatRupees(invoice.subTotal), col6 - 5f, y + 11.5f, textBold)
        textBold.textAlign = Paint.Align.LEFT

        val tableBottom = y + totalRowHeight

        // Draw vertical column lines from tableBodyTop to tableBottom
        for (colX in listOf(contentLeft, col1, col2, col3, col4, col5, col6)) {
            canvas.drawLine(colX, tableBodyTop - bandHeight, colX, tableBottom, borderPaint)
        }
        y = tableBottom

        // 6. Amounts Summary (Right Half) & Blank/Invoice Amount in Words (Left Half)
        val amountsStartTop = y

        // Right Half: "Amounts" Indigo Header
        fillPaint.color = colorIndigoBand
        canvas.drawRect(midX, y, contentRight, y + bandHeight, fillPaint)
        canvas.drawRect(midX, y, contentRight, y + bandHeight, borderPaint)
        textWhiteBold.textSize = 8.5f
        textWhiteBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Amounts", midX + 6f, y + 11.5f, textWhiteBold)
        y += bandHeight

        val summaryRows = mutableListOf<Triple<String, String, Boolean>>()
        summaryRows.add(Triple("Sub Total", CurrencyFormatter.formatRupees(invoice.subTotal), false))
        if (invoice.gstEnabled) {
            val halfRate = invoice.gstRate / 2.0
            summaryRows.add(
                Triple(
                    "CGST (${formatPercent(halfRate)}%)",
                    CurrencyFormatter.formatRupees(invoice.cgstAmount),
                    false
                )
            )
            summaryRows.add(
                Triple(
                    "SGST (${formatPercent(halfRate)}%)",
                    CurrencyFormatter.formatRupees(invoice.sgstAmount),
                    false
                )
            )
        }
        summaryRows.add(Triple("Total", CurrencyFormatter.formatRupees(invoice.totalAmount), true))
        summaryRows.add(Triple("Received", CurrencyFormatter.formatRupees(invoice.receivedAmount), false))
        summaryRows.add(Triple("Balance", CurrencyFormatter.formatRupees(invoice.balanceAmount), false))

        val summaryRowH = 15.5f
        summaryRows.forEach { (label, valStr, isBoldRow) ->
            canvas.drawRect(midX, y, contentRight, y + summaryRowH, borderPaint)
            val paintToUse = if (isBoldRow) textBold else textRegular
            paintToUse.textSize = 8.5f
            paintToUse.textAlign = Paint.Align.LEFT
            canvas.drawText(label, midX + 6f, y + 11f, paintToUse)
            paintToUse.textAlign = Paint.Align.RIGHT
            canvas.drawText(valStr, contentRight - 6f, y + 11f, paintToUse)
            paintToUse.textAlign = Paint.Align.LEFT
            y += summaryRowH
        }

        // Border around left area above Amount in Words
        canvas.drawRect(contentLeft, amountsStartTop, midX, y, borderPaint)

        // 7. "Invoice Amount In Words" Section (Left Half) + Empty paired cell (Right Half)
        val wordsBandTop = y
        fillPaint.color = colorIndigoBand
        canvas.drawRect(contentLeft, wordsBandTop, midX, wordsBandTop + bandHeight, fillPaint)
        canvas.drawRect(contentLeft, wordsBandTop, midX, wordsBandTop + bandHeight, borderPaint)
        textWhiteBold.textSize = 8.2f
        textWhiteBold.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "Invoice Amount In Words",
            (contentLeft + midX) / 2f,
            wordsBandTop + 11.5f,
            textWhiteBold
        )
        textWhiteBold.textAlign = Paint.Align.LEFT

        val wordsValueHeight = 20f
        val wordsBottom = wordsBandTop + bandHeight + wordsValueHeight
        canvas.drawRect(contentLeft, wordsBandTop + bandHeight, midX, wordsBottom, borderPaint)
        canvas.drawRect(midX, wordsBandTop, contentRight, wordsBottom, borderPaint)

        textRegular.textSize = 8f
        textRegular.textAlign = Paint.Align.CENTER
        val amountWords = IndianRupeeWords.toWords(invoice.totalAmount)
        canvas.drawText(
            amountWords,
            (contentLeft + midX) / 2f,
            wordsBandTop + bandHeight + 13.5f,
            textRegular
        )
        textRegular.textAlign = Paint.Align.LEFT
        y = wordsBottom

        // 8. Footer: Bank Details + UPI QR (Left Half) and Authorized Signatory (Right Half)
        val footerHeight = 110f
        // Left header band: "Bank Details"
        fillPaint.color = colorIndigoBand
        canvas.drawRect(contentLeft, y, midX, y + bandHeight, fillPaint)
        canvas.drawRect(contentLeft, y, midX, y + bandHeight, borderPaint)
        textWhiteBold.textSize = 8.5f
        canvas.drawText("Bank Details", contentLeft + 6f, y + 11.5f, textWhiteBold)

        // Left & Right Footer Boxes
        canvas.drawRect(contentLeft, y + bandHeight, midX, y + footerHeight, borderPaint)
        canvas.drawRect(midX, y, contentRight, y + footerHeight, borderPaint)

        // Draw QR Code on Left
        val qrSize = 62f
        val qrLeft = contentLeft + 8f
        val qrTop = y + bandHeight + 8f
        val qrBitmap = UpiQrGenerator.generateQrBitmap(
            upiId = profile.upiId,
            payeeName = profile.companyName,
            amount = invoice.balanceAmount.takeIf { it > 0.01 } ?: invoice.totalAmount,
            transactionNote = "Inv ${invoice.invoiceNumber}",
            sizePx = 240
        )
        if (qrBitmap != null) {
            canvas.drawBitmap(
                qrBitmap,
                null,
                RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                null
            )
        }

        // Small "UPI | Scan to Pay" badge under QR
        textBold.textSize = 6.5f
        textBold.color = colorInk
        canvas.drawText("UPI", qrLeft + 2f, qrTop + qrSize + 10f, textBold)
        fillPaint.color = colorUpiGreen
        canvas.drawRect(qrLeft + 18f, qrTop + qrSize + 2f, qrLeft + qrSize, qrTop + qrSize + 12f, fillPaint)
        textWhiteBold.textSize = 5.5f
        canvas.drawText("SCAN TO PAY", qrLeft + 21f, qrTop + qrSize + 9f, textWhiteBold)

        // Bank Details text next to QR
        val bankTextX = qrLeft + qrSize + 8f
        var bankTextY = qrTop + 10f
        textRegular.textSize = 7.6f
        textRegular.color = colorInk
        canvas.drawText("Name: ${profile.bankName}", bankTextX, bankTextY, textRegular)
        bankTextY += 14f
        canvas.drawText("Account No.: ${profile.accountNumber}", bankTextX, bankTextY, textRegular)
        bankTextY += 14f
        canvas.drawText("IFSC code: ${profile.ifscCode}", bankTextX, bankTextY, textRegular)
        bankTextY += 14f
        canvas.drawText("Account Holder's Name: ${profile.accountHolderName}", bankTextX, bankTextY, textRegular)

        // Right Half: "For: <COMPANY NAME>" + Stamp + "Authorized Signatory"
        val rightCenterX = (midX + contentRight) / 2f
        textRegular.textSize = 8f
        textRegular.textAlign = Paint.Align.CENTER
        canvas.drawText("For: ${profile.companyName.uppercase()}", rightCenterX, y + 14f, textRegular)

        drawSignatureOrStamp(
            canvas = canvas,
            signaturePath = profile.signaturePath,
            companyName = profile.companyName,
            addressLine = profile.addressLine,
            centerX = rightCenterX,
            top = y + 26f
        )

        textBold.textSize = 8f
        textBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Authorized Signatory", rightCenterX, y + 90f, textBold)
        textBold.textAlign = Paint.Align.LEFT
        textRegular.textAlign = Paint.Align.LEFT

        // Outer border around entire invoice document
        canvas.drawRect(contentLeft, frameTop, contentRight, y + footerHeight, borderPaint)

        pdfDocument.finishPage(page)

        val invoicesDir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeNumber = invoice.invoiceNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(invoicesDir, "Sale_Invoice_$safeNumber.pdf")
        FileOutputStream(outFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return outFile
    }

    fun sharePdfFile(context: Context, pdfFile: File, invoiceNumber: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sale Invoice #$invoiceNumber")
            putExtra(
                Intent.EXTRA_TEXT,
                "Please find attached Sale Invoice #$invoiceNumber from Sentinel Vision Security Systems."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Sale Invoice #$invoiceNumber").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun drawCompanyLogo(
        canvas: Canvas,
        logoPath: String?,
        companyName: String,
        left: Float,
        top: Float,
        size: Float
    ) {
        val customBitmap = logoPath?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }
        if (customBitmap != null) {
            canvas.drawBitmap(customBitmap, null, RectF(left, top, left + size, top + size), null)
            return
        }

        // Default sharp geometric monogram matching the sample's emblem style
        val initials = companyName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "SV" }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.color = colorInk

        // Bold initials
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        paint.textSize = 22f
        canvas.drawText(initials, left + 2f, top + 24f, paint)

        // Accent line & sub-caption
        paint.color = colorIndigoBand
        canvas.drawRect(left + 2f, top + 28f, left + 46f, top + 31f, paint)

        paint.color = colorInk
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 6.5f
        canvas.drawText("SECURITY", left + 2f, top + 40f, paint)
        paint.textSize = 5.2f
        canvas.drawText("-SYSTEMS-", left + 6f, top + 47f, paint)
    }

    private fun drawSignatureOrStamp(
        canvas: Canvas,
        signaturePath: String?,
        companyName: String,
        addressLine: String,
        centerX: Float,
        top: Float
    ) {
        val customBitmap = signaturePath?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }
        val stampW = 92f
        val stampH = 42f
        val rect = RectF(centerX - stampW / 2f, top, centerX + stampW / 2f, top + stampH)

        if (customBitmap != null) {
            canvas.drawBitmap(customBitmap, null, rect, null)
            return
        }

        // Draw realistic rectangular rubber stamp + cursive signature block like the sample invoice
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.color = colorStampBg
        canvas.drawRect(rect, paint)

        paint.color = colorStampInk
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.textSize = 8f
        paint.textAlign = Paint.Align.CENTER
        val shortName = companyName.take(22).uppercase()
        canvas.drawText(shortName, centerX, top + 12f, paint)

        paint.textSize = 6.2f
        val shortLoc = addressLine.take(22).uppercase()
        canvas.drawText(shortLoc, centerX, top + 21f, paint)

        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        paint.textSize = 11f
        canvas.drawText("SentinelSign", centerX, top + 35f, paint)
    }

    private fun formatPercent(rate: Double): String {
        return if (rate % 1.0 == 0.0) {
            rate.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", rate)
        }
    }
}
