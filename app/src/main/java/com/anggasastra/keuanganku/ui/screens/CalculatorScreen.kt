package com.anggasastra.keuanganku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.ui.theme.EmeraldPrimary
import com.anggasastra.keuanganku.ui.theme.ExpenseRed
import com.anggasastra.keuanganku.ui.theme.WarnAmber
import kotlin.math.pow

@Composable
fun CalculatorScreen(
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val tabs = listOf("Kalkulator", "Boleh Beli?", "Dana Darurat", "Cicilan / KPR")
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Alat Keuangan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(tabs) { idx, title ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(title, fontSize = 12.sp) }
                )
            }
        }

        when (selectedTab) {
            0 -> QuickPercentCalculator()
            1 -> AffordabilityCalculator()
            2 -> EmergencyFundCalculator()
            else -> LoanCalculator()
        }
    }
}

@Composable
private fun QuickPercentCalculator() {
    var base by remember { mutableStateOf("1000000") }
    var pct by remember { mutableStateOf("20") }
    val b = base.toDoubleOrNull() ?: 0.0
    val p = pct.toDoubleOrNull() ?: 0.0
    val part = b * (p / 100.0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Hitung Cepat Persentase & Diskon", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedTextField(
                value = base,
                onValueChange = { base = it.filter(Char::isDigit) },
                label = { Text("Nominal Dasar (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pct,
                onValueChange = { pct = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Persentase (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ResultRow("Nilai ${p}%", Formatters.rupiah(part), EmeraldPrimary)
            ResultRow("Setelah Diskon", Formatters.rupiah(b - part), MaterialTheme.colorScheme.onSurface)
            ResultRow("Setelah Ditambah (+Pajak)", Formatters.rupiah(b + part), WarnAmber)
        }
    }
}

@Composable
private fun AffordabilityCalculator() {
    var itemPrice by remember { mutableStateOf("2500000") }
    var monthlyIncome by remember { mutableStateOf("8000000") }
    var savings by remember { mutableStateOf("10000000") }
    val price = itemPrice.toDoubleOrNull() ?: 0.0
    val inc = monthlyIncome.toDoubleOrNull() ?: 1.0
    val sav = savings.toDoubleOrNull() ?: 0.0
    val pctIncome = (price / inc.coerceAtLeast(1.0)) * 100.0
    val leftSavings = sav - price
    val verdict = when {
        price <= 0 -> "Masukkan harga barang."
        leftSavings < 0 -> "Belum aman — tabungan tidak mencukupi."
        pctIncome > 50 && leftSavings < inc * 2 -> "Tunggu dulu — porsi cukup besar terhadap penghasilan."
        else -> "Aman dibeli — kondisi kas tetap sehat."
    }
    val vColor = when {
        verdict.startsWith("Aman") -> EmeraldPrimary
        verdict.startsWith("Tunggu") -> WarnAmber
        else -> ExpenseRed
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Cek: Boleh Beli Sekarang?", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedTextField(
                value = itemPrice,
                onValueChange = { itemPrice = it.filter(Char::isDigit) },
                label = { Text("Harga Barang (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = monthlyIncome,
                onValueChange = { monthlyIncome = it.filter(Char::isDigit) },
                label = { Text("Pemasukan / Bulan (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = savings,
                onValueChange = { savings = it.filter(Char::isDigit) },
                label = { Text("Saldo Tabungan Saat Ini (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(verdict, color = vColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            ResultRow("Porsi vs Gaji", "${pctIncome.toInt()}%", vColor)
            ResultRow("Sisa Tabungan", Formatters.rupiah(leftSavings), if (leftSavings >= 0) EmeraldPrimary else ExpenseRed)
        }
    }
}

@Composable
private fun EmergencyFundCalculator() {
    var monthlyExpense by remember { mutableStateOf("4000000") }
    var monthsTarget by remember { mutableStateOf("6") }
    var currentFund by remember { mutableStateOf("10000000") }
    val exp = monthlyExpense.toDoubleOrNull() ?: 0.0
    val m = (monthsTarget.toIntOrNull() ?: 6).coerceIn(1, 24)
    val cur = currentFund.toDoubleOrNull() ?: 0.0
    val target = exp * m
    val gap = (target - cur).coerceAtLeast(0.0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Target Dana Darurat Ideal", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedTextField(
                value = monthlyExpense,
                onValueChange = { monthlyExpense = it.filter(Char::isDigit) },
                label = { Text("Pengeluaran Rutin / Bulan (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = monthsTarget,
                onValueChange = { monthsTarget = it.filter(Char::isDigit) },
                label = { Text("Target Bulan (3–12)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentFund,
                onValueChange = { currentFund = it.filter(Char::isDigit) },
                label = { Text("Dana Darurat Saat Ini (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ResultRow("Target Ideal ($m bln)", Formatters.rupiah(target), EmeraldPrimary)
            ResultRow("Kekurangan", Formatters.rupiah(gap), if (gap == 0.0) EmeraldPrimary else WarnAmber)
        }
    }
}

@Composable
private fun LoanCalculator() {
    var principalText by remember { mutableStateOf("100000000") }
    var annualRateText by remember { mutableStateOf("8.5") }
    var tenorMonthsText by remember { mutableStateOf("60") }

    val principal = principalText.toDoubleOrNull() ?: 0.0
    val annualRate = annualRateText.toDoubleOrNull() ?: 0.0
    val months = (tenorMonthsText.toIntOrNull() ?: 12).coerceAtLeast(1)
    val monthlyRate = annualRate / 100.0 / 12.0
    val installment = if (monthlyRate == 0.0) {
        principal / months
    } else {
        principal * (monthlyRate * (1 + monthlyRate).pow(months)) / ((1 + monthlyRate).pow(months) - 1)
    }
    val totalPay = installment * months
    val totalInterest = totalPay - principal

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Simulasi Cicilan / KPR", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedTextField(
                value = principalText,
                onValueChange = { principalText = it.filter(Char::isDigit) },
                label = { Text("Pokok Pinjaman (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = annualRateText,
                onValueChange = { annualRateText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Bunga per Tahun (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tenorMonthsText,
                onValueChange = { tenorMonthsText = it.filter(Char::isDigit) },
                label = { Text("Tenor (Bulan)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ResultRow("Cicilan / Bulan", Formatters.rupiah(installment), EmeraldPrimary)
            ResultRow("Total Bunga", Formatters.rupiah(totalInterest), WarnAmber)
            ResultRow("Total Pembayaran", Formatters.rupiah(totalPay), MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
