package top.mkpatch.manager

import android.util.Log
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.mkpatch.config.ConfigManager
import top.mkpatch.lspApp

object ModuleScopeSyncStore {

    private const val TAG = "ModuleScopeSyncStore"
    private const val DIR_NAME = "module_scope_snapshots"

    suspend fun saveSnapshot(
        modulePackageName: String,
        appPackageNames: List<String>,
        userId: Int = UserDirectory.currentUserId(),
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("modulePackageName", modulePackageName)
                put("userId", userId)
                put(
                    "scope",
                    JSONArray().apply {
                        appPackageNames.distinct().sorted().forEach(::put)
                    }
                )
            }
            snapshotFile(modulePackageName, userId).writeText(payload.toString(), Charsets.UTF_8)
        }.onFailure {
            Log.w(TAG, "Failed to save scope snapshot for $modulePackageName (user $userId)", it)
        }
    }

    suspend fun deleteSnapshot(modulePackageName: String) =
        withContext(Dispatchers.IO) {
            runCatching {
                val prefix = "$modulePackageName@"
                val legacyName = "$modulePackageName.json"
                snapshotDir().listFiles()
                    ?.filter { it.name == legacyName || (it.name.startsWith(prefix) && it.name.endsWith(".json")) }
                    ?.forEach { file ->
                        if (file.exists() && !file.delete()) {
                            Log.w(TAG, "Failed to delete scope snapshot ${file.name}")
                        }
                    }
            }.onFailure {
                Log.w(TAG, "Failed to delete scope snapshots for $modulePackageName", it)
            }
        }

    // pushToCompanion() already prioritizes Shizuku and falls back to a standard exported
    // ContentProvider call on its own, so this must not gate on ShizukuApi.isReady or call the
    // Shizuku-only activate() directly: MKPatch is a rootless framework first, Shizuku is an
    // optional accelerant, and these two syncs are the only thing that re-arms a companion
    // module's IXposedService binder when the manager process (re)starts -- e.g. after it was
    // swiped from recents and the binder it had previously pushed died with it. Gating this on
    // Shizuku left every non-Shizuku install (the common case) with no self-heal at all.
    suspend fun syncTrackedModuleScopes() =
        withContext(Dispatchers.IO) {
            val currentUserId = UserDirectory.currentUserId()
            val dbPackages = runCatching {
                ConfigManager.getScopedModulePackageNames(currentUserId)
            }.getOrDefault(emptySet()).map { it to currentUserId }
            val filePackages = trackedModuleScopes()
            (dbPackages + filePackages).distinct().forEach { (modulePackageName, userId) ->
                ModuleActivationController.pushToCompanion(modulePackageName, userId)
            }
        }

    suspend fun syncModuleScopes(
        modulePackageNames: Collection<String>,
        userId: Int = UserDirectory.currentUserId(),
    ) =
        withContext(Dispatchers.IO) {
            modulePackageNames.distinct().forEach { modulePackageName ->
                ModuleActivationController.pushToCompanion(modulePackageName, userId)
            }
        }

    private fun trackedModuleScopes(): List<Pair<String, Int>> {
        val currentUserId = UserDirectory.currentUserId()
        return snapshotDir().listFiles()
            ?.mapNotNull { file ->
                runCatching {
                    val json = JSONObject(file.readText(Charsets.UTF_8))
                    val modulePackageName = json.optString("modulePackageName")
                    if (modulePackageName.isBlank()) return@runCatching null
                    modulePackageName to json.optInt("userId", currentUserId)
                }.onFailure {
                    Log.w(TAG, "Failed to read scope snapshot ${file.name}", it)
                }.getOrNull()
            }
            .orEmpty()
            .distinct()
    }

    private fun snapshotDir(): File {
        return File(lspApp.filesDir, DIR_NAME).also { dir ->
            if (!dir.exists()) {
                dir.mkdirs()
            }
        }
    }

    private fun snapshotFile(modulePackageName: String, userId: Int): File {
        return File(snapshotDir(), "$modulePackageName@$userId.json")
    }
}
