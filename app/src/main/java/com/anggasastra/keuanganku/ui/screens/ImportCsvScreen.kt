package com.anggasastra.keuanganku.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.EmeraldDeep
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.IncomeGreen
import com.anggasastra.keuanganku.ui.theme.SurfaceBg
import com.anggasastra.keuanganku.ui.theme.TextSecondary

@Composable
fun ImportCsvScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onImportTransactions: (List<TransactionItem>) -> Unit
) {
    val context = LocalContext.current
    var parsed by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var statusText by remember { mutableStateOf("Pilih file CSV berformat: Tanggal,Tipe,Nominal,Dompet,Dompet Tujuan,Kategori,Catatan") }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() } ?: emptyList()
        }.onSuccess { lines ->
            val defaultAccId = uiState.workspace.accounts.firstOrNull()?.id ?: 0
            val out = mutableListOf<TransactionItem>()
            for ((idx, rawLine) in lines.withIndex()) {
                val line = rawLine.trim()
                if (line.isBlank()) continue
                if (idx == 0 && line.lowercase().contains("tanggal")) continue
                val cols = parseCsvRow(line)
                if (cols.size < 3) continue
                val date = cols.getOrNull(0)?.trim().orEmpty().ifBlank { Formatters.todayIso() }
                val typeRaw = cols.getOrNull(1)?.trim()?.lowercase().orEmpty()
                val type = when {
                    typeRaw.contains("in") || typeRaw.contains("masuk") -> "income"
                    typeRaw.contains("trans") -> "transfer"
                    else -> "expense"
                }
                val amount = cols.getOrNull(2)?.replace(Regex("[^0-9.]"), "")?.toDoubleOrNull() ?: continue
                if (amount <= 0) continue
                val accName = cols.getOrNull(3)?.trim()?.lowercase().orEmpty()
                val accId = uiState.workspace.accounts.find { it.name.lowercase() == accName }?.id ?: defaultAccId
                val toAccName = cols.getOrNull(4)?.trim()?.lowercase().orEmpty()
                val toAccId = if (type == "transfer") {
                    uiState.workspace.accounts.find { it.name.lowercase() == toAccName }?.id
                } else null
                val catName = cols.getOrNull(5)?.trim()?.lowercase().orEmpty()
                val catId = if (type != "transfer") {
                    uiState.workspace.categories.find { it.name.lowercase() == catName }?.id
                } else null
                val note = cols.getOrNull(6)?.trim().orEmpty()
                out.add(
                    TransactionItem(
                        id = idx + 1,
                        type = type,
                        amount = amount,
                        date = date,
                        categoryId = catId,
                        accountId = accId,
                        toAccountId = toAccId,
                        note = note,
                        bookId = uiState.selectedBookId,
                        createdAt = System.currentTimeMillis() + idx
                    )
                )
            }
            parsed = out
            statusText = if (out.isEmpty()) "Tidak ditemukan baris transaksi valid." else "Siap mengimpor ${out.size} transaksi."
        }.onFailure {
            statusText = "Gagal membaca file CSV."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Import CSV", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = { launcher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih File CSV", color = EmeraldDeep, fontWeight = FontWeight.SemiBold)
                }
                if (parsed.isNotEmpty()) {
                    Button(
                        onClick = {
                            onImportTransactions(parsed)
                            onBack()
                        },
                        enabled = uiState.workspace.accounts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Impor ${parsed.size} Transaksi", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (parsed.isNotEmpty()) {
            Text("Pratinjau (${parsed.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(parsed.take(30)) { tx ->
                    val color = if (tx.type == "income") IncomeGreen else ExpenseRed
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(tx.note.ifBlank { tx.type }, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(tx.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(Formatters.rupiah(tx.amount), fontWeight = FontWeight.Bold, color = color)
                        }
                    }
                }
            }
        }
    }
}

private fun parseCsvRow(line: String): List<String> {
    val result = mutableListOf<String>()
    val sb = StringBuilder()
    var inQuotes = false
    for (ch in line) {
        when {
            ch == '"' -> inQuotes = !inQuotes
            ch == ',' && !inQuotes -> {
                result.add(sb.toString())
                sb.clear()
            }
            else -> sb.append(ch)
        }
    }
    result.add(sb.toString())
    return result
}
