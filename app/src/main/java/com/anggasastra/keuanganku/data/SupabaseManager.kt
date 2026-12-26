package com.anggasastra.keuanganku.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.anggasastra.keuanganku.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.keuangankuStore by preferencesDataStore(name = "keuanganku_prefs")

object PrefKeys {
    val SUPABASE_URL = stringPreferencesKey("supabase_url")
    val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key")
    val CACHED_PAYLOAD = stringPreferencesKey("cached_payload")
    val LAST_SYNCED_AT = stringPreferencesKey("last_synced_at")
    val BIOMETRIC_LOCK = stringPreferencesKey("biometric_lock_enabled")
    val DARK_MODE = stringPreferencesKey("dark_mode_enabled")
    val HIDE_BALANCE = stringPreferencesKey("hide_balance_enabled")
}

data class SupabaseConfig(
    val url: String,
    val anonKey: String
) {
    val isValid: Boolean
        get() = url.isNotBlank() && anonKey.isNotBlank() && url.startsWith("http")
}

class SupabaseManager(private val appContext: Context) {

    @Volatile
    private var cachedClient: SupabaseClient? = null

    @Volatile
    private var cachedConfig: SupabaseConfig? = null

    suspend fun getConfig(): SupabaseConfig {
        val buildUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val buildKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (buildUrl.isNotBlank() && buildKey.isNotBlank()) {
            return SupabaseConfig(buildUrl, buildKey)
        }
        val storedUrl = appContext.keuangankuStore.data.map { it[PrefKeys.SUPABASE_URL] ?: "" }.first()
        val storedKey = appContext.keuangankuStore.data.map { it[PrefKeys.SUPABASE_ANON_KEY] ?: "" }.first()
        return SupabaseConfig(storedUrl.trim().trimEnd('/'), storedKey.trim())
    }

    suspend fun saveConfig(url: String, anonKey: String) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanKey = anonKey.trim()
        appContext.keuangankuStore.edit {
            it[PrefKeys.SUPABASE_URL] = cleanUrl
            it[PrefKeys.SUPABASE_ANON_KEY] = cleanKey
        }
        cachedClient = null
        cachedConfig = null
    }

    suspend fun getClient(): SupabaseClient? {
        val cfg = getConfig()
        if (!cfg.isValid) return null
        val existing = cachedClient
        if (existing != null && cachedConfig == cfg) {
            return existing
        }
        val created = createSupabaseClient(
            supabaseUrl = cfg.url,
            supabaseKey = cfg.anonKey
        ) {
            install(Auth) {
                scheme = "com.anggasastra.keuanganku"
                host = "auth-callback"
            }
            install(Postgrest)
        }
        cachedClient = created
        cachedConfig = cfg
        return created
    }
}
