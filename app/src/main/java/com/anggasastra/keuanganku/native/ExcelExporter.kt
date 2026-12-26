package com.anggasastra.keuanganku.native

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.MainUiState
import java.io.File

object ExcelExporter {
    /**
     * Membuat file .xls (SpreadsheetML XML) yang langsung terbuka rapi di
     * Microsoft Excel & Google Sheets tanpa dependency berat.
     */
    fun shareTransactionsExcel(context: Context, uiState: MainUiState): Result<Unit> = runCatching {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Worksheet ss:Name="Transaksi"><Table>""")

        fun row(cells: List<Pair<String, String>>) {
            sb.append("<Row>")
            for ((type, value) in cells) {
                val escaped = value
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                sb.append("""<Cell><Data ss:Type="$type">$escaped</Data></Cell>""")
            }
            sb.appendLine("</Row>")
        }

        row(
            listOf(
                "String" to "Tanggal",
                "String" to "Tipe",
                "String" to "Nominal",
                "String" to "Dompet",
                "String" to "Dompet Tujuan",
                "String" to "Kategori",
                "String" to "Catatan"
            )
        )

        for (tx in uiState.workspace.transactions) {
            row(
                listOf(
                    "String" to tx.date,
                    "String" to tx.type,
                    "Number" to tx.amount.toLong().toString(),
                    "String" to uiState.accountName(tx.accountId),
                    "String" to (tx.toAccountId?.let { uiState.accountName(it) } ?: ""),
                    "String" to (tx.categoryId?.let { uiState.categoryName(it) } ?: ""),
                    "String" to tx.note
                )
            )
        }

        sb.appendLine("</Table></Worksheet></Workbook>")

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "keuanganku-${Formatters.todayIso()}.xls")
        file.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.ms-excel"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan Excel Keuanganku (${Formatters.todayIso()})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Excel Keuanganku"))
    }
}
