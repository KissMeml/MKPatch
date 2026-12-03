package top.mkpatch.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import top.mkpatch.database.dao.ModuleDao
import top.mkpatch.database.dao.ScopeDao

import top.mkpatch.database.entity.LoadedModule
import top.mkpatch.database.entity.Scope

@Database(entities = [LoadedModule::class, Scope::class], version = 2, exportSchema = false)
abstract class LSPDatabase : RoomDatabase() {
    abstract fun moduleDao(): ModuleDao
    abstract fun scopeDao(): ScopeDao

    companion object {
        /**
         * Adds per-Android-user scope rows.
         *
         * Existing rows are kept in the primary user (userId 0). The table is recreated because
         * SQLite cannot change a primary key in place; the modulePkgName index and the foreign
         * key to LoadedModule are restored afterwards.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `Scope_new` (" +
                        "`appPkgName` TEXT NOT NULL, " +
                        "`modulePkgName` TEXT NOT NULL, " +
                        "`userId` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`appPkgName`, `modulePkgName`, `userId`), " +
                        "FOREIGN KEY(`modulePkgName`) REFERENCES `LoadedModule`(`pkgName`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "INSERT INTO `Scope_new` (`appPkgName`, `modulePkgName`, `userId`) " +
                        "SELECT `appPkgName`, `modulePkgName`, 0 FROM `Scope`"
                )
                db.execSQL("DROP TABLE `Scope`")
                db.execSQL("ALTER TABLE `Scope_new` RENAME TO `Scope`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_Scope_modulePkgName` ON `Scope` (`modulePkgName`)"
                )
            }
        }
    }
}
