package com.example.debtbook

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object InvoiceHelper {

    private fun entryText(d: Debt): String =
        if (!d.isPayment) d.description
        else if (d.description == "پرداخت") "پرداخت"
        else "پرداخت: ${d.description}"

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40

    /** فاکتور PDF از بدهی‌های پرداخت‌نشده‌ی یک بدهکار می‌سازد. */
    fun createPdf(context: Context, name: String, debts: List<Debt>): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f; isFakeBoldText = true; color = Color.BLACK; textAlign = Paint.Align.RIGHT
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f; color = Color.BLACK
        }
        val boldPaint = TextPaint(textPaint).apply { isFakeBoldText = true }
        val linePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

        val right = (PAGE_W - MARGIN).toFloat()
        val descLeft = 300f
        val descWidth = (right - descLeft).toInt()
        val dateCenter = 230f
        val amountCenter = 105f

        fun drawHeader(): Float {
            var y = 60f
            canvas.drawText("فاکتور بدهی", right, y, titlePaint)
            y += 30f
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("بدهکار: $name", right, y, textPaint)
            y += 20f
            canvas.drawText("تاریخ صدور: ${Fmt.date(System.currentTimeMillis())}", right, y, textPaint)
            y += 25f
            canvas.drawLine(MARGIN.toFloat(), y, right, y, linePaint)
            y += 20f
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("شرح بدهی", right, y, boldPaint)
            boldPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("تاریخ", dateCenter, y, boldPaint)
            canvas.drawText("مبلغ", amountCenter, y, boldPaint)
            y += 10f
            canvas.drawLine(MARGIN.toFloat(), y, right, y, linePaint)
            return y + 12f
        }

        var y = drawHeader()
        var total = 0L

        for (d in debts) {
            val layout = StaticLayout.Builder
                .obtain(entryText(d), 0, entryText(d).length, textPaint, descWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .build()
            val rowH = maxOf(layout.height, 18) + 12f

            if (y + rowH > PAGE_H - 90) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                y = drawHeader()
            }

            canvas.save()
            canvas.translate(descLeft, y)
            layout.draw(canvas)
            canvas.restore()

            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(Fmt.date(d.createdAt), dateCenter, y + 13f, textPaint)
            canvas.drawText(Fmt.money(d.amount), amountCenter, y + 13f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += rowH
            canvas.drawLine(MARGIN.toFloat(), y - 6f, right, y - 6f, linePaint)
            total += if (d.isPayment) -d.amount else d.amount
        }

        y += 14f
        boldPaint.textSize = 15f
        boldPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("مانده بدهی: ${Fmt.money(total)}", right, y, boldPaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "invoice_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun summaryText(name: String, debts: List<Debt>): String {
        val sb = StringBuilder()
        sb.append("فاکتور بدهی\n")
        sb.append("بدهکار: ").append(name).append("\n")
        sb.append("تاریخ: ").append(Fmt.date(System.currentTimeMillis())).append("\n\n")
        debts.forEachIndexed { i, d ->
            sb.append("${i + 1}. ${entryText(d)} —${Fmt.money(d.amount)} (${Fmt.date(d.createdAt)})\n")
        }
        sb.append("\nمانده بدهی: ").append(Fmt.money(debts.balance()))
        return sb.toString()
    }

    /** ارسال فاکتور PDF از طریق هر برنامه‌ای (تلگرام، واتساپ، ایمیل، ...). */
    fun sharePdf(context: Context, name: String, debts: List<Debt>) {
        if (debts.isEmpty()) {
            Toast.makeText(context, "بدهی پرداخت‌نشده‌ای برای ارسال وجود ندارد", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val file = createPdf(context, name, debts)
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "فاکتور بدهی - $name")
                putExtra(Intent.EXTRA_TEXT, summaryText(name, debts))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "ارسال فاکتور").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Toast.makeText(context, "خطا در ساخت فاکتور: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /** ارسال خلاصه‌ی فاکتور به صورت پیامک به شماره‌ی بدهکار. */
    fun sendSms(context: Context, name: String, phone: String, debts: List<Debt>) {
        if (debts.isEmpty()) {
            Toast.makeText(context, "بدهی پرداخت‌نشده‌ای برای ارسال وجود ندارد", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                putExtra("sms_body", summaryText(name, debts))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "برنامه پیامک پیدا نشد", Toast.LENGTH_SHORT).show()
        }
    }
}
