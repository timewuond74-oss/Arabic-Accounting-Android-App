package com.accounting.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * تصدير الجدول الحالي إلى PDF بنفس مظهر الجدول في الواجهة:
 * عنوان أزرق داكن بنص أبيض، صفوف متبادلة (أبيض / رمادي فاتح)، خطوط فاصلة، نص موسّط،
 * أعمدة بعرض يتناسب مع محتواها، التفاف للنص الطويل، وتكرار صف العنوان في كل صفحة.
 * اتجاه الأعمدة يتبع اتجاه الشاشة (عربي: العمود الأول على اليمين).
 *
 * الحفظ: Android 10+ عبر MediaStore في Download/Accounting بلا أذونات،
 * وAndroid 9 وما دون في مجلد Download/Accounting (يتطلب إذن الكتابة الذي يطلبه MainActivity).
 */
object ExportManager {
    private const val PAGE_W = 842          // A4 أفقي (نقطة)
    private const val PAGE_H = 595
    private const val MARGIN = 28f
    private const val PAD_H = 6f
    private const val PAD_V = 5f
    private const val FOOTER_H = 20f
    private const val TITLE_H = 62f
    private const val MIN_COL_W = 50f
    private const val MAX_COL_W = 260f

    private val COLOR_HEADER = Color.parseColor("#1A237E")
    private val COLOR_ROW_ALT = Color.parseColor("#F5F7FA")
    private val COLOR_GRID = Color.parseColor("#C5CAE9")
    private val COLOR_GRAY = Color.parseColor("#616161")

    private class RowLayout(val cells: List<StaticLayout>, val height: Float)

    fun exportToPdf(context: Context, sheet: String, headers: List<String>, records: List<AccountingRecord>) {
        val app = context.applicationContext
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val snapshot = ArrayList(records)
        Thread {
            try {
                val doc = buildDocument(sheet, headers, snapshot, rtl)
                val where = try {
                    save(app, doc, fileName(sheet))
                } finally {
                    doc.close()
                }
                toast(app, "تم حفظ ملف PDF في: $where")
            } catch (e: Exception) {
                toast(app, "تعذر حفظ PDF: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }.start()
    }

    // ------------------------------------------------------------------ بناء المستند
    private fun buildDocument(
        sheet: String, headers: List<String>, records: List<AccountingRecord>, rtl: Boolean
    ): PdfDocument {
        val n = if (headers.isEmpty()) 6 else headers.size.coerceAtMost(6)
        val head = List(n) { headers.getOrElse(it) { "" } }

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 10f }

        val values: List<List<String>> = records.map { r ->
            val raw = listOf(r.col1, r.col2, r.col3, r.col4, r.col5, r.col6)
            List(n) { c -> raw[c].ifBlank { "-" } }
        }

        // عرض كل عمود يتناسب مع أطول نص فيه (بحد أدنى وأقصى) ثم يُمدَّد/يُضغط ليملأ عرض الصفحة
        val desired = FloatArray(n) { c ->
            var m = headerPaint.measureText(head[c])
            for (row in values) m = max(m, cellPaint.measureText(row[c]))
            (m + 2 * PAD_H + 4f).coerceIn(MIN_COL_W, MAX_COL_W)
        }
        val avail = PAGE_W - 2 * MARGIN
        val total = desired.sum()
        val widths = FloatArray(n) { desired[it] * avail / total }

        val xs = FloatArray(n)
        if (rtl) {
            var right = PAGE_W - MARGIN
            for (c in 0 until n) { xs[c] = right - widths[c]; right = xs[c] }
        } else {
            var left = MARGIN
            for (c in 0 until n) { xs[c] = left; left += widths[c] }
        }

        val headerRow = rowLayout(head, headerPaint, widths)
        val rows = values.map { rowLayout(it, cellPaint, widths) }

        // ترقيم الصفحات (يُحسب مسبقاً لعرض "صفحة س من ص")
        val bottom = PAGE_H - MARGIN - FOOTER_H
        val pages = ArrayList<Pair<Int, Int>>()
        var i = 0
        var first = true
        while (true) {
            val top = if (first) MARGIN + TITLE_H else MARGIN
            var y = top + headerRow.height
            val start = i
            while (i < rows.size && (i == start || y + rows[i].height <= bottom)) {
                y += rows[i].height
                i++
            }
            pages.add(Pair(start, i))
            first = false
            if (i >= rows.size) break
        }

        val doc = PdfDocument()
        val fill = Paint().apply { style = Paint.Style.FILL }
        val line = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.6f; color = COLOR_GRID }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_HEADER; textSize = 17f; textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GRAY; textSize = 9f; textAlign = Paint.Align.CENTER }
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())

