package top.mkpatch.config

import kotlinx.coroutines.Dispatchers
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

    suspend fun reset() {
        installBuiltin("mkpatch.key")
        Configs.keyStorePassword = "mkpatch2026"
        Configs.keyStoreAlias = "mkpatch"
        Configs.keyStoreAliasPassword = "mkpatch2026"
        Configs.keyStorePreset = KeystorePreset.MKPATCH
    }

    suspend fun setBuiltinNpatch() {
        installBuiltin("npatch.key")
        Configs.keyStorePassword = "123456"
        Configs.keyStoreAlias = "key0"
        Configs.keyStoreAliasPassword = "123456"
        Configs.keyStorePreset = KeystorePreset.NPATCH
    }

    suspend fun setBuiltinFpa() {
        installBuiltin("fpa_app.key")
        Configs.keyStorePassword = "12345678"
        Configs.keyStoreAlias = "app"
        Configs.keyStoreAliasPassword = "12345678"
        Configs.keyStorePreset = KeystorePreset.FPA
    }

    suspend fun setBuiltinXpatch() {
        installBuiltin("xp.key")
        Configs.keyStorePassword = "xp2026"
        Configs.keyStoreAlias = "xp"
        Configs.keyStoreAliasPassword = "xp2026"
        Configs.keyStorePreset = KeystorePreset.XPATCH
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
        }
    }
}
