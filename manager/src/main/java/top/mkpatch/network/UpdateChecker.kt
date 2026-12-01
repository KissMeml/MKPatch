package top.mkpatch.network

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.mkpatch.BuildConfig
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * 从官网仓库读取最新版本信息。
 *
 * version.json 的格式：
 * {"versionName":"1.1.0","versionCode":873,"url":"https://...","apkUrl":"https://...","sha256":"...","notes":"..."}
 */
object UpdateChecker {

    // GitHub Contents API works on networks where raw/Pages get reset, so try
    // it first and keep the static mirrors as fallbacks.
    private val VERSION_URLS = listOf(
        "https://api.github.com/repos/KissMeml/MKPatch-site/contents/version.json",
        "https://kissmeml.github.io/MKPatch-site/version.json",
        "https://raw.githubusercontent.com/KissMeml/MKPatch-site/main/version.json",
        "https://cdn.jsdelivr.net/gh/KissMeml/MKPatch-site@main/version.json",
    )

    private val fallbackClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val clients by lazy { listOf(NetworkDns.client(), fallbackClient) }

    data class Info(
        val versionName: String = "",
        val versionCode: Long = 0,
        val url: String = "",
        val apkUrl: String = "",
        val sha256: String = "",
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
                    Log.e("UpdateChecker", "source failed: $url", t)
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
            .header("User-Agent", "MKPatch/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body.string()
            if (url.contains("api.github.com")) {
                val encoded = JsonParser.parseString(body)
                    .asJsonObject
                    .get("content")
                    .asString
                    .filterNot { it == '\n' || it == '\r' || it == ' ' }
                val decoded = String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8)
                return Gson().fromJson(decoded, Info::class.java)
            }
            return Gson().fromJson(body, Info::class.java)
        }
    }
}
