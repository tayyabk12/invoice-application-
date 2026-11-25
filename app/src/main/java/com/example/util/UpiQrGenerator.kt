package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object UpiQrGenerator {

    fun buildUpiUri(
        upiId: String,
        payeeName: String,
        amount: Double?,
        transactionNote: String
    ): String {
        val cleanUpi = upiId.trim().ifEmpty { "sentinelvision@sbi" }
        val cleanName = payeeName.trim().ifEmpty { "Sentinel Vision" }
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", cleanName)
            .appendQueryParameter("cu", "INR")

        if (amount != null && amount > 0.01) {
            builder.appendQueryParameter("am", String.format(java.util.Locale.US, "%.2f", amount))
        }
        if (transactionNote.isNotBlank()) {
            builder.appendQueryParameter("tn", transactionNote.trim())
        }
        return builder.build().toString()
    }

    fun generateQrBitmap(
        upiId: String,
        payeeName: String,
        amount: Double?,
        transactionNote: String = "CCTV Invoice Payment",
        sizePx: Int = 360
    ): Bitmap? {
        val content = buildUpiUri(upiId, payeeName, amount, transactionNote)
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (e: Exception) {
            null
        }
    }
}
