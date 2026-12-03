package top.mkpatch.manager

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.mkpatch.BuildConfig
import top.mkpatch.config.Configs
import top.mkpatch.config.KeystorePreset
import top.mkpatch.config.MyKeyStore
import top.mkpatch.config.ThemeConfig
import top.mkpatch.config.ThemeMode
import top.mkpatch.config.dataStore
import top.mkpatch.database.entity.LoadedModule
import top.mkpatch.lspApp
import top.mkpatch.network.DnsProvider
import top.mkpatch.network.NetworkDns
import top.mkpatch.config.ConfigManager
import mkpatch.util.NeoPackageManager
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Small, XPatch-compatible backup format.
 *
 * Layout:
 *   manifest.json
 *   settings.json
 *   scope.json
 *   signatures.json
 *   signatures/custom.bin
 *
 * The documents use the same names and the same top-level scope shape as
 * xunyyds/xpatch-manager, so a backup can be inspected by both managers.
 * Unknown keys are ignored on restore.
 */
object BackupManager {

    private const val MANIFEST = "manifest.json"
    private const val SETTINGS = "settings.json"
    private const val SCOPE = "scope.json"
    private const val SIGNATURES = "signatures.json"
    private const val SIGNATURE_BIN = "signatures/custom.bin"
    private const val FORMAT = "xpatch-backup"
    private const val FORMAT_VERSION = 1

    data class Result(val ok: Boolean, val summary: String)

    /** 备份范围。恢复端对缺失的分段会自动跳过，因此旧备份仍然兼容。 */
    data class ScopeOptions(
        val settings: Boolean = true,
        val scope: Boolean = true,
        val signatures: Boolean = true,
    ) {
        val isEmpty: Boolean get() = !settings && !scope && !signatures

        val selectedNames: List<String>
            get() = buildList {
                if (settings) add("settings")
                if (scope) add("scope")
                if (signatures) add("signatures")
            }
    }

