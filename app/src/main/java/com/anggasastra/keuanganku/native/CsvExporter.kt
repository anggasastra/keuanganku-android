package com.anggasastra.keuanganku.native

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.MainUiState
import java.io.File

object CsvExporter {
    fun shareTransactionsCsv(context: Context, uiState: MainUiState): Result<Unit> = runCatching {
        val sb = StringBuilder()
        sb.appendLine("Tanggal,Tipe,Nominal,Dompet,Dompet Tujuan,Kategori,Catatan")
        for (tx in uiState.workspace.transactions) {
            val date = tx.date
            val type = tx.type
            val amount = tx.amount.toLong()
            val acc = escapeCsv(uiState.accountName(tx.accountId))
            val toAcc = tx.toAccountId?.let { escapeCsv(uiState.accountName(it)) } ?: ""
            val cat = tx.categoryId?.let { escapeCsv(uiState.categoryName(it)) } ?: ""
            val note = escapeCsv(tx.note)
            sb.appendLine("$date,$type,$amount,$acc,$toAcc,$cat,$note")
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "keuanganku-${Formatters.todayIso()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            this.type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuanganku (${Formatters.todayIso()})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan CSV Keuanganku"))
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
