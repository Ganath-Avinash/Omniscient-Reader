package com.omniscientreader.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Word::class, Sighting::class, DayLog::class, StreakState::class, Wallet::class, Unlock::class],
    version = 2, exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun words(): WordDao
    abstract fun dayLogs(): DayLogDao
    abstract fun streak(): StreakDao
    abstract fun wallet(): WalletDao
    abstract fun unlocks(): UnlockDao

    companion object {
        /** Version 1 to 2: adds the wallet (XP and coins) and the list of bought items. Existing words and streak are kept. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `wallet` (`id` INTEGER NOT NULL, `xp` INTEGER NOT NULL, `coins` INTEGER NOT NULL, `seenLevel` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `unlock` (`itemId` TEXT NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`itemId`))")
            }
        }

        fun create(context: Context): AppDb =
            Room.databaseBuilder(context.applicationContext, AppDb::class.java, "easyread.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
