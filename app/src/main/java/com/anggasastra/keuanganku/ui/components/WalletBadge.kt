package com.anggasastra.keuanganku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WalletBadge(name: String, type: String, size: Dp = 40.dp) {
    val lower = name.lowercase()
    val (label, bg) = when {
        lower.contains("bca") -> "BCA" to Color(0xFF005CAA)
        lower.contains("mandiri") || lower.contains("livin") -> "MDR" to Color(0xFF003D79)
        lower.contains("bri") -> "BRI" to Color(0xFF00529C)
        lower.contains("bni") || lower.contains("wondr") -> "BNI" to Color(0xFFF15A24)
        lower.contains("bsi") -> "BSI" to Color(0xFF00A39D)
        lower.contains("cimb") || lower.contains("octo") -> "CIMB" to Color(0xFF790008)
        lower.contains("jago") -> "JAGO" to Color(0xFF7C3AED)
        lower.contains("seabank") -> "SEA" to Color(0xFFEE4D2D)
        lower.contains("jenius") -> "JEN" to Color(0xFF00A6E8)
        lower.contains("gopay") -> "GP" to Color(0xFF00AA13)
        lower.contains("ovo") -> "OVO" to Color(0xFF4C3494)
        lower.contains("dana") -> "DANA" to Color(0xFF118EEA)
        lower.contains("shopee") -> "SPY" to Color(0xFFEE4D2D)
        lower.contains("linkaja") -> "LINK" to Color(0xFFE11D48)
        type == "cash" -> "RP" to Color(0xFF0B4635)
        type == "savings" -> "TAB" to Color(0xFFD97706)
        type == "credit" -> "CC" to Color(0xFFDC2626)
        else -> name.take(3).uppercase().ifBlank { "DM" } to Color(0xFF0F9D76)
    }

    Box(
        modifier = Modifier
            .size(size)
            .background(bg, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (label.length >= 4) 9.sp else 11.sp,
            maxLines = 1
        )
    }
}
