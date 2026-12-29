package com.i1co.icadreader.data

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class CadLibrary(context: Context) : SQLiteOpenHelper(context, "icad_library.db", null, 1) {
    private val app = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE documents (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            display_name TEXT NOT NULL,
            local_path TEXT NOT NULL UNIQUE,
            extension TEXT NOT NULL,
            last_opened_at INTEGER NOT NULL,
            last_position TEXT NOT NULL DEFAULT ''
        )""")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun importUri(uri: Uri): CadDocument {
        val resolver = app.contentResolver
        var name = "cad_document"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        require(ext in SUPPORTED_EXTENSIONS) { "Định dạng .$ext chưa được hỗ trợ." }
        val folder = File(app.filesDir, "cad_documents").apply { mkdirs() }
        val safeName = name.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val destination = File(folder, "${System.currentTimeMillis()}_$safeName")
        resolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Không thể đọc tệp được chọn." }
            FileOutputStream(destination).use { output -> input.copyTo(output) }
        }
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("display_name", name)
            put("local_path", destination.absolutePath)
            put("extension", ext)
            put("last_opened_at", now)
            put("last_position", "")
        }
        val id = writableDatabase.insertOrThrow("documents", null, values)
        pruneHistory()
        return CadDocument(id, name, destination.absolutePath, ext, now, "")
    }

    fun recent(limit: Int = 100): List<CadDocument> {
        val result = mutableListOf<CadDocument>()
        readableDatabase.rawQuery(
            "SELECT id,display_name,local_path,extension,last_opened_at,last_position FROM documents ORDER BY last_opened_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) result += CadDocument(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4), c.getString(5))
        }
        return result
    }

    fun touch(id: Long) {
        writableDatabase.update("documents", ContentValues().apply { put("last_opened_at", System.currentTimeMillis()) }, "id=?", arrayOf(id.toString()))
    }

    fun savePosition(id: Long, position: String) {
        writableDatabase.update("documents", ContentValues().apply {
            put("last_position", position)
            put("last_opened_at", System.currentTimeMillis())
        }, "id=?", arrayOf(id.toString()))
    }

    private fun pruneHistory() {
        val db = writableDatabase
        val expired = mutableListOf<String>()
        db.rawQuery("SELECT local_path FROM documents ORDER BY last_opened_at DESC LIMIT -1 OFFSET 100", null).use { c ->
            while (c.moveToNext()) expired += c.getString(0)
        }
        expired.forEach { File(it).delete() }
        db.execSQL("DELETE FROM documents WHERE id NOT IN (SELECT id FROM documents ORDER BY last_opened_at DESC LIMIT 100)")
    }

    fun clearHistory() {
        writableDatabase.delete("documents", null, null)
        File(app.filesDir, "cad_documents").deleteRecursively()
    }

    companion object {
        val SUPPORTED_EXTENSIONS = setOf("dwg", "dxf", "dwf", "dwfx")
    }
}
