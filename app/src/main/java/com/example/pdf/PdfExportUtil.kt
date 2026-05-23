package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Expense
import com.example.data.ExpenseCategory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object PdfExportUtil {

    fun exportToPdf(
        context: Context,
        expenses: List<Expense>,
        categories: List<ExpenseCategory>,
        currencySymbol: String = "₹"
    ) {
        if (expenses.isEmpty()) {
            Toast.makeText(context, "No expenses to export", Toast.LENGTH_SHORT).show()
            return
        }

        val categoryMap = categories.associateBy { it.id }
        val pdfDocument = PdfDocument()

        // Page settings: A4 dimensions (595 x 842 points)
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        val dateTimeFormat = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
        val generatedAtString = dateTimeFormat.format(Date())

        // Calculate totals and statistics
        val totalAmount = expenses.sumOf { it.amount }
        val categoryBreakdown = expenses.groupBy { it.categoryId }
            .map { (catId, items) ->
                val catName = categoryMap[catId]?.name ?: "Others"
                catName to items.sumOf { it.amount }
            }.sortedByDescending { it.second }

        // Pagination setup
        val itemsPerPage = 22
        var currentPageNumber = 1
        val totalPages = ((expenses.size - 1) / itemsPerPage) + 1

        // Paints
        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 22f
            color = Color.rgb(26, 35, 126) // Deep Indigo
            isAntiAlias = true
        }

        val subtitlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 10f
            color = Color.DKGRAY
            isAntiAlias = true
        }

        val boldPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
            color = Color.BLACK
            isAntiAlias = true
        }

        val regularPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 10f
            color = Color.BLACK
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 11f
            color = Color.WHITE
            isAntiAlias = true
        }

        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
            isAntiAlias = true
        }

        val rectPaint = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        for (p in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var y = margin + 20f

            if (p == 0) {
                // Page 1 Header & Breakdown Summary
                canvas.drawText("MONTHLY EXPENSE REPORT", margin, y, titlePaint)
                y += 15f
                canvas.drawText("Generated on: $generatedAtString | Total: ${currencySymbol}${String.format("%.2f", totalAmount)}", margin, y, subtitlePaint)
                y += 25f

                // Draw Summary Box
                rectPaint.color = Color.rgb(240, 240, 248)
                canvas.drawRect(margin, y, pageWidth - margin, y + 80f, rectPaint)

                val summaryTitlePaint = Paint(boldPaint).apply { color = Color.rgb(26, 35, 126) }
                canvas.drawText("Category Summary Breakdowns (Dominant Spending)", margin + 15f, y + 20f, summaryTitlePaint)

                var summaryX = margin + 15f
                var summaryY = y + 42f
                var colCount = 0

                for (breakdown in categoryBreakdown.take(6)) {
                    val label = "${breakdown.first}: ${currencySymbol}${String.format("%.2f", breakdown.second)}"
                    canvas.drawText(label, summaryX, summaryY, regularPaint)
                    
                    if (colCount % 2 == 0) {
                        summaryX = pageWidth / 2f + 10f
                    } else {
                        summaryX = margin + 15f
                        summaryY += 15f
                    }
                    colCount++
                }
                y += 95f
            } else {
                // Multi-page standard header
                canvas.drawText("MONTHLY EXPENSE REPORT (Cont.)", margin, y, titlePaint)
                y += 12f
                canvas.drawText("Generated on: $generatedAtString | Page $currentPageNumber of $totalPages", margin, y, subtitlePaint)
                y += 20f
            }

            // Draw Transactions Table headers
            rectPaint.color = Color.rgb(26, 35, 126)
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, rectPaint)

            canvas.drawText("Date", margin + 8f, y + 15f, headerPaint)
            canvas.drawText("Description", margin + 85f, y + 15f, headerPaint)
            canvas.drawText("Category", margin + 230f, y + 15f, headerPaint)
            canvas.drawText("Source", margin + 375f, y + 15f, headerPaint)
            canvas.drawText("Amount", pageWidth - margin - 75f, y + 15f, headerPaint)

            y += 22f

            // Populate page rows
            val startIndex = p * itemsPerPage
            val endIndex = minOf(startIndex + itemsPerPage, expenses.size)

            for (i in startIndex until endIndex) {
                val exp = expenses[i]
                val cat = categoryMap[exp.categoryId]
                val catName = cat?.name ?: "Others"

                // Row alternate selection background
                if (i % 2 == 1) {
                    rectPaint.color = Color.rgb(250, 250, 252)
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, rectPaint)
                }

                // Draw cell contents
                val dateStr = dateFormat.format(Date(exp.date))
                canvas.drawText(dateStr, margin + 8f, y + 14f, regularPaint)

                // Truncate description if too long
                var descStr = exp.description
                if (descStr.length > 25) {
                    descStr = descStr.substring(0, 22) + "..."
                }
                canvas.drawText(descStr, margin + 85f, y + 14f, regularPaint)

                var catStr = catName
                if (catStr.length > 22) {
                    catStr = catStr.substring(0, 19) + "..."
                }
                canvas.drawText(catStr, margin + 230f, y + 14f, regularPaint)

                var srcStr = exp.source
                if (srcStr.length > 20) {
                    srcStr = srcStr.substring(0, 17) + "..."
                }
                canvas.drawText(srcStr, margin + 375f, y + 14f, regularPaint)

                val amtStr = "${currencySymbol}${String.format("%.2f", exp.amount)}"
                canvas.drawText(amtStr, pageWidth - margin - 75f, y + 14f, boldPaint)

                // Divider line
                canvas.drawLine(margin, y + 20f, pageWidth - margin, y + 20f, linePaint)
                y += 20f
            }

            // Footer
            canvas.drawText("Page $currentPageNumber of $totalPages", pageWidth - margin - 80f, pageHeight - 20f, subtitlePaint)
            canvas.drawText("Personal Expense Track System", margin, pageHeight - 20f, subtitlePaint)

            pdfDocument.finishPage(page)
            currentPageNumber++
        }

        // Save PDF to file
        val outputDirectory = context.getExternalFilesDir(null) ?: context.cacheDir
        val pdfFile = File(outputDirectory, "expense_report_${System.currentTimeMillis()}.pdf")

        try {
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            Toast.makeText(context, "PDF successfully generated!", Toast.LENGTH_SHORT).show()
            sharePdf(context, pdfFile)
        } catch (e: Exception) {
            Log.e("PdfExportUtil", "Error exporting to PDF", e)
            Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun sharePdf(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        try {
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, "Monthly Expense Report")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Expense Report PDF"))
        } catch (e: Exception) {
            Log.e("PdfExportUtil", "Error generating share intent", e)
            Toast.makeText(context, "Error sharing report: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
