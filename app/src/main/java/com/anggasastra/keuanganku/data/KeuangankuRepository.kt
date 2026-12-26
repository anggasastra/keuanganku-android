package com.anggasastra.keuanganku.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.anggasastra.keuanganku.data.model.AccountItem
import com.anggasastra.keuanganku.data.model.AssetItem
import com.anggasastra.keuanganku.data.model.BudgetItem
import com.anggasastra.keuanganku.data.model.CashBookItem
import com.anggasastra.keuanganku.data.model.CategoryItem
import com.anggasastra.keuanganku.data.model.DebtItem
import com.anggasastra.keuanganku.data.model.DebtPaymentItem
import com.anggasastra.keuanganku.data.model.RecurringItem
import com.anggasastra.keuanganku.data.model.SavingsGoalItem
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.data.model.UserWorkspaceRow
import com.anggasastra.keuanganku.data.model.WorkspaceData
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.time.Instant

class KeuangankuRepository(
    private val context: Context,
    val supabaseManager: SupabaseManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    suspend fun isBiometricEnabled(): Boolean =
        context.keuangankuStore.data.map { it[PrefKeys.BIOMETRIC_LOCK] == "true" }.first()

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.keuangankuStore.edit {
            it[PrefKeys.BIOMETRIC_LOCK] = if (enabled) "true" else "false"
        }
    }

    suspend fun isDarkMode(): Boolean =
        context.keuangankuStore.data.map { it[PrefKeys.DARK_MODE] == "true" }.first()

    suspend fun setDarkMode(enabled: Boolean) {
        context.keuangankuStore.edit {
            it[PrefKeys.DARK_MODE] = if (enabled) "true" else "false"
        }
    }

    suspend fun isHideBalance(): Boolean =
        context.keuangankuStore.data.map { it[PrefKeys.HIDE_BALANCE] == "true" }.first()

    suspend fun setHideBalance(hidden: Boolean) {
        context.keuangankuStore.edit {
            it[PrefKeys.HIDE_BALANCE] = if (hidden) "true" else "false"
        }
    }

    suspend fun signInEmail(email: String, password: String): Result<Unit> = runCatching {
        val client = supabaseManager.getClient()
            ?: error("Layanan belum siap. Coba beberapa saat lagi.")
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signUpEmail(email: String, password: String): Result<Unit> = runCatching {
        val client = supabaseManager.getClient()
            ?: error("Layanan belum siap. Coba beberapa saat lagi.")
        client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signInGoogle(): Result<Unit> = runCatching {
        val client = supabaseManager.getClient()
            ?: error("Layanan belum siap. Coba beberapa saat lagi.")
        client.auth.signInWith(Google)
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        val client = supabaseManager.getClient()
        client?.auth?.signOut()
        context.keuangankuStore.edit {
            it.remove(PrefKeys.CACHED_PAYLOAD)
            it.remove(PrefKeys.LAST_SYNCED_AT)
        }
    }

    suspend fun loadCachedWorkspace(): WorkspaceData? = withContext(Dispatchers.IO) {
        val raw = context.keuangankuStore.data.map { it[PrefKeys.CACHED_PAYLOAD] }.first()
            ?: return@withContext null
        val updatedAt = context.keuangankuStore.data.map { it[PrefKeys.LAST_SYNCED_AT] }.first()
        runCatching {
            val obj = json.decodeFromString<JsonObject>(raw)
            parseWorkspace(obj, updatedAt)
        }.getOrNull()
    }

    suspend fun fetchWorkspace(): Result<WorkspaceData> = withContext(Dispatchers.IO) {
        runCatching {
            val client = supabaseManager.getClient()
                ?: error("Layanan belum siap. Coba beberapa saat lagi.")
            val user = client.auth.currentUserOrNull()
                ?: error("Belum login.")
            val row = client.from("user_workspaces")
                .select {
                    filter { eq("user_id", user.id) }
                }
                .decodeSingleOrNull<UserWorkspaceRow>()

            val payload = row?.payload ?: defaultEmptyPayload()
            val updatedAt = row?.updatedAt ?: Instant.now().toString()
            cachePayload(payload, updatedAt)
            parseWorkspace(payload, updatedAt)
        }
    }

    suspend fun saveWorkspace(data: WorkspaceData): Result<WorkspaceData> = withContext(Dispatchers.IO) {
        runCatching {
            val client = supabaseManager.getClient()
                ?: error("Layanan belum siap. Coba beberapa saat lagi.")
            val user = client.auth.currentUserOrNull()
                ?: error("Belum login.")
            val nowIso = Instant.now().toString()

            // Pertahankan seluruh key lain dari Web (recurring, cashBooks, dll.)
            val mergedMap = data.rawPayload.toMutableMap().apply {
                put("version", JsonPrimitive(3))
                put("updatedAt", JsonPrimitive(nowIso))
                put("deviceId", JsonPrimitive("keuanganku-mobile"))
                put("accounts", json.encodeToJsonElement(data.accounts))
                put("categories", json.encodeToJsonElement(data.categories))
                put("transactions", json.encodeToJsonElement(data.transactions))
                put("budgets", json.encodeToJsonElement(data.budgets))
                put("debts", json.encodeToJsonElement(data.debts))
                put("debtPayments", json.encodeToJsonElement(data.debtPayments))
                put("savingsGoals", json.encodeToJsonElement(data.savingsGoals))
                put("assets", json.encodeToJsonElement(data.assets))
                put("recurring", json.encodeToJsonElement(data.recurring))
                put("cashBooks", json.encodeToJsonElement(data.cashBooks))
            }
            val mergedPayload = JsonObject(mergedMap)

            val row = UserWorkspaceRow(
                userId = user.id,
                email = user.email,
                displayName = user.userMetadata?.get("full_name")?.toString()?.trim('"')
                    ?: user.email?.substringBefore("@"),
                payload = mergedPayload,
                updatedAt = nowIso
            )
            client.from("user_workspaces").upsert(row)
            cachePayload(mergedPayload, nowIso)
            parseWorkspace(mergedPayload, nowIso)
        }
    }

    private suspend fun cachePayload(payload: JsonObject, updatedAt: String) {
        val raw = json.encodeToString(payload)
        context.keuangankuStore.edit {
            it[PrefKeys.CACHED_PAYLOAD] = raw
            it[PrefKeys.LAST_SYNCED_AT] = updatedAt
        }
    }

    private fun parseWorkspace(payload: JsonObject, updatedAt: String?): WorkspaceData {
        fun <T> decodeList(key: String, block: (kotlinx.serialization.json.JsonElement) -> List<T>): List<T> {
            val el = payload[key] ?: return emptyList()
            return runCatching { block(el) }.getOrDefault(emptyList())
        }

        val accounts = decodeList("accounts") { json.decodeFromJsonElement<List<AccountItem>>(it) }
        val categories = decodeList("categories") { json.decodeFromJsonElement<List<CategoryItem>>(it) }
        val transactions = decodeList("transactions") { json.decodeFromJsonElement<List<TransactionItem>>(it) }
        val budgets = decodeList("budgets") { json.decodeFromJsonElement<List<BudgetItem>>(it) }
        val debts = decodeList("debts") { json.decodeFromJsonElement<List<DebtItem>>(it) }
        val debtPayments = decodeList("debtPayments") { json.decodeFromJsonElement<List<DebtPaymentItem>>(it) }
        val savingsGoals = decodeList("savingsGoals") { json.decodeFromJsonElement<List<SavingsGoalItem>>(it) }
        val assets = decodeList("assets") { json.decodeFromJsonElement<List<AssetItem>>(it) }
        val recurring = decodeList("recurring") { json.decodeFromJsonElement<List<RecurringItem>>(it) }
        val cashBooks = decodeList("cashBooks") { json.decodeFromJsonElement<List<CashBookItem>>(it) }
            .ifEmpty { listOf(CashBookItem()) }

        return WorkspaceData(
            accounts = accounts.sortedBy { it.id },
            categories = categories.sortedBy { it.id },
            transactions = transactions.sortedWith(
                compareByDescending<TransactionItem> { it.date }
                    .thenByDescending { it.createdAt }
                    .thenByDescending { it.id }
            ),
            budgets = budgets.sortedByDescending { it.month },
            debts = debts.sortedByDescending { it.createdAt },
            debtPayments = debtPayments.sortedByDescending { it.date },
            savingsGoals = savingsGoals.sortedByDescending { it.createdAt },
            assets = assets.sortedByDescending { it.value },
            recurring = recurring.sortedByDescending { it.createdAt },
            cashBooks = cashBooks,
            rawPayload = payload,
            updatedAt = updatedAt
        )
    }

    private fun defaultEmptyPayload(): JsonObject = buildJsonObject {
        put("version", JsonPrimitive(3))
        put("updatedAt", JsonPrimitive(Instant.now().toString()))
        put("accounts", json.encodeToJsonElement(emptyList<AccountItem>()))
        put("categories", json.encodeToJsonElement(emptyList<CategoryItem>()))
        put("transactions", json.encodeToJsonElement(emptyList<TransactionItem>()))
    }
}
