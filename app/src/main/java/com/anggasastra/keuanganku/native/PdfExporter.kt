package com.anggasastra.keuanganku.native

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.MainUiState
import java.io.File
import java.io.FileOutputStream

object PdfExporter {
    fun shareMonthlyReportPdf(context: Context, uiState: MainUiState): Result<Unit> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0B4635") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0B4635")
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        // Header banner
        canvas.drawRect(0f, 0f, 595f, 92f, headerBg)
        canvas.drawText("Laporan Keuangan · Keuanganku", 36f, 44f, titlePaint)
        val month = Formatters.currentMonthIso()
        canvas.drawText("Periode: $month   |   Dicetak: ${Formatters.todayIso()}", 36f, 68f, subPaint)

        var y = 128f
        canvas.drawText("Ringkasan Bulan Ini", 36f, y, sectionPaint)
        y += 22f
        val net = uiState.monthIncome - uiState.monthExpense
        canvas.drawText("Total Saldo Dompet: ${Formatters.rupiah(uiState.totalBalance)}", 36f, y, textPaint)
        canvas.drawText("Kekayaan Bersih: ${Formatters.rupiah(uiState.netWorth)}", 310f, y, textPaint)
        y += 18f
        canvas.drawText("Pemasukan Bulan Ini: ${Formatters.rupiah(uiState.monthIncome)}", 36f, y, textPaint)
        canvas.drawText("Pengeluaran Bulan Ini: ${Formatters.rupiah(uiState.monthExpense)}", 310f, y, textPaint)
        y += 18f
        canvas.drawText("Arus Kas Bersih: ${Formatters.rupiah(net, showSign = true)}", 36f, y, textPaint)
        canvas.drawText("Sisa Hutang: ${Formatters.rupiah(uiState.totalDebtRemaining)}", 310f, y, textPaint)

        y += 24f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 24f
        canvas.drawText("Daftar Transaksi Terbaru", 36f, y, sectionPaint)
        y += 18f

        canvas.drawText("Tanggal", 36f, y, mutedPaint)
        canvas.drawText("Kategori / Catatan", 112f, y, mutedPaint)
        canvas.drawText("Dompet", 355f, y, mutedPaint)
        canvas.drawText("Nominal", 475f, y, mutedPaint)
        y += 8f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 16f

        for (tx in uiState.activeBookTransactions.take(28)) {
            if (y > 800f) break
            val desc = tx.note.ifBlank {
                if (tx.type == "transfer") "Transfer" else uiState.categoryName(tx.categoryId)
            }.take(34)
            val amtText = Formatters.rupiah(if (tx.type == "expense") -tx.amount else tx.amount, showSign = tx.type != "transfer")
            canvas.drawText(tx.date, 36f, y, textPaint)
            canvas.drawText(desc, 112f, y, textPaint)
            canvas.drawText(uiState.accountName(tx.accountId).take(16), 355f, y, textPaint)
            canvas.drawText(amtText, 475f, y, textPaint)
            y += 18f
        }

        doc.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "laporan-keuanganku-$month.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuanganku $month")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Laporan PDF"))
    }
}
