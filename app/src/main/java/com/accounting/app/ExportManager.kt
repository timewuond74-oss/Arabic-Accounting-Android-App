package com.accounting.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object ExportManager {

    fun exportToPdf(context: Context, sheetName: String, headers: List<String>, records: List<AccountingRecord>) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        paint.textSize = 18f
        paint.isFakeBoldText = true
        canvas.drawText("تقرير شيت: $sheetName", 220f, 40f, paint)

        paint.textSize = 11f
        var yPosition = 80f
        val headerLine = headers.joinToString("  |  ")
        canvas.drawText(headerLine, 30f, yPosition, paint)
        yPosition += 15f
        canvas.drawLine(30f, yPosition, 565f, yPosition, paint)
        yPosition += 20f

        paint.isFakeBoldText = false
        for (rec in records) {
            if (yPosition > 800f) break
            val rowText = "${rec.col1}  |  ${rec.col2}  |  ${rec.col3}  |  ${rec.col4}  |  ${rec.col5}  |  ${rec.col6}"
            canvas.drawText(rowText, 30f, yPosition, paint)
            yPosition += 22f
        }

        pdfDocument.finishPage(page)

        val fileName = "${sheetName}_${System.currentTimeMillis()}.pdf"
        try {
            val outStream = getOutputStream(context, fileName, "application/pdf")
            if (outStream != null) {
                pdfDocument.writeTo(outStream)
                outStream.close()
                Toast.makeText(context, "تم حفظ PDF في مجلد Documents: $fileName", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في حفظ PDF: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    fun exportToExcel(context: Context, sheetName: String, headers: List<String>, records: List<AccountingRecord>) {
        val fileName = "${sheetName}_${System.currentTimeMillis()}.csv"
        try {
            val outStream = getOutputStream(context, fileName, "text/csv")
            if (outStream != null) {
                outStream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                val sb = StringBuilder()
                sb.append(headers.joinToString(",") + "\n")
                for (rec in records) {
                    sb.append("${rec.col1},${rec.col2},${rec.col3},${rec.col4},${rec.col5},${rec.col6}\n")
                }
                outStream.write(sb.toString().toByteArray(Charsets.UTF_8))
                outStream.close()
                Toast.makeText(context, "تم تصدير Excel في مجلد Documents: $fileName", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في تصدير Excel: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun getOutputStream(context: Context, fileName: String, mimeType: String): OutputStream? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/AccountingApp")
            }
            val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
            uri?.let { context.contentResolver.openOutputStream(it) }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "AccountingApp")
            if (!dir.exists()) dir.mkdirs()
            FileOutputStream(File(dir, fileName))
        }
    }
}
