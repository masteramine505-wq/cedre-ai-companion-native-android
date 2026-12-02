package com.cedre.companion.nativeapp

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

/** Only these user tables are exported. No credentials, settings or reminder state. */
internal object BackupData {
    private val tables = linkedMapOf(
        "tasks" to listOf("id", "title", "project", "category", "priority", "minutes", "status", "day", "created_at"),
        "ideas" to listOf("id", "title", "details", "project", "tier", "created_at"),
        "checkpoints" to listOf("id", "project", "achievement", "stopped_at", "problem", "next_step", "active", "created_at"),
    )
    private const val MAX_ROWS = 20_000

    fun snapshot(db: SQLiteDatabase): ByteArray {
        db.beginTransaction()
        try {
            val root = JSONObject().put("version", 1)
            var encodedBytes = 128
            for ((table, cols) in tables) {
                val rows = JSONArray()
                db.query(table, cols.toTypedArray(), null, null, null, null, "id ASC").use { c ->
                    while (c.moveToNext()) {
                        require(rows.length() < MAX_ROWS)
                        val row = JSONObject()
                        cols.forEachIndexed { i, col ->
                            row.put(col, if (col in setOf("id", "minutes", "active")) c.getLong(i) else c.getString(i))
                        }
                        encodedBytes += row.toString().toByteArray(Charsets.UTF_8).size + 1
                        require(encodedBytes <= BackupCrypto.MAX_PLAINTEXT)
                        rows.put(row)
                    }
                }
                root.put(table, rows)
            }
            return root.toString().toByteArray(Charsets.UTF_8).also { require(it.size <= BackupCrypto.MAX_PLAINTEXT) }
        } finally { db.endTransaction() }
    }

    /** Restore only into an empty workspace, as a single atomic transaction. */
    fun restore(db: SQLiteDatabase, payload: ByteArray) {
        val root = JSONObject(payload.toString(Charsets.UTF_8))
        require(root.getInt("version") == 1 && root.keys().asSequence().toSet() == tables.keys + "version")
        val validated = tables.mapValues { (table, cols) ->
            val rows = root.getJSONArray(table)
            require(rows.length() <= MAX_ROWS)
            val ids = HashSet<Long>()
            var activeCount = 0
            List(rows.length()) { i ->
                val row = rows.getJSONObject(i)
                require(row.keys().asSequence().toSet() == cols.toSet())
                fun str(k: String): String = (row.get(k) as? String ?: error("Invalid text")).also { require(it.length <= 4_000) }
                fun num(k: String): Long = when (val v = row.get(k)) { is Int -> v.toLong(); is Long -> v; else -> error("Invalid integer") }
                val id = num("id"); require(id in 1L..(Long.MAX_VALUE - 1) && ids.add(id))
                LocalDateTime.parse(str("created_at"))
                when (table) {
                    "tasks" -> {
                        val minutes = num("minutes"); require(minutes in 1..1440)
                        val input = TaskInput(str("title"), str("project"), str("category"), str("priority"), minutes.toInt())
                        require(input.validated().getOrThrow() == input)
                        require(str("status") in CompanionDatabase.TASK_STATUSES)
                        LocalDate.parse(str("day"))
                    }
                    "ideas" -> {
                        val input = IdeaInput(str("title"), str("details"), str("project"), str("tier"))
                        require(input.validated().getOrThrow() == input)
                    }
                    "checkpoints" -> {
                        val input = CheckpointInput(str("project"), str("achievement"), str("stopped_at"), str("problem"), str("next_step"))
                        require(input.validated().getOrThrow() == input)
                        val active = num("active"); require(active in 0..1); if (active == 1L) require(++activeCount <= 1)
                    }
                }
                ContentValues().apply { cols.forEach { col -> if (col in setOf("id", "minutes", "active")) put(col, num(col)) else put(col, str(col)) } }
            }
        }
        db.beginTransaction()
        try {
            for (table in tables.keys) {
                db.rawQuery("SELECT 1 FROM $table LIMIT 1", null).use { require(!it.moveToFirst()) { "Restore requires empty workspace" } }
            }
            validated.forEach { (table, rows) -> rows.forEach { db.insertOrThrow(table, null, it) } }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}
