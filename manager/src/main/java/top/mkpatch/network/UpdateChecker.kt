package top.mkpatch.network

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.mkpatch.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 从官网静态文件读取最新版本信息。
 *
 * 官网仓库是公开的，所以匿名请求 raw.githubusercontent.com 即可，不需要 GitHub Token。
 * version.json 的格式：
 * {"versionName":"1.1.0","versionCode":861,"url":"https://t.me/mkpatch","notes":"..."}
 */
object UpdateChecker {

    // Try a CDN and the Pages site before raw.githubusercontent.com, which is
    // frequently unreachable on mainland networks.
    private val VERSION_URLS = listOf(
        "https://kissmeml.github.io/MKPatch-site/version.json",
        "https://raw.githubusercontent.com/KissMeml/MKPatch-site/main/version.json",
        "https://cdn.jsdelivr.net/gh/KissMeml/MKPatch-site@main/version.json",
    )

    private val fallbackClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    // The manager's DoH client already works for the module repo, so try it
    // first; fall back to system DNS when the network resets that path.
    private val clients by lazy { listOf(NetworkDns.client(), fallbackClient) }

    data class Info(
        val versionName: String = "",
        val versionCode: Long = 0,
        val url: String = "",
        val notes: String = "",
    ) {
        fun isNewer(): Boolean = versionCode > BuildConfig.VERSION_CODE
    }

    suspend fun check(): Info? = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        for (client in clients) {
            for (url in VERSION_URLS) {
                try {
                    return@withContext fetch(client, url)
                } catch (t: Throwable) {
                    lastError = t
                }
            }
        }
        throw lastError ?: IOException("No update endpoint available")
    }

    private fun fetch(client: OkHttpClient, url: String): Info {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body.string()
            return Gson().fromJson(body, Info::class.java)
        }
    }
}
