package com.anggasastra.keuanganku.native

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.anggasastra.keuanganku.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionName: String,
    val downloadUrl: String,
    val notes: String
)

data class AppUpdateProgress(
    val fraction: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L
)

object AppUpdater {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/anggasastra/keuanganku-android/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    fun currentVersion(): String = BuildConfig.VERSION_NAME.trimStart('v', 'V')

    fun openInBrowser(context: Context, info: AppUpdateInfo) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    suspend fun checkForUpdate(): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Keuanganku-Android/${currentVersion()}")
            }
            if (conn.responseCode !in 200..299) {
                error("Gagal memeriksa pembaruan.")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val obj = json.parseToJsonElement(body).jsonObject
            val tag = obj["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val remoteVer = tag.trimStart('v', 'V')
            if (remoteVer.isBlank() || !isNewer(remoteVer, currentVersion())) {
                return@runCatching null
            }

            val notes = obj["body"]?.jsonPrimitive?.content.orEmpty().take(500)
            val assets = obj["assets"]?.jsonArray ?: return@runCatching null
            val apkAsset = assets.firstOrNull {
                val name = it.jsonObject["name"]?.jsonPrimitive?.content.orEmpty()
                name.endsWith(".apk", ignoreCase = true)
            }?.jsonObject ?: return@runCatching null

            val url = apkAsset["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
            if (url.isBlank()) return@runCatching null

            AppUpdateInfo(
                versionName = remoteVer,
                downloadUrl = url,
                notes = notes
            )
        }
    }

    /**
     * Download cepat via Android DownloadManager (berjalan di proses sistem,
     * support redirect CDN otomatis, retry, dan notifikasi progres bawaan OS).
     */
    suspend fun downloadAndInstall(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (AppUpdateProgress) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val fileName = "keuanganku-${info.versionName}.apk"
            val subPath = "updates/$fileName"
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: error("Penyimpanan sementara tidak tersedia.")
            val targetDir = File(baseDir, "updates").apply { mkdirs() }
            val apkFile = File(targetDir, fileName)
            if (apkFile.exists()) apkFile.delete()

            val request = DownloadManager.Request(Uri.parse(info.downloadUrl))
                .setTitle("Keuanganku v${info.versionName}")
                .setDescription("Mengunduh pembaruan aplikasi...")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, subPath)
                .addRequestHeader("User-Agent", "Keuanganku-Android/${currentVersion()}")

            val downloadId = dm.enqueue(request)
            var done = false
            val startMs = System.currentTimeMillis()
            val timeoutMs = 5 * 60 * 1000L

            while (!done) {
                if (System.currentTimeMillis() - startMs > timeoutMs) {
                    dm.remove(downloadId)
                    error("Waktu unduhan habis.")
                }

                val query = DownloadManager.Query().setFilterById(downloadId)
                dm.query(query)?.use { cursor ->
                    if (!cursor.moveToFirst()) {
                        error("Unduhan dibatalkan.")
                    }
                    val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val dlIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                    val dlBytes = if (dlIdx >= 0) cursor.getLong(dlIdx).coerceAtLeast(0L) else 0L
                    val totalBytes = if (totIdx >= 0) cursor.getLong(totIdx).coerceAtLeast(0L) else 0L
                    val fraction = if (totalBytes > 0L) (dlBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

                    val snapshot = AppUpdateProgress(fraction, dlBytes, totalBytes)
                    withContext(Dispatchers.Main) {
                        onProgress(snapshot)
                    }

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            done = true
                        }
                        DownloadManager.STATUS_FAILED -> {
                            error("Unduhan gagal. Coba tombol Unduh lewat Browser.")
                        }
                    }
                } ?: error("Tidak dapat memantau status unduhan.")

                if (!done) delay(350L)
            }

            if (!apkFile.exists() || apkFile.length() == 0L) {
                error("File APK tidak ditemukan setelah diunduh.")
            }

            withContext(Dispatchers.Main) {
                triggerInstall(context, apkFile)
            }
        }
    }

    private fun triggerInstall(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun isNewer(remote: String, local: String): Boolean {
        val r = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val max = maxOf(r.size, l.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }
}
