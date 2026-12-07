package top.mkpatch.config

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.mkpatch.lspApp
import java.io.File

enum class KeystorePreset(val prefValue: String) {
    MKPATCH("mkpatch"),
    NPATCH("npatch"),
    FPA("fpa"),
    XPATCH("xpatch"),
    CUSTOM("custom");

    companion object {
        fun fromPrefValue(value: String?, fallback: KeystorePreset): KeystorePreset {
            return values().firstOrNull { it.prefValue == value } ?: fallback
        }
    }
}

object MyKeyStore {

    private const val TAG = "MyKeyStore"

    val file = File("${lspApp.filesDir}/keystore.bks")
    val tmpFile = File("${lspApp.filesDir}/keystore.bks.tmp")

    private suspend fun installBuiltin(assetName: String) {
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            lspApp.assets.open(assetName).use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            tmpFile.delete()
        }
    }

    /**
     * Built-in presets are signed by the patcher from its own asset, so the preset and its
     * credentials must be applied synchronously. The keystore copy is only a fallback and is
     * allowed to finish in the application scope, even if the settings screen is left meanwhile.
     */
    private fun installBuiltinAsync(assetName: String) {
        lspApp.globalScope.launch(Dispatchers.IO) {
            runCatching { installBuiltin(assetName) }
                .onFailure { Log.w(TAG, "Failed to install built-in keystore $assetName", it) }
        }
    }

    fun reset() {
        Configs.customKeyImported = false
        Configs.keyStorePassword = "mkpatch2026"
        Configs.keyStoreAlias = "mkpatch"
        Configs.keyStoreAliasPassword = "mkpatch2026"
        Configs.keyStorePreset = KeystorePreset.MKPATCH
        installBuiltinAsync("mkpatch.key")
    }

    fun setBuiltinNpatch() {
        Configs.customKeyImported = false
        Configs.keyStorePassword = "123456"
        Configs.keyStoreAlias = "key0"
        Configs.keyStoreAliasPassword = "123456"
        Configs.keyStorePreset = KeystorePreset.NPATCH
        installBuiltinAsync("npatch.key")
    }

    fun setBuiltinFpa() {
        Configs.customKeyImported = false
        Configs.keyStorePassword = "12345678"
        Configs.keyStoreAlias = "app"
        Configs.keyStoreAliasPassword = "12345678"
        Configs.keyStorePreset = KeystorePreset.FPA
        installBuiltinAsync("fpa_app.key")
    }

    fun setBuiltinXpatch() {
        Configs.customKeyImported = false
        Configs.keyStorePassword = "xp2026"
        Configs.keyStoreAlias = "xp"
        Configs.keyStoreAliasPassword = "xp2026"
        Configs.keyStorePreset = KeystorePreset.XPATCH
        installBuiltinAsync("xp.key")
    }

    suspend fun setCustom(password: String, alias: String, aliasPassword: String) {
        withContext(Dispatchers.IO) {
            file.delete()
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
            Configs.keyStorePassword = password
            Configs.keyStoreAlias = alias
            Configs.keyStoreAliasPassword = aliasPassword
            Configs.keyStorePreset = KeystorePreset.CUSTOM
            Configs.customKeyImported = true
        }
    }
}
