package com.anggasastra.keuanganku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.TransferBlue
import com.anggasastra.keuanganku.ui.theme.WarnAmber

private data class AlertRow(
    val title: String,
    val subtitle: String,
    val color: Color,
    val icon: ImageVector
)

@Composable
fun NotificationsScreen(
    uiState: MainUiState,
    onBack: () -> Unit
) {
    val month = Formatters.currentMonthIso()
    val alerts = buildList {
        uiState.workspace.budgets.filter { it.month == month && it.amount > 0 }.forEach { b ->
            val spent = uiState.spentForBudget(b)
            val pct = ((spent / b.amount) * 100).toInt()
            val name = b.name?.takeIf { it.isNotBlank() }
                ?: if (b.categoryId == null) "Anggaran Total" else uiState.categoryName(b.categoryId)
            if (spent >= b.amount) {
                add(
                    AlertRow(
                        "$name melewati batas ($pct%)",
                        "Terpakai ${Formatters.rupiah(spent)} dari ${Formatters.rupiah(b.amount)}",
                        ExpenseRed,
                        Icons.Default.Warning
                    )
                )
            } else if (pct >= 80) {
                add(
                    AlertRow(
                        "$name hampir penuh ($pct%)",
                        "Terpakai ${Formatters.rupiah(spent)} dari ${Formatters.rupiah(b.amount)}",
                        WarnAmber,
                        Icons.Default.Warning
                    )
                )
            }
        }

        uiState.workspace.debts.forEach { d ->
            val remain = (d.principal - uiState.paidForDebt(d.id)).coerceAtLeast(0.0)
            if (remain > 0 && !d.dueDate.isNullOrBlank()) {
                val label = if (d.direction == "debt") "Jatuh tempo hutang ke ${d.party}" else "Tagih piutang dari ${d.party}"
                add(
                    AlertRow(
                        label,
                        "Sisa ${Formatters.rupiah(remain)} · JT ${d.dueDate}",
                        if (d.direction == "debt") ExpenseRed else EmeraldPrimary,
                        Icons.Default.Event
                    )
                )
            }
        }

        uiState.workspace.recurring.filter { it.active }.forEach { r ->
            val title = r.note.ifBlank { uiState.categoryName(r.categoryId) }
            add(
                AlertRow(
                    "Jadwal rutin: $title",
                    "${Formatters.rupiah(r.amount)} · Berikutnya ${r.nextDate}",
                    TransferBlue,
                    Icons.Default.Repeat
                )
            )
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
            Text("Pengingat & Notifikasi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (alerts.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            "Semua aman! Tidak ada peringatan anggaran atau jatuh tempo saat ini.",
                            modifier = Modifier.padding(20.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(alerts) { alert ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(alert.color.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(alert.icon, contentDescription = null, tint = alert.color, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(alert.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(alert.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
