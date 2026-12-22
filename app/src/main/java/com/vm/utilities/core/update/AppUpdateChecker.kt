package com.vm.utilities.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.vm.utilities.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.foundation.shape.RoundedCornerShape

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Error : UpdateCheckResult
}

object AppUpdateChecker {
    const val APP_KEY = "vm-utilities"
    const val MANIFEST_URL = "https://raw.githubusercontent.com/VM-Apps-Studio/vm-app-releases/main/versions.json"

    val KNOWN_KEYS = listOf(
        "vm-utilities",
        "vm_utilities",
        "VM-Utilities",
        "VM Utilities",
        "vmutilities",
        "VmUtilities"
    )

    @Volatile
    private var pendingInstallApk: File? = null

    private val downloadMutex = Mutex()

    fun getInstalledVersionCode(context: Context): Long {
        val info: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    internal fun parseBestUpdateFromJson(jsonText: String): AppUpdateInfo? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        var best: AppUpdateInfo? = null
        val candidateKeys = mutableSetOf<String>()
        candidateKeys.addAll(KNOWN_KEYS)
        // Also match case-insensitively with punctuation stripped
        val keysIter = root.keys()
        while (keysIter.hasNext()) {
            val k = keysIter.next()
            val norm = k.lowercase().replace(Regex("[^a-z0-9]"), "")
            if (norm == "vmutilities") candidateKeys.add(k)
        }

        for (key in candidateKeys) {
            val obj = root.optJSONObject(key) ?: continue
            val verCode = obj.optLong("versionCode", -1L)
            val verName = obj.optString("versionName", "").trim()
            val apkUrl = obj.optString("apkUrl", "").trim()
                .ifBlank { obj.optString("downloadUrl", "").trim() }
            if (verCode <= 0L || apkUrl.isBlank()) continue
            val notes = obj.optString("releaseNotes", "").trim()
                .ifBlank { obj.optString("notes", "").trim() }
            if (best == null || verCode > best.versionCode) {
                best = AppUpdateInfo(
                    versionCode = verCode,
                    versionName = verName.ifBlank { verCode.toString() },
                    apkUrl = apkUrl,
                    releaseNotes = notes
                )
            }
        }
        return best
    }

