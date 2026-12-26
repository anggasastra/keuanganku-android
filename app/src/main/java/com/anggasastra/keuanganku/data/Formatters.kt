package com.anggasastra.keuanganku.data

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val idLocale = Locale("in", "ID")
    private val rupiahFormat: NumberFormat = NumberFormat.getNumberInstance(idLocale).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun rupiah(amount: Double, showSign: Boolean = false): String {
        val formatted = rupiahFormat.format(abs(amount))
        return when {
            amount < 0 -> "-Rp $formatted"
            showSign && amount > 0 -> "+Rp $formatted"
            else -> "Rp $formatted"
        }
    }

    fun shortRupiah(amount: Double): String {
        val v = abs(amount)
        return when {
            v >= 1_000_000_000.0 -> String.format(idLocale, "%.1fM", v / 1_000_000_000.0).replace(",0", "")
            v >= 1_000_000.0 -> String.format(idLocale, "%.1fjt", v / 1_000_000.0).replace(",0", "")
            v >= 1_000.0 -> String.format(idLocale, "%.0frb", v / 1_000.0)
            v > 0.0 -> v.toInt().toString()
            else -> "—"
        }
    }

    fun monthLabel(monthIso: String): String {
        return try {
            val date = LocalDate.parse("$monthIso-01", DateTimeFormatter.ISO_LOCAL_DATE)
            date.format(DateTimeFormatter.ofPattern("MMM yyyy", idLocale))
        } catch (_: Exception) {
            monthIso
        }
    }

    fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun currentMonthIso(): String = todayIso().take(7)

    fun friendlyDate(iso: String): String {
        return try {
            val date = LocalDate.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE)
            val today = LocalDate.now()
            when (date) {
                today -> "Hari ini"
                today.minusDays(1) -> "Kemarin"
                else -> date.format(DateTimeFormatter.ofPattern("d MMM yyyy", idLocale))
            }
        } catch (_: Exception) {
            iso
        }
    }

    fun accountTypeLabel(type: String): String = when (type) {
        "cash" -> "Tunai"
        "bank" -> "Bank"
        "ewallet" -> "E-Wallet"
        "credit" -> "Kartu Kredit"
        "savings" -> "Tabungan"
        else -> type.replaceFirstChar { it.uppercase() }
    }
}
