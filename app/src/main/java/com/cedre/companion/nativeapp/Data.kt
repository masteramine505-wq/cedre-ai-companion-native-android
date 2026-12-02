package com.cedre.companion.nativeapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.LocalDateTime

data class WorkTask(val id: Long, val title: String, val project: String, val category: String, val priority: String, val minutes: Int, val status: String, val day: String)
data class Idea(val id: Long, val title: String, val details: String, val project: String, val tier: String)
data class Checkpoint(val id: Long, val project: String, val achievement: String, val stoppedAt: String, val problem: String, val nextStep: String, val active: Boolean)

sealed interface DatabaseResult<out T> {
    data class Success<T>(val value: T) : DatabaseResult<T>
    data class Failure(val reason: String) : DatabaseResult<Nothing>
}

/** Local-only persistence. User content is never logged. */
class CompanionDatabase(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    override fun onCreate(db: SQLiteDatabase) = createSchema(db)

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        var version = oldVersion
        if (version < 2) {
            // v1 already has all user data columns. v2 only adds indexes and invariants.
            // Keep the newest active checkpoint if an interrupted legacy write created duplicates.
            db.execSQL("UPDATE checkpoints SET active=0 WHERE active=1 AND id NOT IN (SELECT MAX(id) FROM checkpoints WHERE active=1)")
            createIndexes(db)
            version = 2
        }
        if (version != newVersion) throw SQLiteException("Unsupported database migration")
    }

    private fun createSchema(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,project TEXT NOT NULL DEFAULT '',category TEXT NOT NULL,priority TEXT NOT NULL,minutes INTEGER NOT NULL,status TEXT NOT NULL,day TEXT NOT NULL,created_at TEXT NOT NULL)")
        db.execSQL("CREATE TABLE ideas(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,details TEXT NOT NULL DEFAULT '',project TEXT NOT NULL DEFAULT '',tier TEXT NOT NULL,created_at TEXT NOT NULL)")
        db.execSQL("CREATE TABLE checkpoints(id INTEGER PRIMARY KEY AUTOINCREMENT,project TEXT NOT NULL,achievement TEXT NOT NULL,stopped_at TEXT NOT NULL,problem TEXT NOT NULL,next_step TEXT NOT NULL,active INTEGER NOT NULL,created_at TEXT NOT NULL)")
        db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)")
        createIndexes(db)
    }

    private fun createIndexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_day_status ON tasks(day, status)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_day_priority ON tasks(day, priority)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_ideas_tier ON ideas(tier)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_single_active_checkpoint ON checkpoints(active) WHERE active = 1")
    }

    fun tasks(day: String = LocalDate.now().toString()): List<WorkTask> = querySafely(emptyList()) {
        readableDatabase.rawQuery("SELECT id,title,project,category,priority,minutes,status,day FROM tasks WHERE day=? ORDER BY CASE priority WHEN 'urgent' THEN 0 WHEN 'important' THEN 1 ELSE 2 END,id DESC", arrayOf(day)).use { c ->
            buildList { while (c.moveToNext()) add(WorkTask(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5), c.getString(6), c.getString(7))) }
        }
    }

    fun addTask(title: String, project: String, category: String, priority: String, minutes: Int): DatabaseResult<Long> {
        val task = TaskInput(title, project, category, priority, minutes).validated().getOrElse { return DatabaseResult.Failure(it.message ?: "بيانات المهمة غير صالحة.") }
        return writeSafely {
        writableDatabase.insertOrThrow("tasks", null, ContentValues().apply {
            put("title", task.title); put("project", task.project); put("category", task.category); put("priority", task.priority)
            put("minutes", task.minutes); put("status", TASK_PENDING); put("day", LocalDate.now().toString()); put("created_at", LocalDateTime.now().toString())
        })
        }
    }

    fun updateTask(id: Long, title: String, project: String, category: String, priority: String, minutes: Int): DatabaseResult<Unit> {
        val task = TaskInput(title, project, category, priority, minutes).validated().getOrElse { return DatabaseResult.Failure(it.message ?: "بيانات المهمة غير صالحة.") }
        return writeSafely {
        if (writableDatabase.update("tasks", ContentValues().apply {
                put("title", task.title); put("project", task.project); put("category", task.category); put("priority", task.priority); put("minutes", task.minutes)
            }, "id=?", arrayOf(id.toString())) == 1) Unit else throw MissingRecordException()
        }
    }

    fun taskStatus(id: Long, status: String): DatabaseResult<Unit> {
        if (status !in TASK_STATUSES) return DatabaseResult.Failure("حالة المهمة غير صالحة.")
        return writeSafely {
            if (writableDatabase.update("tasks", ContentValues().apply { put("status", status) }, "id=?", arrayOf(id.toString())) == 1) Unit else throw MissingRecordException()
        }
    }

    fun deleteTask(id: Long): DatabaseResult<Unit> = deleteById("tasks", id)

    /** Repeated calls are no-ops: moved rows no longer match the original day. Completed rows never match. */
    fun carryIncomplete(sourceDay: LocalDate = LocalDate.now()): DatabaseResult<Int> = writeSafely {
        writableDatabase.update("tasks", ContentValues().apply { put("day", sourceDay.plusDays(1).toString()); put("status", TASK_PENDING) }, "day=? AND status IN (?, ?)", arrayOf(sourceDay.toString(), TASK_PENDING, TASK_IN_PROGRESS))
    }

    fun ideas(): List<Idea> = querySafely(emptyList()) {
        readableDatabase.rawQuery("SELECT id,title,details,project,tier FROM ideas ORDER BY CASE tier WHEN 'P0' THEN 0 WHEN 'P1' THEN 1 WHEN 'P2' THEN 2 ELSE 3 END,id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(Idea(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4))) }
        }
    }

    fun addIdea(title: String, details: String, project: String, tier: String): DatabaseResult<Long> {
        val idea = IdeaInput(title, details, project, tier).validated().getOrElse { return DatabaseResult.Failure(it.message ?: "بيانات الفكرة غير صالحة.") }
        return writeSafely { writableDatabase.insertOrThrow("ideas", null, ContentValues().apply { put("title", idea.title); put("details", idea.details); put("project", idea.project); put("tier", idea.tier); put("created_at", LocalDateTime.now().toString()) }) }
    }

    fun updateIdea(id: Long, title: String, details: String, project: String, tier: String): DatabaseResult<Unit> {
        val idea = IdeaInput(title, details, project, tier).validated().getOrElse { return DatabaseResult.Failure(it.message ?: "بيانات الفكرة غير صالحة.") }
        return writeSafely { if (writableDatabase.update("ideas", ContentValues().apply { put("title", idea.title); put("details", idea.details); put("project", idea.project); put("tier", idea.tier) }, "id=?", arrayOf(id.toString())) == 1) Unit else throw MissingRecordException() }
    }

    fun deleteIdea(id: Long): DatabaseResult<Unit> = deleteById("ideas", id)

    fun checkpoints(): List<Checkpoint> = querySafely(emptyList()) {
        readableDatabase.rawQuery("SELECT id,project,achievement,stopped_at,problem,next_step,active FROM checkpoints ORDER BY active DESC,id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(Checkpoint(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getInt(6) == 1)) }
        }
    }

    fun addCheckpoint(project: String, achievement: String, stoppedAt: String, problem: String, nextStep: String): DatabaseResult<Long> {
        val checkpoint = CheckpointInput(project, achievement, stoppedAt, problem, nextStep).validated().getOrElse { return DatabaseResult.Failure(it.message ?: "بيانات نقطة التوقف غير صالحة.") }
        return writeSafely {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update("checkpoints", ContentValues().apply { put("active", 0) }, "active=1", null)
            db.insertOrThrow("checkpoints", null, ContentValues().apply {
                put("project", checkpoint.project); put("achievement", checkpoint.achievement); put("stopped_at", checkpoint.stoppedAt); put("problem", checkpoint.problem); put("next_step", checkpoint.nextStep); put("active", 1); put("created_at", LocalDateTime.now().toString())
            }).also { db.setTransactionSuccessful() }
        } finally { db.endTransaction() }
        }
    }

    fun updateCheckpoint(id: Long, project: String, achievement: String, stoppedAt: String, problem: String, nextStep: String): DatabaseResult<Unit> {
        val checkpoint = CheckpointInput(project, achievement, stoppedAt, problem, nextStep).validated().getOrElse { return DatabaseResult.Failure(it.message ?: "بيانات نقطة التوقف غير صالحة.") }
        return writeSafely { if (writableDatabase.update("checkpoints", ContentValues().apply { put("project", checkpoint.project); put("achievement", checkpoint.achievement); put("stopped_at", checkpoint.stoppedAt); put("problem", checkpoint.problem); put("next_step", checkpoint.nextStep) }, "id=?", arrayOf(id.toString())) == 1) Unit else throw MissingRecordException() }
    }

    /** Resuming only clears the active flag; the historical content stays intact. */
    fun resumeCheckpoint(id: Long): DatabaseResult<Unit> = writeSafely {
        if (writableDatabase.update("checkpoints", ContentValues().apply { put("active", 0) }, "id=? AND active=1", arrayOf(id.toString())) == 1) Unit else throw MissingRecordException()
    }

    fun deleteCheckpoint(id: Long): DatabaseResult<Unit> = deleteById("checkpoints", id)
    fun getSetting(key: String, fallback: String): String = querySafely(fallback) { readableDatabase.rawQuery("SELECT value FROM settings WHERE key=?", arrayOf(key)).use { if (it.moveToFirst()) it.getString(0) else fallback } }
    fun setSetting(key: String, value: String): DatabaseResult<Unit> = writeSafely { writableDatabase.insertWithOnConflict("settings", null, ContentValues().apply { put("key", key); put("value", value) }, SQLiteDatabase.CONFLICT_REPLACE); Unit }

    private fun deleteById(table: String, id: Long): DatabaseResult<Unit> = writeSafely { if (writableDatabase.delete(table, "id=?", arrayOf(id.toString())) == 1) Unit else throw MissingRecordException() }
    private fun <T> querySafely(fallback: T, block: () -> T): T = try { block() } catch (_: SQLiteException) { fallback }
    private fun <T> writeSafely(block: () -> T): DatabaseResult<T> = try { DatabaseResult.Success(block()) } catch (_: MissingRecordException) { DatabaseResult.Failure("العنصر لم يعد موجودًا.") } catch (_: SQLiteException) { DatabaseResult.Failure("تعذر حفظ التغييرات محليًا. حاول مرة أخرى.") }

    private class MissingRecordException : RuntimeException()

    companion object {
        const val DATABASE_NAME = "cedre_companion_native.db"
        const val DATABASE_VERSION = 2
        const val TASK_PENDING = "pending"
        const val TASK_IN_PROGRESS = "in_progress"
        const val TASK_DONE = "done"
        val TASK_STATUSES = setOf(TASK_PENDING, TASK_IN_PROGRESS, TASK_DONE)
    }
}
