package com.cedre.companion.nativeapp

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupDataTest {
    @Test fun roundTripPreservesRowsAndRejectsOverwrite() {
        val schema = CompanionDatabase(ApplicationProvider.getApplicationContext())
        SQLiteDatabase.create(null).use { source ->
            schema.onCreate(source)
            source.execSQL("INSERT INTO tasks VALUES (42,'مهمة','CÈDRE','برمجة','normal',30,'done','2026-12-02','2026-12-01T12:00')")
            source.execSQL("INSERT INTO ideas VALUES (12,'فكرة','تفاصيل','','P1','2026-12-01T12:00')")
            source.execSQL("INSERT INTO checkpoints VALUES (7,'مشروع','إنجاز','ملف','','خطوة',1,'2026-12-01T12:00')")
            source.execSQL("INSERT INTO settings VALUES ('reminders_enabled','true')")
            val raw = BackupData.snapshot(source)
            SQLiteDatabase.create(null).use { restored ->
                schema.onCreate(restored)
                BackupData.restore(restored, raw)
                assertArrayEquals(raw, BackupData.snapshot(restored))
                restored.rawQuery("SELECT count(*) FROM settings", null).use { assertTrue(it.moveToFirst()); assertEquals(0, it.getInt(0)) }
                assertTrue(runCatching { BackupData.restore(restored, raw) }.isFailure)
                assertArrayEquals(raw, BackupData.snapshot(restored))
            }
        }
        schema.close()
    }
}
