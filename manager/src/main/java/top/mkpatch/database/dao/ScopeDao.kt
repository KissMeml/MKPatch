package top.mkpatch.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RewriteQueriesToDropUnusedColumns
import top.mkpatch.database.entity.LoadedModule
import top.mkpatch.database.entity.Scope

@Dao
interface ScopeDao {

    @RewriteQueriesToDropUnusedColumns
    @Query("SELECT * FROM LoadedModule INNER JOIN scope ON LoadedModule.pkgName = scope.modulePkgName WHERE scope.appPkgName = :appPkgName AND scope.userId = :userId")
    suspend fun getModulesForApp(appPkgName: String, userId: Int): List<LoadedModule>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(scope: Scope)

    @Delete
    suspend fun delete(scope: Scope)

    @Query("SELECT appPkgName FROM scope WHERE modulePkgName = :modulePkgName AND userId = :userId")
    suspend fun getAppsForModule(modulePkgName: String, userId: Int): List<String>

    @Query("SELECT DISTINCT modulePkgName FROM scope WHERE userId = :userId")
    suspend fun getScopedModulePackageNames(userId: Int): List<String>

    @Query("DELETE FROM scope WHERE appPkgName = :appPkgName AND userId = :userId")
    suspend fun deleteForApp(appPkgName: String, userId: Int)
}
