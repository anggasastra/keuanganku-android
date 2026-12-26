package com.anggasastra.keuanganku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.ui.MainUiState
import com.anggasastra.keuanganku.ui.components.WalletBadge
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.HeroGradientColors
import com.anggasastra.keuanganku.ui.theme.HeroGradientDarkColors
import com.anggasastra.keuanganku.ui.theme.IncomeGreen
import com.anggasastra.keuanganku.ui.theme.OceanBlue
import com.anggasastra.keuanganku.ui.theme.TransferBlue
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DONUT_PALETTE = listOf(
    Color(0xFF0F9D76),
    Color(0xFF0EA5E9),
    Color(0xFFF59E0B),
    Color(0xFFE5484D),
    Color(0xFF8B5CF6),
    Color(0xFF94A3B8)
)

private data class MonthPoint(
    val key: String,
    val label: String,
    val inc: Double,
    val exp: Double
) {
    val net: Double get() = inc - exp
}

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onSync: () -> Unit,
    onToggleHideBalance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSelectBook: (String) -> Unit,
    onOpenSavings: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenNetWorth: () -> Unit,
    onOpenAssistant: () -> Unit,
    onEditTx: (TransactionItem) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onSeeWallets: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val greeting = when (LocalTime.now().hour) {
        in 0..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..18 -> "Selamat sore"
        else -> "Selamat malam"
    }
    val firstName = uiState.userName.trim().split(" ").firstOrNull().orEmpty()
    fun fmt(v: Double, sign: Boolean = false) =
        if (uiState.hideBalance) "Rp ••••••" else Formatters.rupiah(v, showSign = sign)

    val net = uiState.monthIncome - uiState.monthExpense
    val savingRate = if (uiState.monthIncome > 0) ((net / uiState.monthIncome) * 100).toInt().coerceAtLeast(-999) else 0
    val heroColors = if (uiState.darkMode) HeroGradientDarkColors else HeroGradientColors
    val thisMonth = Formatters.currentMonthIso()
    val thisMonthLabel = Formatters.monthLabel(thisMonth)
    val idLocale = remember { Locale("in", "ID") }

    // 6-month interactive series
    val last6Months = remember(uiState.activeBookTransactions) {
        (5 downTo 0).map { offset ->
            val ym = LocalDate.now().minusMonths(offset.toLong())
            val key = ym.format(DateTimeFormatter.ofPattern("yyyy-MM"))
            val label = ym.format(DateTimeFormatter.ofPattern("MMM", idLocale))
            val inc = uiState.activeBookTransactions.filter { it.type == "income" && it.date.startsWith(key) }.sumOf { it.amount }
            val exp = uiState.activeBookTransactions.filter { it.type == "expense" && it.date.startsWith(key) }.sumOf { it.amount }
            MonthPoint(key = key, label = label, inc = inc, exp = exp)
        }
    }
    var selectedMonthIdx by remember { mutableIntStateOf(5) }
    val selectedMonth = last6Months.getOrNull(selectedMonthIdx) ?: last6Months.last()
    val maxBar = last6Months.flatMap { listOf(it.inc, it.exp) }.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0

    // Donut slices for current month expenses (top 5 + Lainnya)
    val slices = remember(uiState.activeBookTransactions, uiState.workspace.categories, thisMonth) {
        val grouped = uiState.activeBookTransactions
            .filter { it.type == "expense" && it.date.startsWith(thisMonth) }
            .groupBy { it.categoryId }
            .map { (cid, list) -> "${uiState.categoryIcon(cid)} ${uiState.categoryName(cid)}" to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
        val top = grouped.take(5).toMutableList()
        val rest = grouped.drop(5).sumOf { it.second }
        if (rest > 0.0) top.add("🧩 Lainnya" to rest)
        top.toList()
    }
    val totalExpMonth = slices.sumOf { it.second }
    var activeSliceIdx by remember { mutableStateOf<Int?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header persis web: eyebrow greeting + judul "Dashboard" + eye toggle + bell + sync
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (firstName.isNotBlank()) "$greeting, $firstName" else greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedColor,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Dashboard",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleHideBalance) {
                        Icon(
                            if (uiState.hideBalance) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = "Sembunyikan Saldo",
                            tint = mutedColor
                        )
                    }
                    IconButton(onClick = onOpenNotifications) {
                        BadgedBox(
                            badge = {
                                if (uiState.notificationCount > 0) {
                                    Badge { Text(uiState.notificationCount.coerceAtMost(9).toString()) }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifikasi",
                                tint = mutedColor
                            )
                        }
                    }
                    if (uiState.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                            color = primaryColor
                        )
                    } else {
                        IconButton(onClick = onSync) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Perbarui", tint = primaryColor)
                        }
                    }
                    // User Avatar pill matching mobile web header (tap -> Pengaturan & Cek Update)
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = firstName.firstOrNull()?.uppercase() ?: ""
                        if (initial.isNotBlank()) {
                            Text(
                                text = initial,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryColor
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = "Pengaturan",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Cash Book switcher
        if (uiState.workspace.cashBooks.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.workspace.cashBooks, key = { it.id }) { book ->
                        FilterChip(
                            selected = uiState.selectedBookId == book.id,
                            onClick = { onSelectBook(book.id) },
                            label = { Text("${book.icon} ${book.name}") }
                        )
                    }
                }
            }
        }

        // Hero Saldo Total Card — terpisah persis web (.balance-card)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(heroColors))
                    .clickable { onSeeWallets() }
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Saldo Total",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Dompet Saya",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = fmt(uiState.totalBalance),
                        color = Color.White,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${uiState.workspace.accounts.size} dompet · ${uiState.activeBookTransactions.size} transaksi",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 2 KPI Cards terpisah berdampingan persis web (.kpi-card)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    modifier = Modifier.weight(1f),
                    title = "Pemasukan",
                    monthLabel = thisMonthLabel,
                    amount = fmt(uiState.monthIncome),
                    pillText = if (uiState.monthIncome > 0) "Tabungan $savingRate%" else "Tabungan —",
                    pillState = when {
                        uiState.monthIncome <= 0.0 -> 0
                        savingRate >= 20 -> 1
                        else -> -1
                    },
                    isIncome = true,
                    onClick = onSeeAllTransactions
                )
                KpiCard(
                    modifier = Modifier.weight(1f),
                    title = "Pengeluaran",
                    monthLabel = thisMonthLabel,
                    amount = fmt(uiState.monthExpense),
                    pillText = "Selisih ${fmt(net, sign = true)}",
                    pillState = if (net > 0.0) 1 else if (net < 0.0) -1 else 0,
                    isIncome = false,
                    onClick = onSeeAllTransactions
                )
            }
        }

        // Quick Actions Strip persis web: Tabungan | Hutang | Net Worth | Tanya AI
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionBtn(Modifier.weight(1f), "Tabungan", Icons.Outlined.Savings, true, onOpenSavings)
                QuickActionBtn(Modifier.weight(1f), "Hutang", Icons.Outlined.Handshake, false, onOpenDebts)
                QuickActionBtn(Modifier.weight(1f), "Net Worth", Icons.Outlined.Balance, false, onOpenNetWorth)
                QuickActionBtn(Modifier.weight(1f), "Tanya AI", Icons.Outlined.AutoAwesome, false, onOpenAssistant)
            }
        }

        // Arus Kas 6 Bulan — interaktif persis web
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                border = BorderStroke(1.dp, outlineColor),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Arus Kas 6 Bulan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot(primaryColor, "Masuk")
                            LegendDot(errorColor, "Keluar")
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    // Detail strip untuk bulan yang dipilih
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            Formatters.monthLabel(selectedMonth.key),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniPill(
                                text = when {
                                    uiState.hideBalance -> "•••"
                                    selectedMonth.inc > 0.0 -> "+${Formatters.shortRupiah(selectedMonth.inc)}"
                                    else -> "Rp 0"
                                },
                                color = primaryColor
                            )
                            MiniPill(
                                text = when {
                                    uiState.hideBalance -> "•••"
                                    selectedMonth.exp > 0.0 -> "-${Formatters.shortRupiah(selectedMonth.exp)}"
                                    else -> "Rp 0"
                                },
                                color = errorColor
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        last6Months.forEachIndexed { idx, pt ->
                            val isActive = idx == selectedMonthIdx
                            val incH = ((pt.inc / maxBar) * 76).toFloat().coerceAtLeast(if (pt.inc > 0) 4f else 2f)
                            val expH = ((pt.exp / maxBar) * 76).toFloat().coerceAtLeast(if (pt.exp > 0) 4f else 2f)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isActive) primaryColor.copy(alpha = 0.08f) else Color.Transparent
                                    )
                                    .clickable { selectedMonthIdx = idx }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.height(78.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(10.dp)
                                            .height(incH.dp)
                                            .background(primaryColor, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(10.dp)
                                            .height(expH.dp)
                                            .background(errorColor, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    pt.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) MaterialTheme.colorScheme.onSurface else mutedColor
                                )
                                Text(
                                    if (pt.inc > 0 || pt.exp > 0) {
                                        if (uiState.hideBalance) "•••" else Formatters.shortRupiah(pt.exp)
                                    } else "—",
                                    fontSize = 10.sp,
                                    color = mutedColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Komposisi Pengeluaran (Donut Chart interaktif dengan total di tengah)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                border = BorderStroke(1.dp, outlineColor),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Komposisi Pengeluaran", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(thisMonthLabel, fontSize = 12.sp, color = mutedColor)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (slices.isEmpty() || totalExpMonth <= 0.0) {
                        Text(
                            "Belum ada pengeluaran bulan ini.",
                            color = mutedColor,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        val highlighted = activeSliceIdx?.let { slices.getOrNull(it) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(124.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(116.dp)) {
                                    var startAngle = -90f
                                    slices.forEachIndexed { idx, (_, amt) ->
                                        val sweep = ((amt / totalExpMonth) * 360.0).toFloat()
                                        val isSel = activeSliceIdx == idx
                                        drawArc(
                                            color = DONUT_PALETTE[idx % DONUT_PALETTE.size],
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = if (isSel) 28f else 20f, cap = StrokeCap.Butt)
                                        )
                                        startAngle += sweep
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = highlighted?.let {
                                            "${((it.second / totalExpMonth) * 100).toInt()}%"
                                        } ?: "Total",
                                        fontSize = 10.sp,
                                        color = mutedColor
                                    )
                                    Text(
                                        text = if (uiState.hideBalance) "•••" else Formatters.shortRupiah(
                                            highlighted?.second ?: totalExpMonth
                                        ),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                slices.forEachIndexed { idx, (label, amt) ->
                                    val pct = ((amt / totalExpMonth) * 100).toInt()
                                    val isSel = activeSliceIdx == idx
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                                            )
                                            .clickable {
                                                activeSliceIdx = if (isSel) null else idx
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                Modifier
                                                    .size(9.dp)
                                                    .background(DONUT_PALETTE[idx % DONUT_PALETTE.size], CircleShape)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                label,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text("$pct%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Net Worth Mini Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenNetWorth() },
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                border = BorderStroke(1.dp, outlineColor),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Kekayaan Bersih", style = MaterialTheme.typography.labelMedium, color = mutedColor)
                        Text(fmt(uiState.netWorth), fontWeight = FontWeight.Bold, color = primaryColor, fontSize = 17.sp)
                    }
                    Text("Lihat detail →", color = OceanBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Wallets Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dompet & Rekening", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onSeeWallets) {
                    Text("Lihat semua", color = primaryColor)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(uiState.workspace.accounts, key = { it.id }) { acc ->
                    Card(
                        modifier = Modifier
                            .width(172.dp)
                            .clickable { onSeeWallets() },
                        colors = CardDefaults.cardColors(containerColor = surfaceColor),
                        border = BorderStroke(1.dp, outlineColor),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                WalletBadge(name = acc.name, type = acc.type, size = 32.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = acc.name,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(Formatters.accountTypeLabel(acc.type), style = MaterialTheme.typography.labelSmall, color = mutedColor)
                            Text(fmt(uiState.balanceOf(acc.id)), fontWeight = FontWeight.Bold, color = primaryColor, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Recent Transactions (7 items, tap to edit)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transaksi Terbaru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onSeeAllTransactions) {
                    Text("Lihat semua", color = primaryColor)
                }
            }
        }

        val recent = uiState.activeBookTransactions.take(7)
        if (recent.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    border = BorderStroke(1.dp, outlineColor),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "Belum ada transaksi. Tekan tombol + untuk mencatat.",
                        modifier = Modifier.padding(16.dp),
                        color = mutedColor
                    )
                }
            }
        } else {
            items(recent, key = { it.id }) { tx ->
                val color = when (tx.type) {
                    "income" -> IncomeGreen
                    "transfer" -> TransferBlue
                    else -> ExpenseRed
                }
                val signedAmount = if (tx.type == "expense") -tx.amount else tx.amount
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditTx(tx) },
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    border = BorderStroke(1.dp, outlineColor),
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
                                .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (tx.type == "transfer") "⇄" else uiState.categoryIcon(tx.categoryId), fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tx.note.ifBlank {
                                    if (tx.type == "transfer") "Transfer" else uiState.categoryName(tx.categoryId)
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uiState.accountName(tx.accountId)} · ${Formatters.friendlyDate(tx.date)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor
                            )
                        }
                        Text(
                            text = fmt(signedAmount, sign = tx.type != "transfer"),
                            fontWeight = FontWeight.Bold,
                            color = color,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier = Modifier,
    title: String,
    monthLabel: String,
    amount: String,
    pillText: String,
    pillState: Int, // 1 = positive, -1 = negative, 0 = neutral
    isIncome: Boolean,
    onClick: () -> Unit
) {
    val accent = if (isIncome) IncomeGreen else ExpenseRed
    val pillColor = when (pillState) {
        1 -> IncomeGreen
        -1 -> ExpenseRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val pillBg = when (pillState) {
        1 -> IncomeGreen.copy(alpha = 0.12f)
        -1 -> ExpenseRed.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(monthLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(accent.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                amount,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(pillBg, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    pillText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pillColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun QuickActionBtn(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
