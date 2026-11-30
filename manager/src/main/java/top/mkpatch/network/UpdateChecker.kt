package top.mkpatch.network

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import top.mkpatch.BuildConfig
import java.io.IOException

/**
 * 从官网静态文件读取最新版本信息。
 *
 * 官网仓库是公开的，所以匿名请求 raw.githubusercontent.com 即可，不需要 GitHub Token。
 * version.json 的格式：
 * {"versionName":"1.1.0","versionCode":861,"url":"https://t.me/mkpatch","notes":"..."}
 */
object UpdateChecker {

    private const val VERSION_URL =
        "https://raw.githubusercontent.com/KissMeml/MKPatch-site/main/version.json"

    data class Info(
        val versionName: String = "",
        val versionCode: Long = 0,
        val url: String = "",
        val notes: String = "",
    ) {
        fun isNewer(): Boolean = versionCode > BuildConfig.VERSION_CODE
    }

    suspend fun check(): Info? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(VERSION_URL)
            .header("Accept", "application/json")
            .build()
        NetworkDns.client().newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body.string()
            Gson().fromJson(body, Info::class.java)
        }
    }
}
