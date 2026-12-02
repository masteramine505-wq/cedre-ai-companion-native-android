package com.cedre.companion.nativeapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {
    @Test fun task_accepts_valid_input() {
        assertTrue(TaskInput("مراجعة الدرس", "CÈDRE", "برمجة", "important", 45).validated().isSuccess)
    }

    @Test fun task_rejects_invalid_category_priority_and_duration() {
        assertTrue(TaskInput("مهمة", "", "غير معروف", "normal", 30).validated().isFailure)
        assertTrue(TaskInput("مهمة", "", "برمجة", "critical", 30).validated().isFailure)
        assertTrue(TaskInput("مهمة", "", "برمجة", "normal", 0).validated().isFailure)
        assertTrue(TaskInput("مهمة", "", "برمجة", "normal", 1_441).validated().isFailure)
    }

    @Test fun idea_rejects_unknown_tier() {
        assertTrue(IdeaInput("فكرة", "", "", "P9").validated().isFailure)
        assertTrue(IdeaInput("فكرة", "", "", "P1").validated().isSuccess)
    }

    @Test fun checkpoint_requires_project_and_next_step() {
        assertTrue(CheckpointInput("", "", "", "", "الخطوة").validated().isFailure)
        assertTrue(CheckpointInput("مشروع", "", "", "", "").validated().isFailure)
        assertTrue(CheckpointInput("مشروع", "إنجاز", "ملف Data.kt", "لا شيء", "تشغيل الاختبارات").validated().isSuccess)
    }

    @Test fun schedule_parses_only_valid_time_and_interval() {
        assertTrue(WorkSchedule.parse("15:30", "15").isSuccess)
        assertTrue(WorkSchedule.parse("25:30", "15").isFailure)
        assertTrue(WorkSchedule.parse("15:60", "15").isFailure)
        assertTrue(WorkSchedule.parse("15:30", "121").isFailure)
    }

    @Test fun github_username_rejects_url_and_whitespace_injection() {
        assertTrue(GitHubUsername.isValid("masteramine505-wq"))
        assertFalse(GitHubUsername.isValid("https://example.com"))
        assertFalse(GitHubUsername.isValid("owner/repository"))
        assertFalse(GitHubUsername.isValid("name with spaces"))
    }

    @Test fun task_status_contract_is_closed() {
        assertTrue("pending" in CompanionDatabase.TASK_STATUSES)
        assertTrue("in_progress" in CompanionDatabase.TASK_STATUSES)
        assertTrue("done" in CompanionDatabase.TASK_STATUSES)
        assertFalse("deleted" in CompanionDatabase.TASK_STATUSES)
    }
}
