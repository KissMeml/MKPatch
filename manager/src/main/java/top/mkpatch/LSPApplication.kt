package top.mkpatch

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.lsposed.hiddenapibypass.HiddenApiBypass
import top.mkpatch.manager.AppBroadcastReceiver
import top.mkpatch.manager.CrashCapture
import top.mkpatch.manager.ManagerLogger
import top.mkpatch.manager.ManagerIntegrity
import top.mkpatch.manager.ModuleScopeSyncStore
import mkpatch.util.NeoPackageManager
import mkpatch.util.ShizukuApi
import top.mkpatch.config.Configs
import top.mkpatch.service.KeepAliveService
import java.io.File

lateinit var lspApp: LSPApplication

class LSPApplication : Application() {

    lateinit var prefs: SharedPreferences
    lateinit var tmpApkDir: File

    var targetApkFiles: ArrayList<File>? = null
    val globalScope = CoroutineScope(Dispatchers.Default)


    override fun attachBaseContext(base: Context) {
        val prefs = base.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val rawLanguage = prefs.getString("language", "") ?: ""
        val language = normalizeLanguageTag(rawLanguage)
        if (language != rawLanguage) {
            prefs.edit().putString("language", language).apply()
        }
        super.attachBaseContext(applyLocale(base, language))
    }

    override fun onCreate() {
        super.onCreate()
        CrashCapture.install(this)
        ManagerIntegrity.verifyOnStartup(this)

        try {
        } catch (e: UnsatisfiedLinkError) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { HiddenApiBypass.addHiddenApiExemptions("") }
                .onFailure { it.printStackTrace() }
        }

        lspApp = this
        System.setProperty("java.io.tmpdir", cacheDir.absolutePath)
        filesDir.mkdir()
        tmpApkDir = noBackupFilesDir.resolve("apk").also { it.mkdirs() }
        prefs = lspApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
        ManagerLogger.init()
        ShizukuApi.init()
        // Re-arm every companion module's IXposedService binder on every manager process start,
        // not just once Shizuku connects: this is what undoes a companion going dark after the
        // manager was killed (e.g. swiped from recents) and never got its binder refreshed.
        // Shizuku, when it does come up, still re-runs this as a faster/more reliable retry via
        // ModuleActivationController.activate(), but a non-Shizuku install must not depend on it.
        globalScope.launch {
            ModuleScopeSyncStore.syncTrackedModuleScopes()
        }
        ShizukuApi.addOnReadyListener {
            globalScope.launch {
                ModuleScopeSyncStore.syncTrackedModuleScopes()
                NeoPackageManager.fetchAppList(Configs.targetUserId)
            }
        }
        AppBroadcastReceiver.register(this)
        if (Configs.keepAlive) {
            KeepAliveService.start(this)
        }
        globalScope.launch {
            NeoPackageManager.fetchAppList(Configs.targetUserId)
        }
    }

    companion object {
        private const val LEGACY_NYA_LANGUAGE_TAG = "zh-x-nya"
        private const val NYA_LANGUAGE_TAG = "zh-MO"

        fun normalizeLanguageTag(languageTag: String): String {
            return when (languageTag) {
                LEGACY_NYA_LANGUAGE_TAG -> NYA_LANGUAGE_TAG
                else -> languageTag
            }
        }

        fun applyLocale(context: Context, languageTag: String): Context {
            val normalizedLanguageTag = normalizeLanguageTag(languageTag)
            if (normalizedLanguageTag.isEmpty()) return context
            val locale = Locale.forLanguageTag(normalizedLanguageTag)
            Locale.setDefault(locale)
            val config = Configuration(context.resources.configuration)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                config.setLocales(LocaleList(locale))
            } else {
                @Suppress("DEPRECATION")
                config.locale = locale
            }
            return context.createConfigurationContext(config)
        }
    }
}
