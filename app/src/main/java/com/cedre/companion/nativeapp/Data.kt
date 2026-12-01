package com.cedre.companion.nativeapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.LocalDateTime

data class WorkTask(
    val id: Long, val title: String, val project: String, val category: String,
    val priority: String, val minutes: Int, val status: String, val day: String,
)
data class Idea(val id: Long, val title: String, val details: String, val project: String, val tier: String)
data class Checkpoint(
    val id: Long, val project: String, val achievement: String, val stoppedAt: String,
    val problem: String, val nextStep: String, val active: Boolean,
)

class CompanionDatabase(context: Context) : SQLiteOpenHelper(context, "cedre_companion_native.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,project TEXT NOT NULL DEFAULT '',category TEXT NOT NULL,priority TEXT NOT NULL,minutes INTEGER NOT NULL,status TEXT NOT NULL,day TEXT NOT NULL,created_at TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE ideas(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,details TEXT NOT NULL DEFAULT '',project TEXT NOT NULL DEFAULT '',tier TEXT NOT NULL,created_at TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE checkpoints(id INTEGER PRIMARY KEY AUTOINCREMENT,project TEXT NOT NULL,achievement TEXT NOT NULL,stopped_at TEXT NOT NULL,problem TEXT NOT NULL,next_step TEXT NOT NULL,active INTEGER NOT NULL,created_at TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)""")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun tasks(day: String = LocalDate.now().toString()): List<WorkTask> = readableDatabase.rawQuery(
        "SELECT id,title,project,category,priority,minutes,status,day FROM tasks WHERE day=? ORDER BY CASE priority WHEN 'urgent' THEN 0 WHEN 'important' THEN 1 ELSE 2 END,id DESC",
        arrayOf(day)
    ).use { c -> buildList { while (c.moveToNext()) add(WorkTask(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getInt(5),c.getString(6),c.getString(7))) } }

    fun addTask(title: String, project: String, category: String, priority: String, minutes: Int) {
        writableDatabase.insert("tasks", null, ContentValues().apply {
            put("title", title); put("project", project); put("category", category); put("priority", priority)
            put("minutes", minutes); put("status", "pending"); put("day", LocalDate.now().toString()); put("created_at", LocalDateTime.now().toString())
        })
    }
    fun taskStatus(id: Long, status: String) = writableDatabase.update("tasks", ContentValues().apply { put("status", status) }, "id=?", arrayOf(id.toString()))
    fun deleteTask(id: Long) = writableDatabase.delete("tasks", "id=?", arrayOf(id.toString()))
    fun carryIncomplete(): Int = writableDatabase.update("tasks", ContentValues().apply {
        put("day", LocalDate.now().plusDays(1).toString()); put("status", "pending")
    }, "day=? AND status!='done'", arrayOf(LocalDate.now().toString()))

    fun ideas(): List<Idea> = readableDatabase.rawQuery("SELECT id,title,details,project,tier FROM ideas ORDER BY CASE tier WHEN 'P0' THEN 0 WHEN 'P1' THEN 1 WHEN 'P2' THEN 2 ELSE 3 END,id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(Idea(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4))) }
    }
    fun addIdea(title: String, details: String, project: String, tier: String) {
        writableDatabase.insert("ideas", null, ContentValues().apply {
            put("title", title); put("details", details); put("project", project); put("tier", tier); put("created_at", LocalDateTime.now().toString())
        })
    }
    fun deleteIdea(id: Long) = writableDatabase.delete("ideas", "id=?", arrayOf(id.toString()))

    fun checkpoints(): List<Checkpoint> = readableDatabase.rawQuery("SELECT id,project,achievement,stopped_at,problem,next_step,active FROM checkpoints ORDER BY active DESC,id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(Checkpoint(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getInt(6)==1)) }
    }
    fun addCheckpoint(project: String, achievement: String, stoppedAt: String, problem: String, nextStep: String) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.execSQL("UPDATE checkpoints SET active=0")
            writableDatabase.insert("checkpoints", null, ContentValues().apply {
                put("project", project); put("achievement", achievement); put("stopped_at", stoppedAt); put("problem", problem); put("next_step", nextStep); put("active", 1); put("created_at", LocalDateTime.now().toString())
            })
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }
    fun resumeCheckpoint(id: Long) = writableDatabase.update("checkpoints", ContentValues().apply { put("active", 0) }, "id=?", arrayOf(id.toString()))

    fun getSetting(key: String, fallback: String): String = readableDatabase.rawQuery("SELECT value FROM settings WHERE key=?", arrayOf(key)).use { if (it.moveToFirst()) it.getString(0) else fallback }
    fun setSetting(key: String, value: String) = writableDatabase.insertWithOnConflict("settings", null, ContentValues().apply { put("key", key); put("value", value) }, SQLiteDatabase.CONFLICT_REPLACE)
}
