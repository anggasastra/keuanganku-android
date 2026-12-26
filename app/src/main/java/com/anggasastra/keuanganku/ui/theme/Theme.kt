package com.anggasastra.keuanganku.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Light tokens — cocok 1:1 dengan src/styles.css (v3.7.2 clean contrast)
val WebBgLight = Color(0xFFF4F6F9)
val WebSurfaceLight = Color(0xFFFFFFFF)
val WebSurface2Light = Color(0xFFF1F4F8)
val WebSurface3Light = Color(0xFFE6EBF2)
val WebBorderLight = Color(0x140F172A) // rgba(15, 23, 42, 0.08)
val WebTextLight = Color(0xFF0F172A)
val WebMutedLight = Color(0xFF64748B)

// Dark tokens — cocok 1:1 dengan src/styles.css ([data-theme="dark"] v3.7.2)
val WebBgDark = Color(0xFF0C1017)
val WebSurfaceDark = Color(0xFF151B26)
val WebSurface2Dark = Color(0xFF1E2636)
val WebSurface3Dark = Color(0xFF283245)
val WebBorderDark = Color(0x17FFFFFF) // rgba(255, 255, 255, 0.09)
val WebTextDark = Color(0xFFE8EEF8)
val WebMutedDark = Color(0xFF8B95A7)

// Shared brand palette
val EmeraldDeep = Color(0xFF0B7F5F)
val EmeraldPrimary = Color(0xFF0F8A67)
val EmeraldTeal = Color(0xFF0B8F8A)
val OceanBlue = Color(0xFF0E8FB8)
val EmeraldSoft = Color(0xFFE6F4EF)
val SurfaceBg = WebBgLight
val CardWhite = WebSurfaceLight
val IncomeGreen = Color(0xFF0F8A67)
val ExpenseRed = Color(0xFFE5484D)
val WarnAmber = Color(0xFFD98A00)
val TransferBlue = Color(0xFF0EA5E9)
val TextPrimary = WebTextLight
val TextSecondary = WebMutedLight
val DividerSubtle = WebBorderLight

val HeroGradientColors = listOf(Color(0xFF0F9D76), EmeraldTeal, OceanBlue)
val HeroGradientDarkColors = listOf(Color(0xFF0D7A60), Color(0xFF0B6D6B), Color(0xFF0B6E8F))

private val KeuangankuLightScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = OceanBlue,
    onSecondary = Color.White,
    background = WebBgLight,
    onBackground = WebTextLight,
    surface = WebSurfaceLight,
    onSurface = WebTextLight,
    surfaceVariant = WebSurface2Light,
    onSurfaceVariant = WebMutedLight,
    error = ExpenseRed,
    outline = WebBorderLight
)

private val KeuangankuDarkScheme = darkColorScheme(
    primary = Color(0xFF22B58B),
    onPrimary = Color(0xFF081410),
    primaryContainer = Color(0xFF16382E),
    onPrimaryContainer = Color(0xFF34D399),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF0B1220),
    background = WebBgDark,
    onBackground = WebTextDark,
    surface = WebSurfaceDark,
    onSurface = WebTextDark,
    surfaceVariant = WebSurface2Dark,
    onSurfaceVariant = WebMutedDark,
    error = Color(0xFFFB7185),
    outline = WebBorderDark
)

@Composable
fun KeuangankuTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) KeuangankuDarkScheme else KeuangankuLightScheme,
        content = content
    )
}
