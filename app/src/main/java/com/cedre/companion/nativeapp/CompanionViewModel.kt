package com.cedre.companion.nativeapp

import android.app.Application
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CompanionUiState(
    val tasks: List<WorkTask> = emptyList(),
    val ideas: List<Idea> = emptyList(),
    val checkpoints: List<Checkpoint> = emptyList(),
    val workEnd: String = "15:30",
    val remindBefore: String = "15",
    val message: String? = null,
)

/** Keeps UI state across activity recreation and isolates local persistence from composables. */
class CompanionViewModel(application: Application) : AndroidViewModel(application) {
    private val database = CompanionDatabase(application)
    var state by mutableStateOf(CompanionUiState())
        private set

    init { refresh() }

    fun refresh(message: String? = state.message) = viewModelScope.launch {
        val snapshot = withContext(Dispatchers.IO) {
            CompanionUiState(
                tasks = database.tasks(), ideas = database.ideas(), checkpoints = database.checkpoints(),
                workEnd = database.getSetting("work_end", "15:30"),
                remindBefore = database.getSetting("remind_before", "15"), message = message,
            )
        }
        state = snapshot
    }

    fun dismissMessage() { state = state.copy(message = null) }
    fun addTask(title: String, project: String, category: String, priority: String, minutes: Int) = write { database.addTask(title, project, category, priority, minutes) }
    fun updateTask(id: Long, title: String, project: String, category: String, priority: String, minutes: Int) = write { database.updateTask(id, title, project, category, priority, minutes) }
    fun setTaskStatus(id: Long, status: String) = write { database.taskStatus(id, status) }
    fun deleteTask(id: Long) = write { database.deleteTask(id) }
    fun carryIncomplete() = write { database.carryIncomplete() }
    fun addIdea(title: String, details: String, project: String, tier: String) = write { database.addIdea(title, details, project, tier) }
    fun updateIdea(id: Long, title: String, details: String, project: String, tier: String) = write { database.updateIdea(id, title, details, project, tier) }
    fun deleteIdea(id: Long) = write { database.deleteIdea(id) }
    fun addCheckpoint(project: String, achievement: String, stoppedAt: String, problem: String, nextStep: String) = write { database.addCheckpoint(project, achievement, stoppedAt, problem, nextStep) }
    fun updateCheckpoint(id: Long, project: String, achievement: String, stoppedAt: String, problem: String, nextStep: String) = write { database.updateCheckpoint(id, project, achievement, stoppedAt, problem, nextStep) }
    fun resumeCheckpoint(id: Long) = write { database.resumeCheckpoint(id) }
    fun deleteCheckpoint(id: Long) = write { database.deleteCheckpoint(id) }

    fun saveSchedule(schedule: WorkSchedule, onResult: (ReminderScheduleResult) -> Unit) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            database.setSetting("work_end", schedule.serializedTime)
            database.setSetting("remind_before", schedule.beforeMinutes.toString())
            val schedulerResult = ReminderScheduler.schedule(getApplication(), schedule)
            database.setSetting("reminders_enabled", (schedulerResult is ReminderScheduleResult.Scheduled).toString())
            schedulerResult
        }
        refresh(if (result is ReminderScheduleResult.Scheduled) "تم حفظ الموعد وتفعيل التذكيرات المحلية." else "تم حفظ الموعد، لكن Android يحتاج إذن الإشعارات.")
        onResult(result)
    }

    fun enableRemindersAfterPermission(schedule: WorkSchedule) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            val schedulerResult = ReminderScheduler.schedule(getApplication(), schedule)
            database.setSetting("reminders_enabled", (schedulerResult is ReminderScheduleResult.Scheduled).toString())
            schedulerResult
        }
        refresh(if (result is ReminderScheduleResult.Scheduled) "تم تفعيل التذكيرات المحلية." else "تعذر تفعيل الإشعارات من Android.")
    }

    fun notificationPermissionDenied() = viewModelScope.launch {
        withContext(Dispatchers.IO) { database.setSetting("reminders_enabled", "false") }
        refresh("تم حفظ الموعد، لكن الإشعارات غير مفعّلة. يمكنك السماح بها لاحقًا من إعدادات Android.")
    }

    var backupBusy by mutableStateOf(false)
        private set

    fun transferBackup(uri: Uri, password: CharArray, restore: Boolean) {
        if (backupBusy) { password.fill('\u0000'); return }
        backupBusy = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    if (restore) {
                        val encrypted = resolver.openInputStream(uri)?.use { stream ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = stream.read(buffer)
                                if (count < 0) break
                                require(output.size() + count <= BackupCrypto.MAX_FILE)
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("Unreadable backup")
                        val raw = BackupCrypto.decrypt(encrypted, password)
                        try { BackupData.restore(database.writableDatabase, raw) } finally { raw.fill(0) }
                    } else {
                        val raw = BackupData.snapshot(database.readableDatabase)
                        val encrypted = try { BackupCrypto.encrypt(raw, password) } finally { raw.fill(0) }
                        resolver.openOutputStream(uri, "wt")?.use { it.write(encrypted); it.flush() } ?: error("Unwritable backup")
                    }
                }
                refresh(if (restore) "تمت استعادة البيانات بنجاح." else "تم حفظ النسخة الاحتياطية المشفرة.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                refresh(if (restore) "تعذرت الاستعادة. تحقق من كلمة المرور وسلامة الملف وأن مساحة العمل فارغة." else "تعذر إتمام التصدير. تحقق من المساحة وموقع الحفظ.")
            } finally {
                password.fill('\u0000')
                backupBusy = false
            }
        }
    }

    private fun write(operation: () -> DatabaseResult<*>) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) { operation() }
        refresh((result as? DatabaseResult.Failure)?.reason ?: "تم الحفظ محليًا.")
    }
}
