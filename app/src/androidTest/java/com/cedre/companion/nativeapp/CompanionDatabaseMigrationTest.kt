package com.cedre.companion.nativeapp

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CompanionDatabaseMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before fun before() { context.deleteDatabase(CompanionDatabase.DATABASE_NAME) }
    @After fun after() { context.deleteDatabase(CompanionDatabase.DATABASE_NAME) }

    @Test fun migrates_v1_without_losing_tasks_and_normalizes_active_checkpoint() {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(CompanionDatabase.DATABASE_NAME), null).use { legacy ->
            legacy.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,project TEXT NOT NULL DEFAULT '',category TEXT NOT NULL,priority TEXT NOT NULL,minutes INTEGER NOT NULL,status TEXT NOT NULL,day TEXT NOT NULL,created_at TEXT NOT NULL)")
            legacy.execSQL("CREATE TABLE ideas(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,details TEXT NOT NULL DEFAULT '',project TEXT NOT NULL DEFAULT '',tier TEXT NOT NULL,created_at TEXT NOT NULL)")
            legacy.execSQL("CREATE TABLE checkpoints(id INTEGER PRIMARY KEY AUTOINCREMENT,project TEXT NOT NULL,achievement TEXT NOT NULL,stopped_at TEXT NOT NULL,problem TEXT NOT NULL,next_step TEXT NOT NULL,active INTEGER NOT NULL,created_at TEXT NOT NULL)")
            legacy.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)")
            legacy.insertOrThrow("tasks", null, ContentValues().apply { put("title", "سجل محفوظ"); put("project", "CÈDRE"); put("category", "برمجة"); put("priority", "important"); put("minutes", 30); put("status", "pending"); put("day", "2026-12-02"); put("created_at", "2026-12-02T10:00") })
            repeat(2) { legacy.insertOrThrow("checkpoints", null, ContentValues().apply { put("project", "مشروع"); put("achievement", "إنجاز"); put("stopped_at", "ملف"); put("problem", "لا شيء"); put("next_step", "اختبار"); put("active", 1); put("created_at", "2026-12-02T10:00") }) }
            legacy.version = 1
        }

        val database = CompanionDatabase(context)
        assertEquals(2, database.writableDatabase.version)
        assertEquals("سجل محفوظ", database.tasks("2026-12-02").single().title)
        val checkpoints = database.checkpoints()
        assertEquals(2, checkpoints.size)
        assertEquals(1, checkpoints.count { it.active })
        assertTrue(database.carryIncomplete(java.time.LocalDate.parse("2026-12-02")) is DatabaseResult.Success)
        assertFalse(database.tasks("2026-12-02").any())
    }
}
