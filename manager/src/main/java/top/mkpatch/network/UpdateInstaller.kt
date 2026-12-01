package top.mkpatch.network

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.mkpatch.R
import top.mkpatch.config.Configs
import top.mkpatch.install.ThirdPartyPackageInstaller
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
        if (!context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData("package:${context.packageName}".toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return@withContext Result(false, context.getString(R.string.update_allow_unknown_sources))
        }
        val launched = runCatching {
            ThirdPartyPackageInstaller.install(context, apk, Configs.thirdPartyInstallerPackage)
        }.getOrDefault(false)
        return@withContext if (launched) {
            Result(true, context.getString(R.string.update_installer_opened))
        } else {
            Result(false, context.getString(R.string.update_installer_unavailable))
        }
    }
}