    fun formatUserFacingNotes(rawNotes: String?, fallback: String): String {
        if (rawNotes.isNullOrBlank()) return fallback
        val fileExtRegex = Regex("""\b\S+\.(kt|kts|gradle|java|js|ts|tsx|jsx|xml|yml|yaml|json|pro|md|zip|sh|py)\b""", RegexOption.IGNORE_CASE)
        val shaRegex = Regex("""\b[0-9a-f]{7,40}\b""", RegexOption.IGNORE_CASE)
        val commitPrefixRegex = Regex("""^(feat|fix|chore|ci|docs|refactor|perf|test|build|style)(\([^)]+\))?!?:\s*""", RegexOption.IGNORE_CASE)

        val cleanedLines = rawNotes
            .lineSequence()
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .filter { it.isNotBlank() }
            .filterNot { line ->
                line.startsWith("Merge ", ignoreCase = true) ||
                    line.startsWith("Initial commit", ignoreCase = true) ||
                    fileExtRegex.containsMatchIn(line) ||
                    shaRegex.containsMatchIn(line)
            }
            .map { line ->
                line.replace(commitPrefixRegex, "")
                    .replace(Regex("""\(#\d+\)"""), "")
                    .trim()
            }
            .filter { it.length >= 6 }
            .distinct()
            .take(5)
            .toList()

        return if (cleanedLines.isEmpty()) fallback else cleanedLines.joinToString("\n• ", prefix = "• ")
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
                setRequestProperty("Cache-Control", "no-cache")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val best = parseBestUpdateFromJson(body) ?: return@runCatching UpdateCheckResult.UpToDate
            val installed = getInstalledVersionCode(context)
            if (best.versionCode > installed) {
                UpdateCheckResult.Available(best)
            } else {
                UpdateCheckResult.UpToDate
            }
        }.getOrElse { UpdateCheckResult.Error }
    }

    fun getCachedValidApk(context: Context, info: AppUpdateInfo): File? {
        val updatesDir = File(context.cacheDir, "updates")
        val target = File(updatesDir, "vm-utilities-v${info.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk")
        return if (target.exists() && isValidUpdateApk(context, target, info.versionCode)) target else null
    }

    suspend fun downloadAndValidateApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit = {}
    ): File? = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val safeName = "vm-utilities-v${info.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
            val finalFile = File(updatesDir, "$safeName.apk")
            val partFile = File(updatesDir, "$safeName.apk.part")

            // Clean stale files from older versions so cache never bloats
            updatesDir.listFiles()?.forEach { f ->
                if (f.name != finalFile.name && f.name != partFile.name && f.name.startsWith("vm-utilities-")) {
                    runCatching { f.delete() }
                }
            }

            // Reuse already completed & valid APK
            if (finalFile.exists() && isValidUpdateApk(context, finalFile, info.versionCode)) {
                withContext(Dispatchers.Main) { onProgress(1f) }
                return@withLock finalFile
            }

            // If a previous .part file already completed the APK, promote it directly
            if (partFile.exists() && isValidUpdateApk(context, partFile, info.versionCode)) {
                if (finalFile.exists()) finalFile.delete()
                if (partFile.renameTo(finalFile)) {
                    withContext(Dispatchers.Main) { onProgress(1f) }
                    return@withLock finalFile
                }
            }

            val existingBytes = if (partFile.exists()) partFile.length() else 0L

            val ok = runCatching {
                var currentUrl = info.apkUrl
                var conn: HttpURLConnection? = null
                repeat(5) {
                    val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = false
                        if (existingBytes > 0L) {
                            setRequestProperty("Range", "bytes=$existingBytes-")
                        }
                    }
                    val code = c.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        val next = c.getHeaderField("Location")
                        c.disconnect()
                        if (next.isNullOrBlank()) return@runCatching false
                        currentUrl = next
                    } else {
                        conn = c
                        return@repeat
                    }
                }
                val activeConn = conn ?: return@runCatching false
                val code = activeConn.responseCode

                // 416 = already fully downloaded; verify and finish
                if (code == 416) {
                    activeConn.disconnect()
                    if (partFile.exists() && isValidUpdateApk(context, partFile, info.versionCode)) {
                        if (finalFile.exists()) finalFile.delete()
                        return@runCatching partFile.renameTo(finalFile)
                    } else {
                        if (partFile.exists()) partFile.delete()
                        return@runCatching false
                    }
                }

                if (code !in 200..299) {
                    activeConn.disconnect()
                    return@runCatching false
                }

                val isResumed = (code == 206 && existingBytes > 0L)
                var downloaded = if (isResumed) existingBytes else 0L
                val total = if (isResumed) {
                    val contentRange = activeConn.getHeaderField("Content-Range")
                    val rangeTotal = contentRange?.substringAfterLast('/')?.toLongOrNull()
                    if (rangeTotal != null && rangeTotal > 0L) rangeTotal
                    else {
                        val rem = activeConn.contentLengthLong
                        if (rem > 0L) existingBytes + rem else -1L
                    }
                } else {
                    activeConn.contentLengthLong
                }

                if (isResumed && total > 0L) {
                    val startPct = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    withContext(Dispatchers.Main) { onProgress(startPct) }
                }

                activeConn.inputStream.use { input ->
                    FileOutputStream(partFile, isResumed).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                val p = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                withContext(Dispatchers.Main) { onProgress(p) }
                            }
                        }
                        output.flush()
                    }
                }
                activeConn.disconnect()

                // Validate only when download appears complete (keep .part if stream ended early!)
                if (total > 0L && downloaded < total) {
                    return@runCatching false
                }

                if (!isValidUpdateApk(context, partFile, info.versionCode)) {
                    partFile.delete()
                    return@runCatching false
                }

                if (finalFile.exists()) finalFile.delete()
                partFile.renameTo(finalFile)
            }.getOrDefault(false)

            if (ok && finalFile.exists()) finalFile else null
        }
    }

    private fun isValidUpdateApk(context: Context, file: File, expectedMinCode: Long): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return runCatching {
            val pm = context.packageManager
            val archiveInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, 0)
            }
            if (archiveInfo == null || archiveInfo.packageName != context.packageName) return@runCatching false
            val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }
            archiveCode >= expectedMinCode
        }.getOrDefault(false)
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            pendingInstallApk = apkFile
            Toast.makeText(
                context,
                context.getString(R.string.update_install_permission_toast),
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            return false
        }

        pendingInstallApk = null
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun resumePendingInstallIfAllowed(context: Context) {
        val pending = pendingInstallApk ?: return
        if (!pending.exists()) {
            pendingInstallApk = null
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
            installApk(context, pending)
        }
    }
}

@Composable
fun UpdatePromptDialog(
    info: AppUpdateInfo,
    downloading: Boolean,
    progress: Float,
    errorText: String?,
    onDismiss: () -> Unit,
    onDownloadAndInstall: () -> Unit
) {
    val cleanNotes = AppUpdateChecker.formatUserFacingNotes(
        rawNotes = info.releaseNotes,
        fallback = stringResource(R.string.update_default_notes)
    )
    AlertDialog(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text(stringResource(R.string.update_available_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.update_available_version, info.versionName),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(cleanNotes, style = MaterialTheme.typography.bodyMedium)
                if (downloading) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        stringResource(R.string.update_downloading_pct, (progress * 100).toInt()),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (errorText != null) {
                    Text(errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !downloading,
                onClick = onDownloadAndInstall
            ) {
                Text(stringResource(if (downloading) R.string.update_downloading_btn else R.string.update_download_install))
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.update_later))
                }
            }
        }
    )
}
