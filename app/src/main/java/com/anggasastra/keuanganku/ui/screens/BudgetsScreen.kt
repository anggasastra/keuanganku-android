package com.anggasastra.keuanganku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.BudgetItem
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.EmeraldDeep
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.WarnAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    uiState: MainUiState,
    onBack: (() -> Unit)? = null,
    onAddBudget: (month: String, categoryId: Int?, amount: Double, name: String) -> Unit,
    onUpdateBudget: (id: Int, month: String, categoryId: Int?, amount: Double, name: String) -> Unit = { _, _, _, _, _ -> },
    onDeleteBudget: (Int) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetItem?>(null) }
    val thisMonth = Formatters.currentMonthIso()
    val monthBudgets = uiState.workspace.budgets.filter { it.month == thisMonth }
    val totalLimit = monthBudgets.sumOf { it.amount }
    val totalSpent = monthBudgets.sumOf { uiState.spentForBudget(it) }
    val totalRatio = if (totalLimit > 0) (totalSpent / totalLimit).toFloat().coerceIn(0f, 1f) else 0f
    val totalPct = if (totalLimit > 0) ((totalSpent / totalLimit) * 100).toInt() else 0
    val totalColor = when {
        totalRatio >= 1f -> ExpenseRed
        totalRatio >= 0.8f -> WarnAmber
        else -> EmeraldPrimary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Anggaran", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(Formatters.monthLabel(thisMonth), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { showAdd = true }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tambah")
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Ringkasan Total Anggaran Bulan Ini persis web
            if (totalLimit > 0) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Terpakai Bulan Ini", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("$totalPct%", fontWeight = FontWeight.ExtraBold, color = totalColor)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { totalRatio },
                                color = totalColor,
                                trackColor = totalColor.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(Formatters.rupiah(totalSpent), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = totalColor)
                                Text("Batas ${Formatters.rupiah(totalLimit)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (uiState.workspace.budgets.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            "Belum ada anggaran. Tekan Tambah untuk mengatur batas pengeluaran bulanan.",
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(uiState.workspace.budgets, key = { it.id }) { b ->
                    val spent = uiState.spentForBudget(b)
                    val ratio = if (b.amount > 0) (spent / b.amount).toFloat().coerceIn(0f, 1f) else 0f
                    val pct = if (b.amount > 0) ((spent / b.amount) * 100).toInt() else 0
                    val barColor = when {
                        ratio >= 1f -> ExpenseRed
                        ratio >= 0.8f -> WarnAmber
                        else -> EmeraldPrimary
                    }
                    val title = b.name?.takeIf { it.isNotBlank() }
                        ?: if (b.categoryId == null) "Total Pengeluaran" else uiState.categoryName(b.categoryId)
                    val remaining = b.amount - spent

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingBudget = b },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(15.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "${Formatters.monthLabel(b.month)} · $pct%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingBudget = b }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Ubah", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteBudget(b.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = barColor,
                                trackColor = barColor.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${Formatters.rupiah(spent)} / ${Formatters.rupiah(b.amount)}",
                                    fontSize = 12.sp,
                                    color = barColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (remaining >= 0) "Sisa ${Formatters.rupiah(remaining)}" else "Lebih ${Formatters.rupiah(-remaining)}",
                                    fontSize = 12.sp,
                                    color = if (remaining >= 0) MaterialTheme.colorScheme.onSurfaceVariant else ExpenseRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editingBudget != null) {
        val target = editingBudget
        var name by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        var amountText by remember(target) {
            mutableStateOf(if (target != null) target.amount.toLong().toString() else "")
        }
        var month by remember(target) { mutableStateOf(target?.month ?: Formatters.currentMonthIso()) }
        var selectedCatId by remember(target) { mutableStateOf<Int?>(target?.categoryId) }
        val expenseCats = uiState.workspace.categories.filter { it.type == "expense" }

        ModalBottomSheet(onDismissRequest = {
            showAdd = false
            editingBudget = null
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (target == null) "Tambah Anggaran" else "Ubah Anggaran",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Anggaran (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Batas Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = month,
                    onValueChange = { month = it },
                    label = { Text("Bulan (YYYY-MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCatId == null,
                            onClick = { selectedCatId = null },
                            label = { Text("Semua Pengeluaran") }
                        )
                    }
                    items(expenseCats, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text("${cat.icon} ${cat.name}") }
                        )
                    }
                }
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        if (amt <= 0.0) return@Button
                        if (target == null) {
                            onAddBudget(month, selectedCatId, amt, name)
                        } else {
                            onUpdateBudget(target.id, month, selectedCatId, amt, name)
                        }
                        showAdd = false
                        editingBudget = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) {
                    Text(if (target == null) "Simpan Anggaran" else "Simpan Perubahan", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
