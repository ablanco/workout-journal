package com.ablanco.workoutjournal

import android.content.Context
import androidx.core.content.edit
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

enum class AppLanguage(val code: String, val displayName: String) {
    En("en", "English"),
    Es("es", "Español");

    val locale: Locale
        get() = when (this) {
            En -> Locale.ENGLISH
            Es -> Locale.forLanguageTag("es")
        }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: En
    }
}

val DEFAULT_TRAINING_DAYS: Set<DayOfWeek> = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.FRIDAY,
)

val REMINDER_HOUR_RANGE: IntRange = 0..23

val DEFAULT_REMINDER_HOURS: Set<Int> = setOf(8)

val DEFAULT_PLAN_EPOCH_MONDAY: LocalDate = LocalDate.of(2026, 12, 7)

internal fun normalizeReminderHours(hours: Iterable<Int>): List<Int> =
    hours.filter { it in REMINDER_HOUR_RANGE }.distinct().sorted()

data class AppSettings(
    val language: AppLanguage = AppLanguage.En,
    val trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    val reminderHours: Set<Int> = DEFAULT_REMINDER_HOURS,
) {
    init {
        require(trainingDays.isNotEmpty()) { "At least one training day must be selected." }
        require(reminderHours.all { it in REMINDER_HOUR_RANGE }) { "Reminder hours must be in 0..23." }
    }
}

interface SettingsStore {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

class InMemorySettingsStore(initial: AppSettings = AppSettings()) : SettingsStore {
    private var current: AppSettings = initial

    override fun load(): AppSettings = current

    override fun save(settings: AppSettings) {
        current = settings
    }
}

internal fun encodeTrainingDays(days: Set<DayOfWeek>): String =
    days.sorted().joinToString(",") { it.name }

internal fun decodeTrainingDays(raw: String?): Set<DayOfWeek> {
    if (raw.isNullOrBlank()) return DEFAULT_TRAINING_DAYS
    val parsed = raw
        .split(",")
        .mapNotNull { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) null else runCatching { DayOfWeek.valueOf(trimmed) }.getOrNull()
        }
        .toSet()
    return parsed.ifEmpty { DEFAULT_TRAINING_DAYS }
}

internal fun encodeReminderHours(hours: Set<Int>): String =
    normalizeReminderHours(hours).joinToString(",")

internal fun decodeReminderHours(raw: String?): Set<Int> {
    if (raw == null) return DEFAULT_REMINDER_HOURS
    if (raw.isBlank()) return emptySet()
    val parsed = normalizeReminderHours(
        raw.split(",").mapNotNull { token -> token.trim().toIntOrNull() },
    ).toSet()
    return parsed.ifEmpty { DEFAULT_REMINDER_HOURS }
}

private const val SETTINGS_PREFS_NAME = "app_settings"
private const val KEY_LANGUAGE = "language"
private const val KEY_TRAINING_DAYS = "training_days"
private const val KEY_REMINDER_HOURS = "reminder_hours"

internal class SharedPrefsSettingsStore(context: Context) : SettingsStore {
    private val prefs =
        context.applicationContext.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): AppSettings {
        val language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null))
        val trainingDays = decodeTrainingDays(prefs.getString(KEY_TRAINING_DAYS, null))
        val reminderHoursRaw = if (prefs.contains(KEY_REMINDER_HOURS)) {
            prefs.getString(KEY_REMINDER_HOURS, "")
        } else {
            null
        }
        val reminderHours = decodeReminderHours(reminderHoursRaw)
        return AppSettings(
            language = language,
            trainingDays = trainingDays,
            reminderHours = reminderHours,
        )
    }

    override fun save(settings: AppSettings) {
        prefs.edit {
            putString(KEY_LANGUAGE, settings.language.code)
            putString(KEY_TRAINING_DAYS, encodeTrainingDays(settings.trainingDays))
            putString(KEY_REMINDER_HOURS, encodeReminderHours(settings.reminderHours))
        }
    }
}
