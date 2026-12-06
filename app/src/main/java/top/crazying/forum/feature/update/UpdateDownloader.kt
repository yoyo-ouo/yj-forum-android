package top.crazying.forum.feature.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.crazying.forum.BuildConfig
import top.crazying.forum.data.remote.dto.ReleaseDto
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val UPDATE_DIR = "updates"
private const val BUFFER_SIZE = 64 * 1024

/** 安装器拉起结果。 */
enum class InstallOutcome {
    /** 已拉起系统安装器。 */
    Launched,

    /** 缺少「安装未知应用」授权，已跳转系统设置页。 */
    NeedsPermission,

    /** 安装包包名与当前应用不一致，已拒绝安装。 */
    InvalidPackage,
}

/**
 * APK 下载器：流式写入 `cacheDir/updates/<filename>`，进度通过 [progress] 暴露。
 * 下载完成后按 release.sha256 校验（为空时跳过）。
 */
class UpdateDownloader(client: OkHttpClient) {

    // 下载大文件耗时可能超过容器默认的 45s callTimeout；这里只延长整个调用的上限，其余策略复用。
    private val downloadClient = client.newBuilder()
        .callTimeout(10, TimeUnit.MINUTES)
        .build()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    fun reset() {
        _progress.value = 0f
    }

    suspend fun download(context: Context, release: ReleaseDto): File = withContext(Dispatchers.IO) {
        val directory = File(context.applicationContext.cacheDir, UPDATE_DIR).apply { mkdirs() }
        val filename = apkFilename(release)
        val target = File(directory, filename)
        val expectedSha = release.sha256.trim()

        // 已下载且校验通过（例如刚在设置页授权完安装权限）就直接复用，不重复下载。
        if (isValidApk(target, release.size, expectedSha)) {
            _progress.value = 1f
            return@withContext target
        }
        target.delete()

        val partial = File(directory, "$filename.part")
        partial.delete()
        val urls = downloadUrls(release)
        if (urls.isEmpty()) throw IOException("下载地址不可用，请稍后重试")

        // 镜像优先，release.url（GitHub 直链）兜底；任一成功即停止。
        var lastError: IOException? = null
        for (url in urls) {
            partial.delete()
            try {
                streamTo(url, partial)
                lastError = null
                break
            } catch (error: IOException) {
                partial.delete()
                lastError = error
            }
        }
        lastError?.let { throw it }

        if (expectedSha.isNotBlank() && !sha256(partial).equals(expectedSha, ignoreCase = true)) {
            partial.delete()
            throw IOException("安装包校验失败，请重试")
        }
        if (target.exists()) target.delete()
        if (!partial.renameTo(target)) {
            partial.copyTo(target, overwrite = true)
            partial.delete()
        }
        _progress.value = 1f
        target
    }

    private fun streamTo(url: String, partial: File) {
        _progress.value = 0f
        downloadClient.newCall(Request.Builder().url(url).get().build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("下载失败（HTTP ${response.code}）")
            val body = response.body
            val total = body.contentLength()
            var received = 0L
            body.byteStream().use { input ->
                FileOutputStream(partial).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        received += count
                        if (total > 0) {
                            _progress.value = (received.toFloat() / total).coerceIn(0f, 1f)
                        }
                    }
                    output.flush()
                }
            }
            if (total > 0 && received < total) throw IOException("下载中断，请重试")
        }
    }

    private fun isValidApk(file: File, expectedSize: Long, expectedSha: String): Boolean {
        if (!file.isFile || file.length() <= 0L) return false
        if (expectedSize > 0L && file.length() != expectedSize) return false
        if (expectedSha.isBlank()) return true
        return sha256(file).equals(expectedSha, ignoreCase = true)
    }
}

/** 通过 FileProvider + 系统安装器安装 APK；未授权时先跳「安装未知应用」设置页。 */
class UpdateInstaller(private val context: Context) {

    fun install(file: File): InstallOutcome {
        val app = context.applicationContext
        val expectedPackage = app.packageName.removeSuffix(".debug")
        val archive = app.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        if (archive?.packageName != expectedPackage) {
            return InstallOutcome.InvalidPackage
        }
        val uri = FileProvider.getUriForFile(app, "${BuildConfig.APPLICATION_ID}.fileprovider", file)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
            openUnknownSourcesSettings(app)
            return InstallOutcome.NeedsPermission
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            app.startActivity(intent)
        } catch (error: Exception) {
            throw IllegalStateException("未找到系统安装器", error)
        }
        return InstallOutcome.Launched
    }

    private fun openUnknownSourcesSettings(app: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            try {
                app.startActivity(
                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
                // 系统设置不可用时忽略
            }
            return
        }
        val packageUri = "package:${app.packageName}".toUri()
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            app.startActivity(intent)
        } catch (_: Exception) {
            // 部分 ROM 不认带 package 的 Uri，回退到总览页。
            try {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
                // 设置页不可用时不阻塞主流程，用户可手动到系统设置授权。
            }
        }
    }
}

/**
 * 候选下载地址（按优先级）：
 * 1. 服务端镜像：API_BASE_URL 已含 `/ov2/api/`，镜像路由就挂在该前缀下；
 * 2. release.url（GitHub 直链）兜底。
 */
internal fun downloadUrls(release: ReleaseDto): List<String> {
    val apiBase = BuildConfig.API_BASE_URL.trimEnd('/')
    val filename = release.filename.trim().substringAfterLast('/')
    val urls = mutableListOf<String>()
    if (filename.isNotBlank()) urls += "$apiBase/downloads/mirror/android/$filename"
    val direct = release.url.trim()
    when {
        direct.startsWith("http://") || direct.startsWith("https://") -> urls += direct
        direct.isNotBlank() -> urls += "$apiBase/${direct.trimStart('/')}"
    }
    return urls.distinct()
}

private val ILLEGAL_FILENAME = Regex("[^A-Za-z0-9._-]")

internal fun apkFilename(release: ReleaseDto): String {
    val raw = release.filename.trim().ifBlank {
        "yj-forum-android-${release.version.trim().ifBlank { "latest" }}.apk"
    }
    val base = raw.substringAfterLast('/').replace(ILLEGAL_FILENAME, "_")
    return if (base.endsWith(".apk", ignoreCase = true)) base else "$base.apk"
}

private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { byte -> String.format(java.util.Locale.ROOT, "%02x", byte) }
}
