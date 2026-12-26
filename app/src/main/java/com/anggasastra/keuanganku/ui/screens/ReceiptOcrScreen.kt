package com.anggasastra.keuanganku.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

@Composable
fun ReceiptOcrScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSaveExpense: (amount: Double, accountId: Int, categoryId: Int?, date: String, note: String) -> Unit
) {
    val context = LocalContext.current
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Ambil foto struk atau pilih dari galeri untuk membaca nominal otomatis.") }
    var rawText by remember { mutableStateOf("") }

    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(Formatters.todayIso()) }
    var accountId by remember { mutableStateOf(uiState.workspace.accounts.firstOrNull()?.id ?: 0) }
    val expenseCats = remember(uiState.workspace.categories) {
        uiState.workspace.categories.filter { it.type == "expense" }
    }
    var categoryId by remember { mutableStateOf(expenseCats.firstOrNull()?.id) }

    fun scanBitmap(bmp: Bitmap) {
        previewBitmap = bmp
        isScanning = true
        statusMsg = "Membaca teks struk..."
        val image = InputImage.fromBitmap(bmp, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                isScanning = false
                val full = visionText.text.trim()
                rawText = full
                if (full.isBlank()) {
                    statusMsg = "Teks tidak terbaca. Coba foto lebih terang & dekat."
                    return@addOnSuccessListener
                }
                val detected = extractReceiptFields(full)
                if (detected.amount != null) {
                    amountText = detected.amount.toLong().toString()
                }
                if (detected.merchant.isNotBlank()) {
                    note = detected.merchant
                }
                statusMsg = if (detected.amount != null) {
                    "Berhasil membaca nominal! Periksa kembali sebelum menyimpan."
                } else {
                    "Teks terbaca, tetapi nominal total belum terdeteksi otomatis. Silakan isi manual."
                }
            }
            .addOnFailureListener {
                isScanning = false
                statusMsg = "Gagal memproses gambar struk. Silakan coba lagi."
            }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) scanBitmap(bmp)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src).copy(Bitmap.Config.ARGB_8888, false)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
        }.onSuccess { scanBitmap(it) }
            .onFailure { statusMsg = "Gagal membuka gambar dari galeri." }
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
            Text("Scan Struk", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                        Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { cameraLauncher.launch(null) },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kamera")
                            }
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Galeri", color = EmeraldDeep)
                            }
                        }
                        if (isScanning) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EmeraldPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("Memindai struk secara lokal...", fontSize = 12.sp, color = EmeraldDeep)
                            }
                        }
                        previewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Pratinjau Struk",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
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
                        Text("Detail Transaksi", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Total Nominal (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Toko / Catatan") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text("Tanggal (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        if (uiState.workspace.accounts.isNotEmpty()) {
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
                        val amount = amountText.toDoubleOrNull() ?: 0.0
                        Button(
                            onClick = {
                                onSaveExpense(amount, accountId, categoryId, date, note.ifBlank { "Belanja (Scan Struk)" })
                                onBack()
                            },
                            enabled = amount > 0 && accountId > 0,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Simpan ke Pengeluaran", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (rawText.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Teks Hasil Scan", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(rawText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private data class ReceiptParsed(val merchant: String, val amount: Double?)

private fun extractReceiptFields(fullText: String): ReceiptParsed {
    val lines = fullText.lines().map { it.trim() }.filter { it.isNotBlank() }
    val merchant = lines.firstOrNull { line ->
        line.length in 3..40 && !line.all { it.isDigit() || it == '-' || it == '/' }
    }.orEmpty()

    val moneyRegex = Regex("""(?:rp\.?|idr)?\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,})""", RegexOption.IGNORE_CASE)
    val priorityKeywords = listOf("grand total", "total bayar", "total belanja", "jumlah bayar", "total")

    var bestTotal: Double? = null
    for (kw in priorityKeywords) {
        val hitLine = lines.lastOrNull { it.lowercase().contains(kw) && !it.lowercase().contains("subtotal") }
        if (hitLine != null) {
            val valFound = moneyRegex.findAll(hitLine)
                .mapNotNull { parseIdMoney(it.groupValues[1]) }
                .maxOrNull()
            if (valFound != null && valFound >= 500.0) {
                bestTotal = valFound
                break
            }
        }
    }

    if (bestTotal == null) {
        bestTotal = lines.flatMap { moneyRegex.findAll(it).toList() }
            .mapNotNull { parseIdMoney(it.groupValues[1]) }
            .filter { it in 500.0..500_000_000.0 }
            .maxOrNull()
    }

    return ReceiptParsed(merchant = merchant, amount = bestTotal)
}

private fun parseIdMoney(raw: String): Double? {
    val cleaned = raw.replace(Regex("""[.,]\d{2}$"""), "").replace(Regex("[^0-9]"), "")
    return cleaned.toDoubleOrNull()
}
