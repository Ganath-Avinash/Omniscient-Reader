package com.omniscientreader.data.dictionary

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Read-only dictionary bundled as assets/dictionary.db (tables: entry, irregular).
 * Copied once to app storage on first use; bump [ASSET_VERSION] when the bundled file changes.
 */
class SqliteDictionary(private val context: Context) : DictionarySource {
    private val db: SQLiteDatabase by lazy { open() }

    private fun open(): SQLiteDatabase {
        val target = context.getDatabasePath("dictionary-v$ASSET_VERSION.db")
        if (!target.exists() || target.length() == 0L) {
            target.parentFile?.mkdirs()
            val tmp = File(target.path + ".tmp")
            context.assets.open("dictionary.db").use { input -> tmp.outputStream().use { input.copyTo(it) } }
            tmp.renameTo(target)
        }
        return SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READONLY)
    }

    /** Copies and opens the database now, so the first Look up does not pay for it. Safe to call from any thread. */
    fun warmUp() { db.rawQuery("SELECT 1", null).use { it.moveToFirst() } }

    override fun irregular(form: String): String? =
        db.rawQuery("SELECT lemma FROM irregular WHERE form = ?", arrayOf(form)).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    override fun entry(lemma: String): DictEntry? =
        db.rawQuery("SELECT lemma, pos, meaning, example, freq FROM entry WHERE lemma = ? ORDER BY rowid LIMIT 1", arrayOf(lemma)).use { c ->
            if (c.moveToFirst()) DictEntry(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4)) else null
        }

    private companion object { const val ASSET_VERSION = 2 }
}
