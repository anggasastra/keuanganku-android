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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.AccountItem
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.components.WalletBadge
import com.anggasastra.keuanganku.ui.theme.EmeraldDeep
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.HeroGradientColors
import com.anggasastra.keuanganku.ui.theme.HeroGradientDarkColors

private data class WalletPreset(val name: String, val type: String)

private val WALLET_PRESETS = listOf(
    WalletPreset("BCA", "bank"),
    WalletPreset("Mandiri", "bank"),
    WalletPreset("BRI", "bank"),
    WalletPreset("BNI", "bank"),
    WalletPreset("Jago", "bank"),
    WalletPreset("SeaBank", "bank"),
    WalletPreset("GoPay", "ewallet"),
    WalletPreset("OVO", "ewallet"),
    WalletPreset("DANA", "ewallet"),
    WalletPreset("ShopeePay", "ewallet"),
    WalletPreset("Tunai", "cash")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    uiState: MainUiState,
    onAddWallet: (name: String, type: String, initialBalance: Double) -> Unit,
    onUpdateWallet: (id: Int, name: String, type: String, initialBalance: Double) -> Unit = { _, _, _, _ -> },
    onDeleteWallet: (id: Int) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    var showAdd by remember { mutableStateOf(false) }
    var editingAcc by remember { mutableStateOf<AccountItem?>(null) }
    var pendingDelete by remember { mutableStateOf<AccountItem?>(null) }
    val heroColors = if (uiState.darkMode) HeroGradientDarkColors else HeroGradientColors
    fun fmt(v: Double) = if (uiState.hideBalance) "Rp ••••••" else Formatters.rupiah(v)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
            Text(
                "Dompet & Rekening",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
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
            // Hero total saldo dompet persis web
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(heroColors))
                        .padding(18.dp)
                ) {
                    Column {
                        Text("Total Saldo Semua Dompet", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(fmt(uiState.totalBalance), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${uiState.workspace.accounts.size} dompet aktif",
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            items(uiState.workspace.accounts, key = { it.id }) { acc ->
                val txCount = uiState.workspace.transactions.count { it.accountId == acc.id || it.toAccountId == acc.id }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingAcc = acc },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WalletBadge(name = acc.name, type = acc.type, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(acc.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "${Formatters.accountTypeLabel(acc.type)} · $txCount transaksi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                fmt(uiState.balanceOf(acc.id)),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 15.sp
                            )
                        }
                        IconButton(onClick = { editingAcc = acc }) {
                            Icon(Icons.Default.Edit, contentDescription = "Ubah", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { pendingDelete = acc }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editingAcc != null) {
        val target = editingAcc
        var name by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        var type by remember(target) { mutableStateOf(target?.type ?: "bank") }
        var initialBalance by remember(target) {
            mutableStateOf(if (target != null && target.initialBalance != 0.0) target.initialBalance.toLong().toString() else "")
        }

        ModalBottomSheet(onDismissRequest = {
            showAdd = false
            editingAcc = null
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (target == null) "Tambah Dompet Baru" else "Ubah Dompet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (target == null) {
                    Text("Pilih cepat:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WALLET_PRESETS) { preset ->
                            FilterChip(
                                selected = name.equals(preset.name, ignoreCase = true),
                                onClick = {
                                    name = preset.name
                                    type = preset.type
                                },
                                label = { Text(preset.name, fontSize = 12.sp) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Dompet (mis. BCA, GoPay, Tunai)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("cash", "bank", "ewallet", "savings", "credit")) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(Formatters.accountTypeLabel(t)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = initialBalance,
                    onValueChange = { initialBalance = it.filter { c -> c.isDigit() || c == '-' } },
                    label = { Text("Saldo Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val initBal = initialBalance.toDoubleOrNull() ?: 0.0
                        if (target == null) {
                            onAddWallet(name, type, initBal)
                        } else {
                            onUpdateWallet(target.id, name, type, initBal)
                        }
                        showAdd = false
                        editingAcc = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) {
                    Text(if (target == null) "Simpan Dompet" else "Simpan Perubahan", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    pendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Dompet \"${acc.name}\"?") },
            text = { Text("Dompet hanya bisa dihapus jika tidak memiliki transaksi aktif.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWallet(acc.id)
                    pendingDelete = null
                }) { Text("Hapus", color = ExpenseRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}
