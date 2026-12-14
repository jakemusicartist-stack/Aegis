package com.shivam.aegis.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class ShizukuInstallOutcome {
    data class ReadyToInstall(val apkFile: File, val versionTag: String) : ShizukuInstallOutcome()
    data class Error(val message: String) : ShizukuInstallOutcome()
}

/**
 * Fetches the official latest release APK from RikkaApps/Shizuku on GitHub,
 * validates the archive package name before opening Android's installer,
 * and handles "Install unknown apps" permission cleanly.
 */
object ShizukuInstaller {

    private const val GITHUB_LATEST_API = "https://api.github.com/repos/RikkaApps/Shizuku/releases/latest"
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun getCachedApk(context: Context): File? {
        val file = File(File(context.cacheDir, "shizuku_apk"), "shizuku-latest.apk")
        return if (file.exists() && file.length() > 500_000 && isValidShizukuApk(context, file)) {
            file
        } else {
            null
        }
    }

    suspend fun downloadLatestFromGithub(
        context: Context,
        onProgress: (progress: Float, message: String) -> Unit
    ): ShizukuInstallOutcome = withContext(Dispatchers.IO) {
        try {
            val cached = getCachedApk(context)
            if (cached != null) {
                onProgress(1f, "Official Shizuku APK ready to install")
                return@withContext ShizukuInstallOutcome.ReadyToInstall(cached, "cached")
            }

            onProgress(0.05f, "Checking latest official Shizuku release...")
            val metaConn = (URL(GITHUB_LATEST_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Aegis-Android")
            }

            if (metaConn.responseCode !in 200..299) {
                return@withContext ShizukuInstallOutcome.Error(
                    "GitHub API returned HTTP ${metaConn.responseCode}"
                )
            }

            val body = metaConn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "latest")
            val assets = json.optJSONArray("assets")
                ?: return@withContext ShizukuInstallOutcome.Error("No release assets found")

            var downloadUrl: String? = null
            var totalBytes = -1L
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    downloadUrl = asset.optString("browser_download_url", "")
                    totalBytes = asset.optLong("size", -1L)
                    break
                }
            }

            if (downloadUrl.isNullOrBlank() ||
                (!downloadUrl.startsWith("https://github.com/") &&
                    !downloadUrl.startsWith("https://objects.githubusercontent.com/"))
            ) {
                return@withContext ShizukuInstallOutcome.Error("Official APK asset URL not found")
            }

            val dir = File(context.cacheDir, "shizuku_apk").apply { mkdirs() }
            val tempFile = File(dir, "shizuku-latest.tmp")
            val finalFile = File(dir, "shizuku-latest.apk")

            onProgress(0.12f, "Downloading Shizuku $tag...")
            val dlConn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Aegis-Android")
            }

            if (dlConn.responseCode !in 200..299) {
                return@withContext ShizukuInstallOutcome.Error(
                    "Download failed (HTTP ${dlConn.responseCode})"
                )
            }

            val expectedSize = if (dlConn.contentLengthLong > 0) dlConn.contentLengthLong else totalBytes
            dlConn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastPct = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (expectedSize > 0) {
                            val pct = ((downloaded * 100) / expectedSize).toInt().coerceIn(0, 100)
                            if (pct != lastPct && pct % 4 == 0) {
                                lastPct = pct
                                onProgress(
                                    0.12f + 0.85f * (pct / 100f),
                                    "Downloading Shizuku $tag ($pct%)..."
                                )
                            }
                        }
                    }
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                return@withContext ShizukuInstallOutcome.Error("Failed to save APK to cache")
            }

            if (!isValidShizukuApk(context, finalFile)) {
                finalFile.delete()
                return@withContext ShizukuInstallOutcome.Error(
                    "Downloaded APK package verification failed"
                )
            }

            onProgress(1f, "Shizuku $tag verified. Opening installer...")
            ShizukuInstallOutcome.ReadyToInstall(finalFile, tag)
        } catch (t: Throwable) {
            ShizukuInstallOutcome.Error(t.message ?: "Network error while fetching Shizuku")
        }
    }

    fun launchInstallOrRequestPermission(context: Context, apkFile: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    @Suppress("DEPRECATION")
    private fun isValidShizukuApk(context: Context, file: File): Boolean {
        return try {
            val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            info?.packageName == SHIZUKU_PACKAGE
        } catch (_: Throwable) {
            false
        }
    }
}
