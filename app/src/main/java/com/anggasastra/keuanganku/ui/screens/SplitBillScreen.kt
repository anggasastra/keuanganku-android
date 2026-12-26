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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.EmeraldDeep
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary
import com.anggasastra.keuanganku.ui.theme.SurfaceBg
import com.anggasastra.keuanganku.ui.theme.TextSecondary

@Composable
fun SplitBillScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSaveSplit: (
        title: String,
        total: Double,
        accountId: Int,
        categoryId: Int?,
        participants: List<String>,
        includeSelf: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var newPerson by remember { mutableStateOf("") }
    var includeSelf by remember { mutableStateOf(true) }
    var accountId by remember { mutableStateOf(uiState.workspace.accounts.firstOrNull()?.id ?: 0) }
    val expenseCats = remember(uiState.workspace.categories) {
        uiState.workspace.categories.filter { it.type == "expense" }
    }
    var categoryId by remember { mutableStateOf(expenseCats.firstOrNull()?.id) }
    val participants = remember { mutableStateListOf<String>() }

    val total = totalText.toDoubleOrNull() ?: 0.0
    val headCount = participants.size + if (includeSelf) 1 else 0
    val perPerson = if (headCount > 0) total / headCount else 0.0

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
            Text("Split Bill", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Nama Tagihan (mis. Makan Malam)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = totalText,
                            onValueChange = { totalText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Total Tagihan (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = includeSelf, onCheckedChange = { includeSelf = it })
                            Text("Sertakan saya dalam pembagian rata")
                        }
                        if (uiState.workspace.accounts.isNotEmpty()) {
                            Text("Bayar dari Dompet", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.workspace.accounts, key = { it.id }) { acc ->
                                    FilterChip(
                                        selected = accountId == acc.id,
                                        onClick = { accountId = acc.id },
                                        label = { Text(acc.name) }
                                    )
                                }
                            }
                        }
                        if (expenseCats.isNotEmpty()) {
                            Text("Kategori", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(expenseCats, key = { it.id }) { cat ->
                                    FilterChip(
                                        selected = categoryId == cat.id,
                                        onClick = { categoryId = cat.id },
                                        label = { Text("${cat.icon} ${cat.name}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Teman / Peserta (${participants.size})", fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPerson,
                                onValueChange = { newPerson = it },
                                label = { Text("Nama teman") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val clean = newPerson.trim()
                                    if (clean.isNotEmpty()) {
                                        participants.add(clean)
                                        newPerson = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                        participants.forEachIndexed { idx, name ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                Text(Formatters.rupiah(perPerson), color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { participants.removeAt(idx) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Bagian per Orang ($headCount orang)", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                        Text(
                            Formatters.rupiah(perPerson),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Porsi teman otomatis dicatat sebagai Piutang.",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onSaveSplit(
                            title.ifBlank { "Split Bill" },
                            total,
                            accountId,
                            categoryId,
                            participants.toList(),
                            includeSelf
                        )
                        onBack()
                    },
                    enabled = total > 0 && headCount > 0 && accountId > 0 && participants.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan Split Bill", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
