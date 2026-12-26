package com.anggasastra.keuanganku.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.ui.MainUiState

private data class GridMenuItem(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun MoreScreen(
    uiState: MainUiState,
    onOpenWallets: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenNetWorth: () -> Unit,
    onOpenSplitBill: () -> Unit,
    onOpenReceiptOcr: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenImportCsv: () -> Unit,
    onOpenCalculator: (Int) -> Unit,
    onOpenReports: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAutoCapture: () -> Unit,
    onOpenSettings: () -> Unit
) {
    // Disusun persis mengikuti src/pages/More.tsx (Analisis & AI, Pengelolaan, Alat)
    val analysisItems = listOf(
        GridMenuItem("Laporan", Icons.Outlined.Assessment, onOpenReports),
        GridMenuItem("AI Insight", Icons.Outlined.AutoAwesome, onOpenAssistant),
        GridMenuItem("AI Chatbot", Icons.Outlined.AutoAwesome, onOpenAssistant),
        GridMenuItem("Net Worth", Icons.Outlined.Balance, onOpenNetWorth)
    )
    val manageItems = listOf(
        GridMenuItem("Dompet", Icons.Outlined.AccountBalanceWallet, onOpenWallets),
        GridMenuItem("Split Bill", Icons.Outlined.Group, onOpenSplitBill),
        GridMenuItem("Hutang & Piutang", Icons.Outlined.Handshake, onOpenDebts),
        GridMenuItem("Target Tabungan", Icons.Outlined.Savings, onOpenSavings),
        GridMenuItem("Tagihan Rutin", Icons.Outlined.Repeat, onOpenRecurring),
        GridMenuItem("Kategori", Icons.Outlined.Category, onOpenCategories)
    )
    val toolsItems = listOf(
        GridMenuItem("Kalkulator", Icons.Outlined.Calculate) { onOpenCalculator(0) },
        GridMenuItem("Boleh Beli?", Icons.Outlined.ShoppingBag) { onOpenCalculator(1) },
        GridMenuItem("Dana Darurat", Icons.Outlined.HealthAndSafety) { onOpenCalculator(2) },
        GridMenuItem("Cicilan / KPR", Icons.Outlined.CreditCard) { onOpenCalculator(3) },
        GridMenuItem("Import Mutasi", Icons.Outlined.UploadFile, onOpenImportCsv),
        GridMenuItem("Foto Struk", Icons.Outlined.DocumentScanner, onOpenReceiptOcr),
        GridMenuItem("Auto-Catat Bank", Icons.Outlined.NotificationsActive, onOpenAutoCapture),
        GridMenuItem("Pengaturan", Icons.Outlined.Settings, onOpenSettings)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    "Lainnya",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    uiState.userEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item { SectionHeader("Analisis & AI") }
        item { TwoColMenuGrid(analysisItems) }

        item { SectionHeader("Pengelolaan") }
        item { TwoColMenuGrid(manageItems) }

        item { SectionHeader("Alat") }
        item { TwoColMenuGrid(toolsItems) }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 2.dp)
    )
}

@Composable
private fun TwoColMenuGrid(items: List<GridMenuItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { item ->
                    CompactMenuCard(modifier = Modifier.weight(1f), item = item)
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CompactMenuCard(
    modifier: Modifier = Modifier,
    item: GridMenuItem
) {
    Card(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { item.onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                item.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
