package com.pratamax.pxnet.core.updater

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.pratamax.pxnet.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val isNewerThanCurrent: Boolean
)

class GitHubUpdater(
    private val context: Context,
    private val repoOwner: String = "pratamax00",
    private val repoName: String = "px-net"
) {
    suspend fun checkLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val apiUrl = URL("https://api.github.com/repos/$repoOwner/$repoName/releases/latest")
            val conn = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PX-Net/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            if (code == 404) {
                throw IllegalStateException("Belum ada rilis publik di GitHub ($repoOwner/$repoName).")
            }
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API mengembalikan status HTTP $code.")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val name = json.optString("name", tag).ifBlank { tag }
            val rawNotes = json.optString("body", "Pembaruan performa dan perbaikan bug.").ifBlank {
                "Pembaruan performa dan perbaikan bug."
            }
            val notes = summarizeLatestChanges(rawNotes)

            var apkUrl: String? = null
            var apkSize = 0L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            ReleaseInfo(
                tagName = tag,
                title = name,
                changelog = notes,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                isNewerThanCurrent = isVersionNewer(tag, BuildConfig.VERSION_NAME)
            )
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "px-net-update.apk")
            if (targetFile.exists()) targetFile.delete()

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "PX-Net/${BuildConfig.VERSION_NAME}")
            }

            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L

            conn.inputStream.use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()
            onProgress(1f)
            targetFile
        }
    }

    fun cleanupCachedUpdates() {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates")
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.endsWith(".apk", ignoreCase = true)) {
                        file.delete()
                    }
                }
            }
        }
    }

    fun launchApkInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    companion object {
        fun isVersionNewer(remoteTag: String, localVersion: String): Boolean {
            val remoteParts = extractNumericParts(remoteTag)
            val localParts = extractNumericParts(localVersion)
            val maxLen = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r != l) return r > l
            }
            return false
        }

        private fun extractNumericParts(version: String): List<Int> {
            val clean = version.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return clean.split(".").mapNotNull { it.toIntOrNull() }
        }

        fun summarizeLatestChanges(raw: String): String {
            val lines = raw.lineSequence()
                .map { it.trim() }
                .filter { line ->
                    line.isNotEmpty() &&
                        !line.startsWith("## ") &&
                        !line.startsWith("# ") &&
                        !line.startsWith("**Full Changelog**", ignoreCase = true)
                }
                .map { line ->
                    line.replace(Regex("\\s+by\\s+@\\S+\\s+in\\s+https?://\\S+"), "")
                        .replace(Regex("^[-*]\\s*"), "• ")
                        .trim()
                }
                .take(4)
                .toList()
            return if (lines.isEmpty()) "Pembaruan performa dan perbaikan bug." else lines.joinToString("\n")
        }
    }
}
