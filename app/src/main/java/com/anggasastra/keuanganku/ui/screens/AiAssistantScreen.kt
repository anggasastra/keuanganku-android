package com.anggasastra.keuanganku.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.EmeraldDeep
import com.anggasastra.keuanganku.ui.theme.EmeraldSoft
import com.anggasastra.keuanganku.ui.theme.SurfaceBg

private data class ChatBubble(val fromUser: Boolean, val text: String)

@Composable
fun AiAssistantScreen(
    uiState: MainUiState,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            ChatBubble(
                fromUser = false,
                text = buildSummaryInsight(uiState)
            )
        )
    }

    val quickPrompts = listOf(
        "Ringkasan bulan ini",
        "Kategori paling boros?",
        "Status anggaran",
        "Kondisi hutang & piutang",
        "Tips hemat"
    )

    fun ask(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return
        messages.add(ChatBubble(fromUser = true, text = q))
        messages.add(ChatBubble(fromUser = false, text = answerQuestion(q, uiState)))
        input = ""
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
            Text("Asisten Keuangan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { prompt ->
                AssistChip(
                    onClick = { ask(prompt) },
                    label = { Text(prompt, fontSize = 12.sp) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.fromUser) EmeraldDeep else Color.White
                        ),
                        border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.fromUser) Color.White else Color(0xFF0F172A),
                            modifier = Modifier.padding(14.dp),
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Tanya soal keuanganmu...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { ask(input) },
                modifier = Modifier
                    .padding(start = 6.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = EmeraldDeep)
            }
        }
    }
}

private fun buildSummaryInsight(uiState: MainUiState): String {
    val month = Formatters.currentMonthIso()
    val net = uiState.monthIncome - uiState.monthExpense
    val rate = if (uiState.monthIncome > 0) ((net / uiState.monthIncome) * 100).toInt() else 0
    return buildString {
        appendLine("Halo! Ini ringkasan cepat bulan $month:")
        appendLine("• Total Saldo: ${Formatters.rupiah(uiState.totalBalance)}")
        appendLine("• Pemasukan: ${Formatters.rupiah(uiState.monthIncome)}")
        appendLine("• Pengeluaran: ${Formatters.rupiah(uiState.monthExpense)}")
        appendLine("• Arus Kas Bersih: ${Formatters.rupiah(net, showSign = true)} (rasio tabungan $rate%)")
        append("Tanyakan apa saja dengan tombol cepat di atas atau ketik pertanyaanmu.")
    }
}

private fun answerQuestion(q: String, uiState: MainUiState): String {
    val lower = q.lowercase()
    val month = Formatters.currentMonthIso()

    if (lower.contains("boros") || lower.contains("kategori") || lower.contains("besar")) {
        val top = uiState.activeBookTransactions
            .filter { it.type == "expense" && it.date.startsWith(month) }
            .groupBy { it.categoryId }
            .map { (id, list) -> "${uiState.categoryIcon(id)} ${uiState.categoryName(id)}" to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(3)
        if (top.isEmpty()) return "Belum ada pengeluaran tercatat di bulan $month."
        return "3 kategori pengeluaran terbesar bulan $month:\n" +
            top.mapIndexed { i, (n, v) -> "${i + 1}. $n — ${Formatters.rupiah(v)}" }.joinToString("\n")
    }

    if (lower.contains("anggaran") || lower.contains("budget")) {
        val budgets = uiState.workspace.budgets.filter { it.month == month }
        if (budgets.isEmpty()) return "Belum ada anggaran untuk bulan $month. Kamu bisa membuatnya di menu Anggaran."
        return "Status anggaran bulan $month:\n" + budgets.joinToString("\n") { b ->
            val spent = uiState.spentForBudget(b)
            val pct = if (b.amount > 0) ((spent / b.amount) * 100).toInt() else 0
            val label = b.name?.takeIf { it.isNotBlank() } ?: if (b.categoryId == null) "Total" else uiState.categoryName(b.categoryId)
            val status = if (spent > b.amount) "⚠️ Melewati batas" else if (pct >= 80) "⚡ Hampir penuh" else "✅ Aman"
            "• $label: ${Formatters.rupiah(spent)} / ${Formatters.rupiah(b.amount)} ($pct%) $status"
        }
    }

    if (lower.contains("hutang") || lower.contains("piutang") || lower.contains("cicil")) {
        return buildString {
            appendLine("Ringkasan Hutang & Piutang:")
            appendLine("• Sisa Hutang: ${Formatters.rupiah(uiState.totalDebtRemaining)}")
            appendLine("• Sisa Piutang: ${Formatters.rupiah(uiState.totalReceivableRemaining)}")
            append("• Kekayaan Bersih: ${Formatters.rupiah(uiState.netWorth)}")
        }
    }

    if (lower.contains("hemat") || lower.contains("tips") || lower.contains("saran")) {
        val net = uiState.monthIncome - uiState.monthExpense
        val rate = if (uiState.monthIncome > 0) ((net / uiState.monthIncome) * 100).toInt() else 0
        return when {
            uiState.monthIncome <= 0 -> "Catat pemasukan bulan ini terlebih dulu agar rasio tabunganmu bisa dihitung."
            rate >= 20 -> "Bagus! Rasio tabunganmu bulan ini $rate% (di atas target 20%). Pertahankan dan pertimbangkan alokasi ke Target Tabungan."
            rate >= 0 -> "Rasio tabunganmu saat ini $rate%. Coba pangkas 10–15% dari kategori pengeluaran terbesar untuk menembus target 20%."
            else -> "Pengeluaran bulan ini melebihi pemasukan (${Formatters.rupiah(net)}). Evaluasi pos non-esensial dan aktifkan batas Anggaran."
        }
    }

    return buildSummaryInsight(uiState)
}
