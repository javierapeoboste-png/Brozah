package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Sale
import com.example.data.model.StoreConfig
import java.io.File
import java.io.FileOutputStream

object ExportManager {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun buildReceiptPdf(context: Context, sale: Sale, config: StoreConfig): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(380, 680, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141714")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#222222")
            textSize = 10f
            textAlign = Paint.Align.LEFT
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141714")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 24
        val logoRaw = BitmapFactory.decodeResource(context.resources, R.drawable.azah_logo)
        if (logoRaw != null) {
            val targetW = 150
            val targetH = ((logoRaw.height.toFloat() / logoRaw.width.toFloat()) * targetW).toInt().coerceAtLeast(36)
            val left = (380 - targetW) / 2
            canvas.drawBitmap(logoRaw, null, Rect(left, y, left + targetW, y + targetH), null)
            y += targetH + 14
        } else {
            canvas.drawText("AZAH", 190f, y + 14f, titlePaint)
            y += 28
        }

        canvas.drawText(config.razonSocial.ifBlank { "AZAH Tiendas por Departamento" }, 190f, y.toFloat(), titlePaint)
        y += 15
        val subCenter = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f }
        canvas.drawText("RUT: ${config.rutEmpresa.ifBlank { "77.450.210-4" }}", 190f, y.toFloat(), subCenter)
        y += 13
        canvas.drawText("Sucursal: ${sale.branchNombre}", 190f, y.toFloat(), subCenter)
        y += 16
        canvas.drawLine(24f, y.toFloat(), 356f, y.toFloat(), linePaint)
        y += 16

        canvas.drawText("BOLETA ELECTRÓNICA N° ${sale.folio}", 190f, y.toFloat(), titlePaint)
        y += 16
        canvas.drawText("Fecha: ${formatChileDateTime(sale.createdAt)}", 24f, y.toFloat(), bodyPaint)
        y += 14
        canvas.drawText("Vendedor: ${sale.vendedorNombre}", 24f, y.toFloat(), bodyPaint)
        y += 14
        canvas.drawText("Cliente: ${sale.clienteNombre}", 24f, y.toFloat(), bodyPaint)
        y += 14
        canvas.drawText("Medio de pago: ${sale.medioPago}", 24f, y.toFloat(), bodyPaint)
        y += 12
        canvas.drawLine(24f, y.toFloat(), 356f, y.toFloat(), linePaint)
        y += 16

        val boldBody = Paint(bodyPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        canvas.drawText("DETALLE DE COMPRA (${sale.itemsCount} ítem(s))", 24f, y.toFloat(), boldBody)
        y += 16

        sale.itemsResumen.split(" | ").forEach { line ->
            val clipped = if (line.length > 52) line.take(49) + "..." else line
            canvas.drawText(clipped, 24f, y.toFloat(), bodyPaint)
            y += 14
            if (y > 490) return@forEach
        }

        y += 6
        canvas.drawLine(24f, y.toFloat(), 356f, y.toFloat(), linePaint)
        y += 18

        canvas.drawText("Monto Neto", 24f, y.toFloat(), bodyPaint)
        canvas.drawText(formatClp(sale.subtotalNeto), 356f, y.toFloat(), rightPaint)
        y += 15
        canvas.drawText("IVA (${sale.ivaPct}%)", 24f, y.toFloat(), bodyPaint)
        canvas.drawText(formatClp(sale.ivaMonto), 356f, y.toFloat(), rightPaint)
        y += 15
        if (sale.descuentoTotal > 0) {
            canvas.drawText("Descuento aplicado", 24f, y.toFloat(), bodyPaint)
            canvas.drawText("-${formatClp(sale.descuentoTotal)}", 356f, y.toFloat(), rightPaint)
            y += 15
        }
        y += 4
        val totalLabel = Paint(titlePaint).apply { textAlign = Paint.Align.LEFT; textSize = 13f }
        val totalValue = Paint(rightPaint).apply { textSize = 14f }
        canvas.drawText("TOTAL CLP", 24f, y.toFloat(), totalLabel)
        canvas.drawText(formatClp(sale.totalClp), 356f, y.toFloat(), totalValue)
        y += 22

        val qr = generateQrBitmap("AZAH|${sale.folio}|${sale.totalClp}|${formatChileDate(sale.createdAt)}", 110)
        if (qr != null) {
            canvas.drawBitmap(qr, 135f, y.toFloat(), null)
            y += 118
        }

        canvas.drawText("Timbre interno de comprobante comercial", 190f, y.toFloat(), subCenter)
        y += 13
        canvas.drawText("Gracias por su compra en AZAH", 190f, y.toFloat(), subCenter)

        doc.finishPage(page)

        val outFile = File(exportsDir(context), "boleta_${sale.folio.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun shareReceiptPdf(context: Context, sale: Sale, config: StoreConfig) {
        val file = buildReceiptPdf(context, sale, config)
        shareFile(context, file, "application/pdf", "Boleta AZAH ${sale.folio}")
    }

    fun printReceipt(context: Context, sale: Sale, config: StoreConfig) {
        val pdfFile = buildReceiptPdf(context, sale, config)
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("Boleta_${sale.folio}.pdf")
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
                    pdfFile.inputStream().use { input ->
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
        printManager.print("AZAH_Boleta_${sale.folio}", adapter, null)
    }

    fun exportReportPdfAndShare(
        context: Context,
        reportTitle: String,
        subtitle: String,
        rows: List<Pair<String, String>>,
        config: StoreConfig
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141714")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#535D52")
            textSize = 11f
        }
        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141714")
            textSize = 11.5f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141714")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#39E600")
            strokeWidth = 4f
        }
        val divPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.azah_logo)
        var y = 36
        if (logo != null) {
            val w = 110
            val h = ((logo.height.toFloat() / logo.width.toFloat()) * w).toInt().coerceAtLeast(28)
            canvas.drawBitmap(logo, null, Rect(40, y, 40 + w, y + h), null)
            y += h + 16
        }

        canvas.drawText(reportTitle, 40f, y.toFloat(), headerPaint)
        y += 18
        canvas.drawText("${config.razonSocial} · $subtitle", 40f, y.toFloat(), subPaint)
        y += 12
        canvas.drawLine(40f, y.toFloat(), 555f, y.toFloat(), accentPaint)
        y += 28

        rows.take(26).forEach { (label, value) ->
            canvas.drawText(label, 40f, y.toFloat(), keyPaint)
            canvas.drawText(value, 555f, y.toFloat(), valPaint)
            y += 10
            canvas.drawLine(40f, y.toFloat(), 555f, y.toFloat(), divPaint)
            y += 18
        }

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "reporte_azah_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, outFile, "application/pdf", reportTitle)
    }

    fun exportExcelCsvAndShare(
        context: Context,
        filePrefix: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val sb = StringBuilder()
        // UTF-8 BOM for Spanish Excel compatibility
        sb.append('\uFEFF')
        sb.append(headers.joinToString(";") { escapeCsv(it) }).append("\r\n")
        rows.forEach { row ->
            sb.append(row.joinToString(";") { escapeCsv(it) }).append("\r\n")
        }
        val outFile = File(exportsDir(context), "${filePrefix}_${System.currentTimeMillis()}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, outFile, "text/csv", "Exportación Excel AZAH ($filePrefix)")
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
