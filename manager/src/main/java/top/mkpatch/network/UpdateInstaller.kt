package top.mkpatch.network

import android.content.Context
import android.content.pm.PackageInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.mkpatch.install.ApkInstallSet
import top.mkpatch.install.SystemInstallResult
import top.mkpatch.install.SystemPackageInstaller
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * 下载官网发布的 APK，校验 SHA-256 后交给系统安装器。
 */
object UpdateInstaller {

    enum class Phase { DOWNLOADING, VERIFYING, INSTALLING }

    data class Result(
        val success: Boolean,
        val message: String? = null,
    )

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun downloadAndInstall(
        context: Context,
        info: UpdateChecker.Info,
        onPhase: (Phase) -> Unit = {},
    ): Result = withContext(Dispatchers.IO) {
        val url = info.apkUrl.ifBlank { info.url }
        if (!url.startsWith("https://") || !url.contains(".apk", ignoreCase = true)) {
            return@withContext Result(false, "The update manifest does not point to an APK")
        }

        onPhase(Phase.DOWNLOADING)
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(dir, "MKPatch-${info.versionCode}.apk")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MKPatch")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                return@withContext Result(false, "HTTP ${response.code}")
            }
            response.body.byteStream().use { input ->
                apk.outputStream().use { output -> input.copyTo(output) }
            }
        }

        if (info.sha256.isNotBlank()) {
            onPhase(Phase.VERIFYING)
            val digest = MessageDigest.getInstance("SHA-256").digest(apk.readBytes())
            val actual = digest.joinToString("") { "%02x".format(it) }
            if (!actual.equals(info.sha256, ignoreCase = true)) {
                apk.delete()
                return@withContext Result(false, "SHA-256 mismatch")
            }
        }

        onPhase(Phase.INSTALLING)
        val installSet = ApkInstallSet.fromFiles(context, listOf(apk))
        return@withContext when (val result = SystemPackageInstaller.install(context, installSet)) {
            is SystemInstallResult.Completed -> {
                val ok = result.status == PackageInstaller.STATUS_SUCCESS
                Result(ok, result.message)
            }

            SystemInstallResult.PermissionRequired -> {
                Result(false, "Install permission required")
            }
        }
    }
}