        for ((p, range) in pages.withIndex()) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, p + 1).create())
            val canvas = page.canvas
            var y = MARGIN
            if (p == 0) {
                canvas.drawText("كشف $sheet", PAGE_W / 2f, MARGIN + 18f, titlePaint)
                canvas.drawText("عدد السجلات: ${records.size}   |   تاريخ التصدير: $stamp", PAGE_W / 2f, MARGIN + 38f, subPaint)
                y = MARGIN + TITLE_H
            }
            val tableTop = y
            // صف العنوان
            fill.color = COLOR_HEADER
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + headerRow.height, fill)
            drawCells(canvas, headerRow, xs, y)
            y += headerRow.height
            // صفوف البيانات
            for (idx in range.first until range.second) {
                val row = rows[idx]
                fill.color = if (idx % 2 == 0) Color.WHITE else COLOR_ROW_ALT
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + row.height, fill)
                drawCells(canvas, row, xs, y)
                y += row.height
                canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, line)
            }
            if (records.isEmpty()) {
                val empty = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GRAY; textSize = 12f; textAlign = Paint.Align.CENTER }
                canvas.drawText("لا توجد سجلات", PAGE_W / 2f, y + 30f, empty)
                y += 44f
            }
            // خطوط الأعمدة والإطار الخارجي
            for (c in 0 until n) {
                canvas.drawLine(xs[c], tableTop + headerRow.height, xs[c], y, line)
                canvas.drawLine(xs[c] + widths[c], tableTop + headerRow.height, xs[c] + widths[c], y, line)
            }
            canvas.drawRect(MARGIN, tableTop, PAGE_W - MARGIN, y, line)
            // التذييل
            canvas.drawText("صفحة ${p + 1} من ${pages.size}", PAGE_W / 2f, PAGE_H - MARGIN / 2f, subPaint)
            doc.finishPage(page)
        }
        return doc
    }

    @Suppress("DEPRECATION")
    private fun rowLayout(texts: List<String>, paint: TextPaint, widths: FloatArray): RowLayout {
        val cells = texts.mapIndexed { c, t ->
            val w = (widths[c] - 2 * PAD_H).toInt().coerceAtLeast(10)
            StaticLayout(t, paint, w, Layout.Alignment.ALIGN_CENTER, 1.1f, 0f, false)
        }
        val h = max(cells.maxOf { it.height }.toFloat() + 2 * PAD_V, 24f)
        return RowLayout(cells, h)
    }

    private fun drawCells(canvas: Canvas, row: RowLayout, xs: FloatArray, top: Float) {
        for (c in row.cells.indices) {
            val layout = row.cells[c]
            canvas.save()
            canvas.translate(xs[c] + PAD_H, top + (row.height - layout.height) / 2f)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    // ------------------------------------------------------------------ الحفظ
    private fun fileName(sheet: String): String {
        val safe = sheet.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
        return "${safe}_$stamp.pdf"
    }

    private fun save(ctx: Context, doc: PdfDocument, name: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Accounting")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val cr = ctx.contentResolver
            val uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw java.io.IOException("تعذر إنشاء الملف")
            try {
                cr.openOutputStream(uri)?.use { doc.writeTo(it) } ?: throw java.io.IOException("تعذر فتح الملف للكتابة")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                cr.update(uri, values, null, null)
            } catch (e: Exception) {
                cr.delete(uri, null, null)
                throw e
            }
            return "Download/Accounting/$name"
        }
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Accounting")
        if (!dir.exists() && !dir.mkdirs()) throw java.io.IOException("تعذر إنشاء المجلد (تحقق من إذن التخزين)")
        val f = File(dir, name)
        FileOutputStream(f).use { doc.writeTo(it) }
        MediaScannerConnection.scanFile(ctx, arrayOf(f.absolutePath), arrayOf("application/pdf"), null)
        return f.absolutePath
    }

    private fun toast(ctx: Context, msg: String) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show() }
    }
}
