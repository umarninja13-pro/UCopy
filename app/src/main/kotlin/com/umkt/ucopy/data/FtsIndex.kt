package com.umkt.ucopy.data

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteDatabase

object FtsIndex {
    private const val SKIP = "NOT LIKE 'ucopy-vault:%'"

    fun create(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS ClipFts USING FTS4(title, content, category, content=`clips`, tokenize=unicode61)"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS clip_fts_bu BEFORE UPDATE ON clips BEGIN DELETE FROM ClipFts WHERE docid=OLD.rowid; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS clip_fts_bd BEFORE DELETE ON clips BEGIN DELETE FROM ClipFts WHERE docid=OLD.rowid; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS clip_fts_au AFTER UPDATE ON clips WHEN NEW.content $SKIP BEGIN " +
                "INSERT INTO ClipFts(docid, title, content, category) VALUES (NEW.rowid, NEW.title, NEW.content, NEW.category); END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS clip_fts_ai AFTER INSERT ON clips WHEN NEW.content $SKIP BEGIN " +
                "INSERT INTO ClipFts(docid, title, content, category) VALUES (NEW.rowid, NEW.title, NEW.content, NEW.category); END"
        )
    }

    fun backfill(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO ClipFts(docid, title, content, category) " +
                "SELECT rowid, title, content, category FROM clips WHERE content $SKIP"
        )
    }

    fun match(db: SupportSQLiteDatabase, query: String): Set<String> {
        val tokens = query.lowercase().split(Regex("\\s+"))
            .map { token -> token.filter { Character.isLetterOrDigit(it) } }
            .filter { it.isNotEmpty() }
            .take(8)
        if (tokens.isEmpty()) return emptySet()
        val expression = tokens.joinToString(" ") { "$it*" }
        return try {
            val ids = LinkedHashSet<String>()
            db.query(
                SimpleSQLiteQuery(
                    "SELECT clips.id FROM ClipFts JOIN clips ON clips.rowid = ClipFts.docid " +
                        "WHERE ClipFts MATCH ? AND clips.isDeleted = 0 LIMIT 500",
                    arrayOf<Any>(expression)
                )
            ).use { cursor ->
                while (cursor.moveToNext()) ids.add(cursor.getString(0))
            }
            ids
        } catch (e: Exception) {
            emptySet()
        }
    }
}
