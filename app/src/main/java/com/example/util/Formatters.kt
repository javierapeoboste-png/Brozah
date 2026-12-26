package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.firebase.Timestamp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val chileLocale = Locale.forLanguageTag("es-CL")
private val santiagoTz = TimeZone.getTimeZone("America/Santiago")

fun formatClp(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(chileLocale).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    val absFormatted = nf.format(kotlin.math.abs(amount))
    return if (amount < 0) "-$$absFormatted" else "$$absFormatted"
}

fun formatClp(amount: Int): String = formatClp(amount.toLong())

fun formatChileDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd/MM/yyyy", chileLocale).apply { timeZone = santiagoTz }
    return sdf.format(date)
}

fun formatChileDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", chileLocale).apply { timeZone = santiagoTz }
    return sdf.format(date)
}

fun formatChileDate(epochMillis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", chileLocale).apply { timeZone = santiagoTz }
    return sdf.format(Date(epochMillis))
}

fun generateQrBitmap(content: String, sizePx: Int = 260): Bitmap? {
    return try {
        val bitMatrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        bmp
    } catch (_: Exception) {
        null
    }
}

fun generateBarcodeBitmap(content: String, widthPx: Int = 420, heightPx: Int = 100): Bitmap? {
    if (content.isBlank()) return null
    return try {
        val bitMatrix = MultiFormatWriter().encode(content, BarcodeFormat.CODE_128, widthPx, heightPx)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        for (x in 0 until widthPx) {
            for (y in 0 until heightPx) {
                bmp.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        bmp
    } catch (_: Exception) {
        null
    }
}
