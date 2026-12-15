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
val REMINDER_MINUTE_RANGE: IntRange = 0..59

data class ReminderTime(val hour: Int, val minute: Int = 0) : Comparable<ReminderTime> {
    init {
        require(hour in REMINDER_HOUR_RANGE) { "Reminder hour must be in 0..23: $hour" }
        require(minute in REMINDER_MINUTE_RANGE) { "Reminder minute must be in 0..59: $minute" }
    }

    fun toLocalTime(): java.time.LocalTime = java.time.LocalTime.of(hour, minute)

    override fun compareTo(other: ReminderTime): Int =
        compareValuesBy(this, other, { it.hour }, { it.minute })
}

val DEFAULT_REMINDER_TIME: ReminderTime = ReminderTime(8, 0)

val DEFAULT_REMINDER_TIMES: Set<ReminderTime> = setOf(DEFAULT_REMINDER_TIME)

val DEFAULT_PLAN_EPOCH_MONDAY: LocalDate = LocalDate.of(2026, 12, 7)

internal fun normalizeReminderTimes(times: Iterable<ReminderTime>): List<ReminderTime> =
    times.distinct().sorted()

data class AppSettings(
    val language: AppLanguage = AppLanguage.En,
    val trainingDays: Set<DayOfWeek> = DEFAULT_TRAINING_DAYS,
    val reminderTimes: Set<ReminderTime> = DEFAULT_REMINDER_TIMES,
    val intensityLevel: IntensityLevel = IntensityLevel.DEFAULT,
) {
    init {
        require(trainingDays.isNotEmpty()) { "At least one training day must be selected." }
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

internal fun encodeReminderTimes(times: Set<ReminderTime>): String =
    normalizeReminderTimes(times).joinToString(",") { "%02d:%02d".format(Locale.ROOT, it.hour, it.minute) }

internal fun parseReminderTimeToken(token: String): ReminderTime? {
    val trimmed = token.trim()
    if (trimmed.isEmpty()) return null
    val parts = trimmed.split(":")
    return when (parts.size) {
        1 -> {
            val hour = parts[0].toIntOrNull()?.takeIf { it in REMINDER_HOUR_RANGE } ?: return null
            ReminderTime(hour, 0)
        }
        2 -> {
            val hour = parts[0].toIntOrNull()?.takeIf { it in REMINDER_HOUR_RANGE } ?: return null
            val minute = parts[1].toIntOrNull()?.takeIf { it in REMINDER_MINUTE_RANGE } ?: return null
            ReminderTime(hour, minute)
        }
        else -> null
    }
}

internal fun decodeReminderTimes(raw: String?): Set<ReminderTime> {
    if (raw == null) return DEFAULT_REMINDER_TIMES
    if (raw.isBlank()) return emptySet()
    val parsed = normalizeReminderTimes(
        raw.split(",").mapNotNull(::parseReminderTimeToken),
    ).toSet()
    return parsed.ifEmpty { DEFAULT_REMINDER_TIMES }
}

internal fun encodeIntensityLevel(level: IntensityLevel): String = level.number.toString()

internal fun decodeIntensityLevel(raw: String?): IntensityLevel {
    val number = raw?.trim()?.toIntOrNull() ?: return IntensityLevel.DEFAULT
    return IntensityLevel.fromNumber(number) ?: IntensityLevel.DEFAULT
}

private const val SETTINGS_PREFS_NAME = "app_settings"
private const val KEY_LANGUAGE = "language"
private const val KEY_TRAINING_DAYS = "training_days"
private const val KEY_REMINDER_HOURS = "reminder_hours"
private const val KEY_REMINDER_TIMES = "reminder_times"
private const val KEY_INTENSITY_LEVEL = "intensity_level"

internal class SharedPrefsSettingsStore(context: Context) : SettingsStore {
    private val prefs =
        context.applicationContext.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): AppSettings {
        val language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null))
        val trainingDays = decodeTrainingDays(prefs.getString(KEY_TRAINING_DAYS, null))
        val reminderTimesRaw = when {
            prefs.contains(KEY_REMINDER_TIMES) -> prefs.getString(KEY_REMINDER_TIMES, "")
            prefs.contains(KEY_REMINDER_HOURS) -> prefs.getString(KEY_REMINDER_HOURS, "")
            else -> null
        }
        val reminderTimes = decodeReminderTimes(reminderTimesRaw)
        val intensityLevel = decodeIntensityLevel(prefs.getString(KEY_INTENSITY_LEVEL, null))
        return AppSettings(
            language = language,
            trainingDays = trainingDays,
            reminderTimes = reminderTimes,
            intensityLevel = intensityLevel,
        )
    }

    override fun save(settings: AppSettings) {
        prefs.edit {
            putString(KEY_LANGUAGE, settings.language.code)
            putString(KEY_TRAINING_DAYS, encodeTrainingDays(settings.trainingDays))
            putString(KEY_REMINDER_TIMES, encodeReminderTimes(settings.reminderTimes))
            putString(KEY_INTENSITY_LEVEL, encodeIntensityLevel(settings.intensityLevel))
            remove(KEY_REMINDER_HOURS)
        }
    }
}
