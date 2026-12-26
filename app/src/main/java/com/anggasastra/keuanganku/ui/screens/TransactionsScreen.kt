package com.anggasastra.keuanganku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.data.model.TxFilter
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.IncomeGreen
import com.anggasastra.keuanganku.ui.theme.TransferBlue

@Composable
fun TransactionsScreen(
    uiState: MainUiState,
    onFilterChange: (TxFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onEdit: (TransactionItem) -> Unit,
    onDelete: (Int) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<TransactionItem?>(null) }
    val thisMonth = Formatters.currentMonthIso()
    var selectedMonth by remember { mutableStateOf(thisMonth) }
    var showAdv by remember { mutableStateOf(false) }
    var catFilter by remember { mutableStateOf<Int?>(null) }
    var accFilter by remember { mutableStateOf<Int?>(null) }
    var minAmtText by remember { mutableStateOf("") }
    var maxAmtText by remember { mutableStateOf("") }

    val availableMonths = remember(uiState.activeBookTransactions, thisMonth) {
        val set = uiState.activeBookTransactions.mapNotNull { it.date.take(7).takeIf { m -> m.length == 7 } }.toMutableSet()
        set.add(thisMonth)
        listOf("all") + set.sortedDescending()
    }

    val advCount = listOfNotNull(
        catFilter,
        accFilter,
        minAmtText.takeIf { it.isNotBlank() },
        maxAmtText.takeIf { it.isNotBlank() }
    ).size

    val baseFiltered = uiState.filteredTransactions()
    val list = remember(baseFiltered, selectedMonth, catFilter, accFilter, minAmtText, maxAmtText) {
        val minVal = minAmtText.toDoubleOrNull()
        val maxVal = maxAmtText.toDoubleOrNull()
        baseFiltered.filter { tx ->
            if (selectedMonth != "all" && !tx.date.startsWith(selectedMonth)) return@filter false
            if (catFilter != null && tx.categoryId != catFilter) return@filter false
            if (accFilter != null && tx.accountId != accFilter && tx.toAccountId != accFilter) return@filter false
            if (minVal != null && tx.amount < minVal) return@filter false
            if (maxVal != null && tx.amount > maxVal) return@filter false
            true
        }
    }

    val totalIn = list.filter { it.type == "income" }.sumOf { it.amount }
    val totalOut = list.filter { it.type == "expense" }.sumOf { it.amount }
    val totalNet = totalIn - totalOut
    fun fmt(v: Double, sign: Boolean = false) =
        if (uiState.hideBalance) "Rp ••••••" else Formatters.rupiah(v, showSign = sign)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Transaksi",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "${list.size} transaksi · ${if (selectedMonth == "all") "Semua waktu" else Formatters.monthLabel(selectedMonth)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Summary strip persis web (Masuk / Keluar / Selisih) — clean contrast v3.7.2
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryCol(Modifier.weight(1f), "Masuk", fmt(totalIn), IncomeGreen)
                SummaryCol(Modifier.weight(1f), "Keluar", fmt(totalOut), ExpenseRed)
                SummaryCol(Modifier.weight(1f), "Selisih", fmt(totalNet, sign = true), if (totalNet >= 0) IncomeGreen else ExpenseRed)
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari catatan, kategori, dompet...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = showAdv || advCount > 0,
                onClick = { showAdv = !showAdv },
                label = { Text(if (advCount > 0) "Filter ($advCount)" else "Filter", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }
        Spacer(Modifier.height(8.dp))

        if (showAdv) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Kategori", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = catFilter == null,
                                onClick = { catFilter = null },
                                label = { Text("Semua", fontSize = 12.sp) }
                            )
                        }
                        items(uiState.workspace.categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = catFilter == cat.id,
                                onClick = { catFilter = if (catFilter == cat.id) null else cat.id },
                                label = { Text("${cat.icon} ${cat.name}", fontSize = 12.sp) }
                            )
                        }
                    }
                    Text("Dompet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = accFilter == null,
                                onClick = { accFilter = null },
                                label = { Text("Semua", fontSize = 12.sp) }
                            )
                        }
                        items(uiState.workspace.accounts, key = { it.id }) { acc ->
                            FilterChip(
                                selected = accFilter == acc.id,
                                onClick = { accFilter = if (accFilter == acc.id) null else acc.id },
                                label = { Text(acc.name, fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minAmtText,
                            onValueChange = { minAmtText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Min (Rp)", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxAmtText,
                            onValueChange = { maxAmtText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Max (Rp)", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (advCount > 0 || uiState.searchQuery.isNotBlank() || uiState.txFilter != TxFilter.ALL) {
                        TextButton(
                            onClick = {
                                catFilter = null
                                accFilter = null
                                minAmtText = ""
                                maxAmtText = ""
                                onSearchChange("")
                                onFilterChange(TxFilter.ALL)
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Reset Semua Filter", fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Pemilih bulan persis web
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(availableMonths) { m ->
                FilterChip(
                    selected = selectedMonth == m,
                    onClick = { selectedMonth = m },
                    label = { Text(if (m == "all") "Semua Bulan" else Formatters.monthLabel(m), fontSize = 12.sp) }
                )
            }
        }

        // Filter jenis transaksi
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(TxFilter.entries) { filter ->
                FilterChip(
                    selected = uiState.txFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label, fontSize = 12.sp) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        val grouped = list.groupBy { it.date }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (grouped.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            "Tidak ada transaksi yang cocok.",
                            modifier = Modifier.padding(20.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                grouped.forEach { (date, itemsOfDay) ->
                    val dayNet = itemsOfDay.sumOf {
                        when (it.type) {
                            "income" -> it.amount
                            "expense" -> -it.amount
                            else -> 0.0
                        }
                    }
                    item(key = "hdr-$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.friendlyDate(date),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (dayNet != 0.0) {
                                Text(
                                    text = fmt(dayNet, sign = true),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dayNet >= 0) IncomeGreen else ExpenseRed
                                )
                            }
                        }
                    }
                    items(itemsOfDay, key = { it.id }) { tx ->
                        val color = when (tx.type) {
                            "income" -> IncomeGreen
                            "transfer" -> TransferBlue
                            else -> ExpenseRed
                        }
                        val signedAmount = if (tx.type == "expense") -tx.amount else tx.amount
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(tx) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (tx.type == "transfer") "⇄" else uiState.categoryIcon(tx.categoryId), fontSize = 18.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = tx.note.ifBlank {
                                            if (tx.type == "transfer") "Transfer" else uiState.categoryName(tx.categoryId)
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (tx.type == "transfer" && tx.toAccountId != null) {
                                        "${uiState.accountName(tx.accountId)} → ${uiState.accountName(tx.toAccountId)}"
                                    } else {
                                        "${uiState.categoryName(tx.categoryId)} · ${uiState.accountName(tx.accountId)}"
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = fmt(signedAmount, sign = tx.type != "transfer"),
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        fontSize = 13.sp
                                    )
                                    IconButton(
                                        onClick = { pendingDelete = tx },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Transaksi?") },
            text = { Text("Transaksi ${fmt(tx.amount)} akan dihapus dan disinkronkan.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(tx.id)
                    pendingDelete = null
                }) { Text("Hapus", color = ExpenseRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SummaryCol(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
