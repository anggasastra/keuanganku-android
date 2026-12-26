package com.anggasastra.keuanganku.native

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.anggasastra.keuanganku.data.model.PendingBankNotif
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs

class BankNotificationListenerService : NotificationListenerService() {

    private val recentFingerprints = HashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.isOngoing) return
        val notif = sbn.notification ?: return
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val pkg = sbn.packageName ?: return
        val appLabel = BANK_LABELS[pkg] ?: return

        val extras = notif.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val shortText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val text = bigText.ifBlank { shortText }
        if (title.isBlank() && text.isBlank()) return

        val combined = "$title $text".lowercase(Locale.ROOT)
        if (!combined.contains("rp") && !combined.contains("idr")) return
        if (combined.contains("otp") || combined.contains("kode verifikasi") || combined.contains("jangan berikan")) {
            return
        }

        val amount = parseRupiahAmount("$title $text") ?: return
        val type = detectTxType(combined)

        val now = System.currentTimeMillis()
        val fp = "$pkg|$title|$text"
        val prev = recentFingerprints[fp]
        if (prev != null && (now - prev) < DEDUP_WINDOW_MS) return
        recentFingerprints[fp] = now
        if (recentFingerprints.size > 60) {
            recentFingerprints.clear()
            recentFingerprints[fp] = now
        }

        val item = PendingBankNotif(
            id = "ntf_${now}_${abs(fp.hashCode())}",
            packageName = pkg,
            appLabel = appLabel,
            title = title,
            text = text,
            parsedAmount = amount,
            parsedType = type,
            timestamp = now
        )
        BankNotifStore.enqueue(this, item)
    }

    companion object {
        private const val DEDUP_WINDOW_MS = 15_000L

        val BANK_LABELS = mapOf(
            "com.bca" to "BCA mobile",
            "com.bca.mybca.omni.android" to "myBCA",
            "id.bmri.livin" to "Livin' by Mandiri",
            "id.co.bri.brimo" to "BRImo",
            "src.com.bni" to "BNI Mobile",
            "id.bni.wondr" to "wondr by BNI",
            "com.bsm.activity2" to "BSI Mobile",
            "id.co.bankbsi.superapp" to "BYOND by BSI",
            "id.co.cimbniaga.mobile.android" to "OCTO Mobile",
            "net.myinfosys.PermataMobileX" to "PermataMobile X",
            "id.co.danamon.dbankpro" to "D-Bank PRO",
            "id.co.btn.mobilebanking.android" to "BTN Mobile",
            "com.jago.digitalBanking" to "Bank Jago",
            "id.co.bankbkemobile.digitalbank" to "SeaBank",
            "com.bcadigital.blu" to "blu by BCA",
            "com.bnc.finance" to "neobank",
            "com.btpn.dc" to "Jenius",
            "com.allo.bank" to "Allo Bank",
            "id.co.superbank" to "Superbank",
            "com.gojek.app" to "GoPay",
            "com.gojek.gopay" to "GoPay",
            "ovo.id" to "OVO",
            "id.dana" to "DANA",
            "com.shopee.id" to "ShopeePay",
            "com.shopeepay.id" to "ShopeePay",
            "com.telkom.mwallet" to "LinkAja",
            "com.indomaret.isaku" to "i.Saku"
        )

        fun isListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, BankNotificationListenerService::class.java).flattenToString()
            return flat.split(":").any { it.equals(target, ignoreCase = true) }
        }

        private val amountRegex = Regex("""(?:rp\.?|idr)\s*([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)

        fun parseRupiahAmount(text: String): Double? {
            val match = amountRegex.find(text) ?: return null
            var raw = match.groupValues[1].trim().trimEnd('.', ',')
            // Hapus desimal ,00 atau .00 di akhir
            raw = raw.replace(Regex("""[.,]\d{2}$"""), "")
            val digits = raw.replace(Regex("""[.,]"""), "")
            val value = digits.toDoubleOrNull() ?: return null
            return if (value >= 100.0) value else null
        }

        fun detectTxType(lowerText: String): String {
            val incomeHints = listOf(
                "masuk", "diterima", "kredit", "credit", "top up berhasil", "topup berhasil",
                "dana masuk", "transfer dari", "cashback", "pengembalian", "refund", "gaji"
            )
            return if (incomeHints.any { lowerText.contains(it) }) "income" else "expense"
        }
    }
}

object BankNotifStore {
    private const val PREFS_NAME = "keuanganku_bank_notif"
    private const val KEY_PENDING = "pending_items"
    private const val MAX_ITEMS = 60

    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getAll(context: Context): List<PendingBankNotif> {
        val raw = prefs(context).getString(KEY_PENDING, "[]") ?: "[]"
        return runCatching { json.decodeFromString<List<PendingBankNotif>>(raw) }
            .getOrDefault(emptyList())
    }

    @Synchronized
    fun enqueue(context: Context, item: PendingBankNotif) {
        val next = (listOf(item) + getAll(context)).take(MAX_ITEMS)
        prefs(context).edit().putString(KEY_PENDING, json.encodeToString(next)).apply()
    }

    @Synchronized
    fun remove(context: Context, id: String) {
        val next = getAll(context).filterNot { it.id == id }
        prefs(context).edit().putString(KEY_PENDING, json.encodeToString(next)).apply()
    }

    @Synchronized
    fun clear(context: Context) {
        prefs(context).edit().putString(KEY_PENDING, "[]").apply()
    }
}