    suspend fun export(
        context: Context,
        uri: Uri,
        options: ScopeOptions = ScopeOptions(),
    ): Result = withContext(Dispatchers.IO) {
        runCatching {
            if (options.isEmpty) return@runCatching Result(false, "没有选择要备份的内容")

            val settings = if (options.settings) {
                val theme = ThemeConfig.getThemeFlow(context).first()
                JSONObject().apply {
                    put("app", "MKPatch")
                    put("appVersion", BuildConfig.VERSION_NAME)
                    put("themeMode", theme.themeMode.value)
                    put("monet", theme.useMonet)
                    put("customColor", theme.customColor)
                    put("floatingGlassLevel", theme.floatingGlassLevel.value)
                    put("keystorePreset", Configs.keyStorePreset.prefValue)
                    put("dnsProvider", NetworkDns.selectedProvider().name)
                    put("repoBaseUrl", Configs.repoBaseUrl)
                    put("language", Configs.language)
                    put("outputFullLog", Configs.outputFullLog)
                    put("installNotification", Configs.installNotificationEnabled)
                    put("installAllUsers", Configs.installAllUsers)
                }
            } else null

            val modules = if (options.scope) ConfigManager.getAllConfiguredModules() else emptyList()
            val scopeJson = JSONObject()
            val modulePaths = JSONObject()
            val enabled = JSONArray()
            if (options.scope) {
                modules.forEach { module ->
                    enabled.put(module.pkgName)
                    modulePaths.put(module.pkgName, module.apkPath)
                    val apps = ConfigManager.getAppsForModule(module.pkgName, Configs.targetUserId)
                    scopeJson.put(module.pkgName, JSONArray(apps))
                }
            }
            val scope = if (options.scope) {
                JSONObject().apply {
                    put("enabledModules", enabled)
                    put("scope", scopeJson)
                    put("modules", modulePaths)
                }
            } else null

            val signatures = if (options.signatures) {
                JSONObject().apply {
                    put("default", Configs.keyStorePreset.prefValue)
                    put("profiles", JSONArray())
                }
            } else null
            val customKey = if (options.signatures && Configs.keyStorePreset == KeystorePreset.CUSTOM) {
                MyKeyStore.file
            } else null
            if (signatures != null && customKey != null && customKey.isFile) {
                signatures.put(
                    "profiles",
                    JSONArray().put(
                        JSONObject().apply {
                            put("id", "custom")
                            put("name", "Custom")
                            put("kind", "CUSTOM")
                            put("file", "custom.bin")
                        },
                    ),
                )
            }

            val manifest = JSONObject().apply {
                put("format", FORMAT)
                put("version", FORMAT_VERSION)
                put("app", "MKPatch")
                put("appVersion", BuildConfig.VERSION_NAME)
                put("createdAt", System.currentTimeMillis())
                put("scopes", JSONArray(options.selectedNames))
            }

            context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                    fun entry(name: String, text: String) {
                        zip.putNextEntry(ZipEntry(name))
                        zip.write(text.toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                    entry(MANIFEST, manifest.toString(2))
                    if (settings != null) entry(SETTINGS, settings.toString(2))
                    if (scope != null) entry(SCOPE, scope.toString(2))
                    if (signatures != null) entry(SIGNATURES, signatures.toString(2))
                    if (customKey != null && customKey.isFile) {
                        zip.putNextEntry(ZipEntry(SIGNATURE_BIN))
                        customKey.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            } ?: error("Cannot open backup destination")

            val summary = buildString {
                append("已备份：")
                if (options.settings) append("设置；")
                if (options.scope) append("${modules.size} 个模块与 ${scopeJson.length()} 组作用域；")
                if (options.signatures) append("签名；")
            }.trimEnd('；')
            Result(true, summary)
        }.getOrElse { Result(false, it.message ?: "备份失败") }
    }

    suspend fun restore(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            val entries = HashMap<String, ByteArray>()
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) continue
                        if (entry.name == MANIFEST || entry.name == SETTINGS
                            || entry.name == SCOPE || entry.name == SIGNATURES
                            || entry.name == SIGNATURE_BIN
                        ) {
                            entries[entry.name] = zip.readBytes()
                        }
                        zip.closeEntry()
                    }
                }
            } ?: error("Cannot open backup")

            val manifest = entries[MANIFEST]?.let { JSONObject(String(it, Charsets.UTF_8)) }
                ?: error("Not an XPatch backup: manifest.json missing")
            if (manifest.optString("format") != FORMAT) {
                error("Unsupported backup format: ${manifest.optString("format")}")
            }

            var summary = ""
            entries[SETTINGS]?.let { bytes ->
                val settings = JSONObject(String(bytes, Charsets.UTF_8))
                val modeValue = settings.optInt("themeMode", ThemeMode.SYSTEM.value)
                val mode = ThemeMode.fromValue(modeValue)
                context.dataStore.edit { prefs ->
                    prefs[ThemeConfig.THEME_MODE] = mode.value
                    if (settings.has("monet")) prefs[ThemeConfig.USE_MONET] = settings.optBoolean("monet")
                    if (settings.has("customColor")) prefs[ThemeConfig.CUSTOM_COLOR] = settings.optInt("customColor")
                    if (settings.has("floatingGlassLevel")) {
                        prefs[ThemeConfig.FLOATING_GLASS_LEVEL] = settings.optInt("floatingGlassLevel", 1)
                    }
                }
                settings.optString("keystorePreset").takeIf { it.isNotBlank() }?.let { value ->
                    KeystorePreset.fromPrefValue(value, Configs.keyStorePreset).let {
                        Configs.keyStorePreset = it
                    }
                }
                if (settings.has("repoBaseUrl")) Configs.repoBaseUrl = settings.optString("repoBaseUrl")
                if (settings.has("language")) Configs.language = settings.optString("language")
                if (settings.has("outputFullLog")) Configs.outputFullLog = settings.optBoolean("outputFullLog")
                if (settings.has("installNotification")) {
                    Configs.installNotificationEnabled = settings.optBoolean("installNotification")
                }
                if (settings.has("installAllUsers")) Configs.installAllUsers = settings.optBoolean("installAllUsers")
                summary += "设置已恢复；"
            }

            entries[SCOPE]?.let { bytes ->
                val scope = JSONObject(String(bytes, Charsets.UTF_8))
                val modulePaths = scope.optJSONObject("modules")
                val installed = NeoPackageManager.appList.associateBy { it.app.packageName }
                var restored = 0
                scope.optJSONObject("scope")?.let { map ->
                    map.keys().forEach { modulePkg ->
                        val path = modulePaths?.optString(modulePkg).orEmpty()
                            .ifBlank { installed[modulePkg]?.app?.sourceDir.orEmpty() }
                        if (path.isBlank()) return@forEach
                        val apk = File(path)
                        if (!apk.isFile) return@forEach
                        val apps = map.optJSONArray(modulePkg) ?: return@forEach
                        for (i in 0 until apps.length()) {
                            val app = apps.optString(i).ifBlank { continue }
                            runCatching {
                                ConfigManager.activateModule(
                                    app,
                                    LoadedModule(modulePkg, apk.absolutePath),
                                    Configs.targetUserId,
                                )
                            }
                            restored++
                        }
                    }
                }
                summary += "作用域 $restored 条；"
            }

            entries[SIGNATURES]?.let { bytes ->
                val signatures = JSONObject(String(bytes, Charsets.UTF_8))
                val bin = entries[SIGNATURE_BIN]
                if (bin != null) {
                    MyKeyStore.file.writeBytes(bin)
                    Configs.keyStorePreset = KeystorePreset.CUSTOM
                    summary += "自定义签名已恢复；"
                } else {
                    signatures.optString("default").takeIf { it.isNotBlank() }?.let { value ->
                        Configs.keyStorePreset = KeystorePreset.fromPrefValue(value, Configs.keyStorePreset)
                    }
                }
            }

            Result(true, summary.ifBlank { "备份已恢复" })
        }.getOrElse { Result(false, it.message ?: "恢复失败") }
    }

    fun readBytes(input: java.io.InputStream): ByteArray = input.readBytes()

    /** XPatch writes DnsProvider names differently; keep the mapping intentionally loose. */
    fun dnsProviderOf(name: String): DnsProvider? =
        DnsProvider.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
}
