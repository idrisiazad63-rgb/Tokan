package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.QueueToken
import java.io.FileOutputStream

/**
 * Generates and launches the native Android Print / Save-as-PDF sheet for a SmartToken 360 receipt.
 * Zero broad storage permissions required.
 */
object PdfReceiptHelper {
    fun printOrSavePdf(context: Context, token: QueueToken) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "SmartToken360_${token.tokenCode}"
        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: android.os.Bundle?,
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback,
                ) {
                    val pdf = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas

                    val bgHeader = Paint().apply { color = Color.parseColor("#0B57D0") }
                    val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 26f
                        isFakeBoldText = true
                    }
                    val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#DBEAFE")
                        textSize = 13f
                    }
                    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 18f
                        isFakeBoldText = true
                    }
                    val bigTokenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0B57D0")
                        textSize = 54f
                        isFakeBoldText = true
                    }
                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#475569")
                        textSize = 13f
                    }
                    val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 15f
                        isFakeBoldText = true
                    }
                    val linePaint = Paint().apply {
                        color = Color.parseColor("#CBD5E1")
                        strokeWidth = 1.5f
                    }

                    // Header banner
                    canvas.drawRect(0f, 0f, 595f, 118f, bgHeader)
                    canvas.drawText("SmartToken 360", 40f, 58f, whiteBold)
                    canvas.drawText("Book Your Turn. Skip The Line. Save Your Time.", 40f, 84f, whiteSub)

                    // Token block
                    canvas.drawText("DIGITAL QUEUE TOKEN RECEIPT", 40f, 165f, labelPaint)
                    canvas.drawText(token.tokenCode, 40f, 228f, bigTokenPaint)

                    val qrBitmap = QrCodeGenerator.generateBitmap(
                        "SMARTTOKEN360|${token.id}|${token.tokenCode}|${token.businessId}",
                        sizePx = 150,
                    )
                    canvas.drawBitmap(qrBitmap, 405f, 145f, null)
                    canvas.drawText("Scan at Counter", 428f, 312f, labelPaint)

                    canvas.drawLine(40f, 332f, 555f, 332f, linePaint)

                    var y = 374f
                    val rows = listOf(
                        "Business" to token.businessName,
                        "Service" to token.serviceName,
                        "Customer" to token.customerLabel,
                        "Slot" to token.slotLabel,
                        "Assigned Counter" to "Counter ${token.counterNumber}",
                        "Queue Type" to token.queueTypeEnum.labelEn,
                        "Status" to token.statusEnum.labelEn,
                        "Est. Wait Time" to "~${token.estimatedWaitMinutes} min (estimate, not guaranteed)",
                        "Charges / Payment" to if (token.priceInr > 0) "INR ${token.priceInr.toInt()} (${token.paymentStatusEnum.labelEn})" else "Free (${token.paymentStatusEnum.labelEn})",
                    )
                    rows.forEach { (label, value) ->
                        canvas.drawText(label, 40f, y, labelPaint)
                        canvas.drawText(value, 220f, y, valuePaint)
                        y += 38f
                    }

                    canvas.drawLine(40f, y + 8f, 555f, y + 8f, linePaint)
                    canvas.drawText(
                        "Note: Estimated wait times are dynamically calculated from service history and may vary.",
                        40f,
                        y + 42f,
                        labelPaint,
                    )
                    canvas.drawText("Reference ID: ${token.id}", 40f, y + 66f, labelPaint)
                    canvas.drawText("SmartToken 360 • India's Digital Queue Platform", 40f, 804f, titlePaint.apply { textSize = 12f; color = Color.parseColor("#64748B") })

                    pdf.finishPage(page)

                    try {
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            pdf.writeTo(out)
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    } finally {
                        pdf.close()
                    }
                }
            },
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build(),
        )
    }
}
