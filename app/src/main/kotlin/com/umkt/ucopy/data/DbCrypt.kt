package com.umkt.ucopy.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

object DbCrypt {
    const val NAME = "ucopy_database"
    private val MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)

    @Volatile
    private var loaded = false

    fun <T : RoomDatabase> protect(context: Context, builder: RoomDatabase.Builder<T>) {
        try {
            if (!loaded) {
                System.loadLibrary("sqlcipher")
                loaded = true
            }
            val secret = DbKey.get(context)
            val file = context.getDatabasePath(NAME)
            if (secret.fresh && file.exists() && !isPlain(file)) park(file)
            if (ready(context, file, secret.pass)) builder.openHelperFactory(SupportOpenHelperFactory(secret.pass))
        } catch (e: Throwable) {
            android.util.Log.w("DbCrypt", "Encryption unavailable, using plain database", e)
        }
    }

    private fun ready(context: Context, file: File, pass: ByteArray): Boolean {
        if (!file.exists()) return true
        if (!isPlain(file)) {
            File(file.path + ".plain.bak").delete()
            return true
        }
        return try {
            migrate(context, file, pass)
            true
        } catch (e: Throwable) {
            android.util.Log.w("DbCrypt", "Encryption migration failed", e)
            File(file.path + ".plain.tmp").delete()
            File(file.path + ".enc.tmp").delete()
            false
        }
    }

    private fun isPlain(file: File): Boolean {
        if (!file.exists() || file.length() < 16) return false
        val head = ByteArray(16)
        RandomAccessFile(file, "r").use { it.readFully(head) }
        return head.contentEquals(MAGIC)
    }

    private fun userVersion(file: File): Int {
        val bytes = ByteArray(4)
        RandomAccessFile(file, "r").use {
            it.seek(60)
            it.readFully(bytes)
        }
        val value = ((bytes[0].toInt() and 0xFF) shl 24) or ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF)
        return value.coerceAtLeast(1)
    }

    private fun park(file: File) {
        File(file.path + "-wal").delete()
        File(file.path + "-shm").delete()
        file.renameTo(File(file.path + ".lost-" + System.currentTimeMillis()))
    }

    private fun checkpoint(file: File) {
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        } finally {
            db.close()
        }
    }

    private fun open(context: Context, file: File, pass: ByteArray, version: Int): SupportSQLiteOpenHelper {
        val callback = object : SupportSQLiteOpenHelper.Callback(version) {
            override fun onCreate(db: SupportSQLiteDatabase) {}
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(file.path)
            .callback(callback)
            .build()
        return SupportOpenHelperFactory(pass).create(config)
    }

    private fun count(db: SupportSQLiteDatabase, schema: String): Long =
        db.query("SELECT COUNT(*) FROM $schema.clips").use { if (it.moveToFirst()) it.getLong(0) else -1L }

    private fun migrate(context: Context, file: File, pass: ByteArray) {
        val version = userVersion(file)
        val plain = File(file.path + ".plain.tmp")
        val enc = File(file.path + ".enc.tmp")
        for (f in listOf(plain, enc)) {
            f.delete()
            File(f.path + "-journal").delete()
        }
        checkpoint(file)
        file.copyTo(plain, overwrite = true)
        var expected = -1L
        val helper = open(context, enc, pass, version)
        try {
            val db = helper.writableDatabase
            db.execSQL("ATTACH DATABASE '" + plain.path.replace("'", "''") + "' AS plain KEY ''")
            copyAll(db)
            expected = count(db, "plain")
            check(expected == count(db, "main")) { "Row count mismatch" }
            db.execSQL("DETACH DATABASE plain")
        } finally {
            helper.close()
        }
        val verify = open(context, enc, pass, version)
        try {
            check(count(verify.readableDatabase, "main") == expected) { "Verification failed" }
        } finally {
            verify.close()
        }
        val backup = File(file.path + ".plain.bak")
        backup.delete()
        File(file.path + "-wal").delete()
        File(file.path + "-shm").delete()
        if (!file.renameTo(backup)) throw IOException("Cannot keep backup")
        if (!enc.renameTo(file)) {
            backup.renameTo(file)
            throw IOException("Cannot install encrypted database")
        }
        plain.delete()
    }

    private fun copyAll(db: SupportSQLiteDatabase) {
        val tables = ArrayList<Pair<String, String>>()
        db.query(
            "SELECT name, sql FROM plain.sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT LIKE 'ClipFts%' AND sql IS NOT NULL"
        ).use { while (it.moveToNext()) tables.add(it.getString(0) to it.getString(1)) }
        val indexes = ArrayList<String>()
        db.query(
            "SELECT sql FROM plain.sqlite_master WHERE type='index' AND sql IS NOT NULL AND tbl_name NOT LIKE 'ClipFts%'"
        ).use { while (it.moveToNext()) indexes.add(it.getString(0)) }
        db.beginTransaction()
        try {
            for ((name, sql) in tables) {
                db.execSQL(sql)
                db.execSQL("INSERT INTO main.`$name` SELECT * FROM plain.`$name`")
            }
            for (sql in indexes) db.execSQL(sql)
            FtsIndex.create(db)
            FtsIndex.backfill(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
