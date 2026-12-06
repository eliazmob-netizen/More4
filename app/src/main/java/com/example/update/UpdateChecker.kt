package com.example.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult()
    data class UpToDate(val currentVersionName: String) : UpdateCheckResult()
    data class UpdateAvailable(
        val versionCode: Long,
        val versionName: String,
        val apkUrl: String,
        val releaseNotes: String,
    ) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object UpdateChecker {
    /**
     * Укажите здесь прямую HTTPS-ссылку на JSON-манифест (например, raw-файл version.json
     * в вашем GitHub-репозитории или на сайте), чтобы включить автопроверку обновлений без Google Play.
     * Формат JSON:
     * {
     *   "versionCode": 2,
     *   "versionName": "1.1.0",
     *   "apkUrl": "https://github.com/user/repo/releases/download/v1.1.0/seaandsky.apk",
     *   "notes": "Улучшен маяк, оптимизация для планшетов"
     * }
     */
    const val DEFAULT_MANIFEST_URL: String = ""

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun getCurrentVersion(context: Context): Pair<Long, String> {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            code to (info.versionName ?: "1.0")
        } catch (_: Exception) {
            1L to "1.0"
        }
    }

    fun checkLatest(
        context: Context,
        manifestUrl: String = DEFAULT_MANIFEST_URL,
    ): UpdateCheckResult {
        val url = manifestUrl.trim()
        if (url.isEmpty()) {
            return UpdateCheckResult.NotConfigured
        }
        val (currentCode, currentName) = getCurrentVersion(context)
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return UpdateCheckResult.Error("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return UpdateCheckResult.Error("Пустой ответ сервера")
                }
                val json = JSONObject(body)
                val remoteCode = json.optLong("versionCode", 0L)
                val remoteName = json.optString("versionName", "").ifBlank { remoteCode.toString() }
                val apkUrl = json.optString("apkUrl", "").trim()
                val notes = json.optString("notes", "").trim()

                if (remoteCode > currentCode && apkUrl.startsWith("https://")) {
                    UpdateCheckResult.UpdateAvailable(
                        versionCode = remoteCode,
                        versionName = remoteName,
                        apkUrl = apkUrl,
                        releaseNotes = notes,
                    )
                } else {
                    UpdateCheckResult.UpToDate(currentName)
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Ошибка сети")
        }
    }
}
