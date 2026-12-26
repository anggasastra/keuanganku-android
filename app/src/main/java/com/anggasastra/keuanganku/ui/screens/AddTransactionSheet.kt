package com.anggasastra.keuanganku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.ExpressionCalc
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary

private val PAYMENT_METHODS = listOf("Tunai", "QRIS", "Transfer", "Debit", "Kredit", "E-Wallet")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    uiState: MainUiState,
    initialTx: TransactionItem? = null,
    onOpenOcr: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        amount: Double,
        accountId: Int,
        toAccountId: Int?,
        categoryId: Int?,
        date: String,
        note: String,
        paymentMethod: String?
    ) -> Unit
) {
    var type by remember(initialTx?.id) { mutableStateOf(initialTx?.type ?: "expense") }
    var amountText by remember(initialTx?.id) {
        mutableStateOf(initialTx?.amount?.toLong()?.toString().orEmpty())
    }
    var note by remember(initialTx?.id) { mutableStateOf(initialTx?.note.orEmpty()) }
    var date by remember(initialTx?.id) { mutableStateOf(initialTx?.date ?: Formatters.todayIso()) }
    var paymentMethod by remember(initialTx?.id) { mutableStateOf(initialTx?.paymentMethod.orEmpty()) }
    var accountId by remember(initialTx?.id) {
        mutableStateOf(initialTx?.accountId ?: uiState.workspace.accounts.firstOrNull()?.id ?: 0)
    }
    var toAccountId by remember(initialTx?.id) {
        mutableStateOf(initialTx?.toAccountId ?: uiState.workspace.accounts.getOrNull(1)?.id)
    }
    val matchingCategories = remember(type, uiState.workspace.categories) {
        uiState.workspace.categories.filter { it.type == type }
    }
    var categoryId by remember(type, initialTx?.id) {
        mutableStateOf(
            if (initialTx != null && initialTx.type == type) initialTx.categoryId
            else matchingCategories.firstOrNull()?.id
        )
    }

    val evaluatedAmount = remember(amountText) { ExpressionCalc.evaluate(amountText) }
    val showCalcHint = amountText.isNotBlank() &&
        (amountText.any { it in "+-*/%x×÷kKmMrRjJ" || it == ',' })

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (initialTx == null) "Catat Transaksi" else "Edit Transaksi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (initialTx == null && onOpenOcr != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenOcr()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Foto Struk", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("expense" to "Pengeluaran", "income" to "Pemasukan", "transfer" to "Transfer")) { (k, l) ->
                    FilterChip(
                        selected = type == k,
                        onClick = { type = k },
                        label = { Text(l) }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Nominal (bisa hitung: 50rb+25rb)") },
                    placeholder = { Text("Contoh: 50rb+15rb atau 1,5jt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                if (showCalcHint) {
                    Text(
                        text = if (evaluatedAmount != null) "= ${Formatters.rupiah(evaluatedAmount)}" else "Format ekspresi belum valid",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (evaluatedAmount != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            Text("Dompet", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.workspace.accounts, key = { it.id }) { acc ->
                    FilterChip(
                        selected = accountId == acc.id,
                        onClick = { accountId = acc.id },
                        label = { Text(acc.name) }
                    )
                }
            }

            if (type == "transfer") {
                Text("Ke Dompet", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.workspace.accounts.filter { it.id != accountId }, key = { it.id }) { acc ->
                        FilterChip(
                            selected = toAccountId == acc.id,
                            onClick = { toAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }
            } else if (matchingCategories.isNotEmpty()) {
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matchingCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text("${cat.icon} ${cat.name}") }
                        )
                    }
                }
            }

            Text("Metode Bayar (opsional)", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PAYMENT_METHODS) { m ->
                    FilterChip(
                        selected = paymentMethod.equals(m, ignoreCase = true),
                        onClick = { paymentMethod = if (paymentMethod.equals(m, ignoreCase = true)) "" else m },
                        label = { Text(m) }
                    )
                }
            }

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Tanggal (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            val amount = evaluatedAmount ?: 0.0
            val valid = amount > 0 && accountId > 0 && (type != "transfer" || toAccountId != null)
            Button(
                onClick = {
                    onSave(type, amount, accountId, toAccountId, categoryId, date, note, paymentMethod.ifBlank { null })
                    onDismiss()
                },
                enabled = valid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(
                    if (initialTx == null) "Simpan Transaksi" else "Simpan Perubahan",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
