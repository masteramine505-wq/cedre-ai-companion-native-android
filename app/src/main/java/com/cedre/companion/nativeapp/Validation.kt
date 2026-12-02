package com.cedre.companion.nativeapp

private const val MAX_TITLE_LENGTH = 200
private const val MAX_TEXT_LENGTH = 4_000

data class TaskInput(val title: String, val project: String, val category: String, val priority: String, val minutes: Int) {
    fun validated(): Result<TaskInput> = validateText(title, "عنوان المهمة", true).mapCatching {
        val normalized = copy(title = title.trim(), project = project.trim(), category = category.trim(), priority = priority.trim())
        require(normalized.category in TASK_CATEGORIES) { "تصنيف المهمة غير صالح." }; require(normalized.priority in TASK_PRIORITIES) { "أولوية المهمة غير صالحة." }; require(normalized.minutes in 1..1_440) { "المدة يجب أن تكون بين دقيقة واحدة و24 ساعة." }; require(normalized.project.length <= MAX_TITLE_LENGTH) { "اسم المشروع طويل جدًا." }; normalized
    }
}
data class IdeaInput(val title: String, val details: String, val project: String, val tier: String) {
    fun validated(): Result<IdeaInput> = validateText(title, "عنوان الفكرة", true).mapCatching {
        val normalized = copy(title = title.trim(), details = details.trim(), project = project.trim(), tier = tier.trim())
        require(normalized.tier in IDEA_TIERS) { "تصنيف الفكرة غير صالح." }; require(normalized.details.length <= MAX_TEXT_LENGTH) { "تفاصيل الفكرة طويلة جدًا." }; require(normalized.project.length <= MAX_TITLE_LENGTH) { "اسم المشروع طويل جدًا." }; normalized
    }
}
data class CheckpointInput(val project: String, val achievement: String, val stoppedAt: String, val problem: String, val nextStep: String) {
    fun validated(): Result<CheckpointInput> = validateText(project, "اسم المشروع", true).mapCatching {
        val normalized = copy(project = project.trim(), achievement = achievement.trim(), stoppedAt = stoppedAt.trim(), problem = problem.trim(), nextStep = nextStep.trim())
        require(normalized.nextStep.isNotBlank()) { "أدخل أول خطوة عند العودة." }; require(listOf(normalized.achievement, normalized.stoppedAt, normalized.problem, normalized.nextStep).all { it.length <= MAX_TEXT_LENGTH }) { "أحد الحقول طويل جدًا." }; normalized
    }
}
data class WorkSchedule(val hour: Int, val minute: Int, val beforeMinutes: Int) {
    val serializedTime: String get() = "%02d:%02d".format(hour, minute)
    companion object { fun parse(time: String, before: String): Result<WorkSchedule> = runCatching { val parts = time.trim().split(":"); require(parts.size == 2) { "وقت نهاية الدوام يجب أن يكون بصيغة HH:mm." }; val hour = parts[0].toInt(); val minute = parts[1].toInt(); val reminder = before.trim().toInt(); require(hour in 0..23 && minute in 0..59) { "وقت نهاية الدوام غير صالح." }; require(reminder in 0..120) { "التذكير يجب أن يكون بين 0 و120 دقيقة." }; WorkSchedule(hour, minute, reminder) } }
}
object GitHubUsername { private val pattern = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?$"); fun isValid(value: String): Boolean = pattern.matches(value.trim()) }
val TASK_CATEGORIES = setOf("برمجة", "بحث", "إدارة", "تعلم", "مراسلات", "شخصية")
val TASK_PRIORITIES = setOf("urgent", "important", "normal")
val IDEA_TIERS = setOf("P0", "P1", "P2", "Archive")
private fun validateText(value: String, label: String, required: Boolean): Result<Unit> = runCatching { val normalized = value.trim(); require(!required || normalized.isNotBlank()) { "$label مطلوب." }; require(normalized.length <= MAX_TITLE_LENGTH) { "$label طويل جدًا." } }
