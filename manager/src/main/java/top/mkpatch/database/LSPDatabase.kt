package top.mkpatch.database

import androidx.room.Database
import androidx.room.RoomDatabase
import top.mkpatch.database.dao.ModuleDao
import top.mkpatch.database.dao.ScopeDao

import top.mkpatch.database.entity.LoadedModule
import top.mkpatch.database.entity.Scope

@Database(entities = [LoadedModule::class, Scope::class], version = 1, exportSchema = false)
abstract class LSPDatabase : RoomDatabase() {
    abstract fun moduleDao(): ModuleDao
    abstract fun scopeDao(): ScopeDao
}
