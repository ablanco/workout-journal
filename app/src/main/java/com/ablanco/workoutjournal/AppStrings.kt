package com.ablanco.workoutjournal

import androidx.compose.runtime.compositionLocalOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AppStrings(
    val language: AppLanguage,
    val appName: String,
    val navWeeklyPlan: String,
    val navHistory: String,
    val navSettings: String,
    val backWorkout: String,
    val errorSaveTitle: String,
    val errorOpenTitle: String,
    val errorStorageBody: String,
    val close: String,
    val retry: String,
    val thisWeekSection: String,
    val todayBadge: String,
    val statusRest: String,
    val statusPending: String,
    val statusInProgress: String,
    val statusComplete: String,
    val statusPartial: String,
    val restDay: String,
    val restAndRecovery: String,
    val nextWorkout: String,
    val hideRoutineDetails: String,
    val showRoutineDetails: String,
    val expanded: String,
    val collapsed: String,
    val resumeWorkout: String,
    val continueWorkout: String,
    val repeatWorkout: String,
    val startWorkout: String,
    val finishInProgressFirst: String,
    val openExerciseGuide: String,
    val workoutSummary: String,
    val exerciseGuide: String,
    val saveWorkout: String,
    val savePartialWorkout: String,
    val startSet: String,
    val finishSet: String,
    val endWorkoutEarly: String,
    val loggedSets: String,
    val savePartialDialogTitle: String,
    val keepGoing: String,
    val totalTime: String,
    val actualRepetitions: String,
    val decreaseRepetitions: String,
    val repetitions: String,
    val increaseRepetitions: String,
    val confirmSkippedSet: String,
    val confirmReps: String,
    val skipSetZeroReps: String,
    val noSavedWorkoutsTitle: String,
    val noSavedWorkoutsBody: String,
    val noSetsRecorded: String,
    val startingPosition: String,
    val movement: String,
    val formCues: String,
    val techniqueVideo: String,
    val watchOnYoutube: String,
    val videoErrorTitle: String,
    val videoErrorBody: String,
    val reminderChannelName: String,
    val reminderChannelDescription: String,
    val reminderTodayMarker: String,
    val settingsTitle: String,
    val settingsLanguageTitle: String,
    val settingsLanguageSubtitle: String,
    val settingsTrainingDaysTitle: String,
    val settingsTrainingDaysHint: String,
    val settingsMinOneDayHint: String,
    val settingsRemindersTitle: String,
    val settingsRemindersSubtitle: String,
    val settingsRemindersOff: String,
    val settingsClearAllHours: String,
    val settingsRemindersOffHint: String,
    val settingsPermissionDeniedTitle: String,
    val settingsPermissionDeniedBody: String,
    val settingsEnableNotifications: String,
) {
    fun weekOfCycle(weekNumber: Int, totalWeeks: Int): String = when (language) {
        AppLanguage.En -> "Week $weekNumber of $totalWeeks"
        AppLanguage.Es -> "Semana $weekNumber de $totalWeeks"
    }

    fun weeklyProgressLabel(completed: Int, total: Int): String = when (language) {
        AppLanguage.En -> when {
            total == 1 && completed == 1 -> "1 routine complete"
            total == 1 -> "$completed of 1 routine complete"
            total > 0 && completed == total -> "All $total routines complete"
            else -> "$completed of $total routines complete"
        }
        AppLanguage.Es -> when {
            total == 1 && completed == 1 -> "1 rutina completada"
            total == 1 -> "$completed de 1 rutina completada"
            total > 0 && completed == total -> "Las $total rutinas completadas"
            else -> "$completed de $total rutinas completadas"
        }
    }

    fun todaySection(day: String): String = when (language) {
        AppLanguage.En -> "Today · $day"
        AppLanguage.Es -> "Hoy · $day"
    }

    fun noWorkoutScheduled(day: String): String = when (language) {
        AppLanguage.En -> "No workout scheduled for $day."
        AppLanguage.Es -> "No hay entrenamiento programado para el ${day.lowercase(language.locale)}."
    }

    fun routineStats(exercises: Int, sets: Int): String = when (language) {
        AppLanguage.En -> "$exercises exercises  ·  $sets sets"
        AppLanguage.Es -> "$exercises ejercicios  ·  $sets series"
    }

    fun scheduledRoutineStats(exercises: Int, sets: Int, day: String): String = when (language) {
        AppLanguage.En -> "$exercises exercises  ·  $sets sets  ·  Scheduled for $day"
        AppLanguage.Es -> "$exercises ejercicios  ·  $sets series  ·  Programada para el ${day.lowercase(language.locale)}"
    }

    fun setsPerformed(performed: Int, total: Int): String = when (language) {
        AppLanguage.En -> "$performed of $total sets performed"
        AppLanguage.Es -> "$performed de $total series completadas"
    }

    fun finishPreviousWeekHint(week: String): String = when (language) {
        AppLanguage.En -> "Finish your workout from $week to start this week’s routines."
        AppLanguage.Es -> "Termina tu entrenamiento de $week para empezar las rutinas de esta semana."
    }

    fun resumeRoutine(name: String): String = when (language) {
        AppLanguage.En -> "Resume $name"
        AppLanguage.Es -> "Reanudar $name"
    }

    fun continueRoutine(name: String): String = when (language) {
        AppLanguage.En -> "Continue $name"
        AppLanguage.Es -> "Continuar $name"
    }

    fun repeatRoutine(name: String): String = when (language) {
        AppLanguage.En -> "Repeat $name"
        AppLanguage.Es -> "Repetir $name"
    }

    fun startRoutine(name: String): String = when (language) {
        AppLanguage.En -> "Start $name"
        AppLanguage.Es -> "Iniciar $name"
    }

    fun setsCount(sets: Int): String = when (language) {
        AppLanguage.En -> if (sets == 1) "1 set" else "$sets sets"
        AppLanguage.Es -> if (sets == 1) "1 serie" else "$sets series"
    }

    fun repsCount(reps: Long): String = "$reps reps"

    fun summaryStats(performed: Int, total: Int, reps: Long): String = when (language) {
        AppLanguage.En -> "$performed of $total sets performed  ·  $reps reps"
        AppLanguage.Es -> "$performed de $total series completadas  ·  $reps reps"
    }

    fun setPrescription(number: Int, total: Int, target: Int): String = when (language) {
        AppLanguage.En -> "Set $number of $total  ·  Target $target reps"
        AppLanguage.Es -> "Serie $number de $total  ·  Objetivo $target reps"
    }

    fun savePartialDialogBody(performed: Int, total: Int): String = when (language) {
        AppLanguage.En -> "You performed $performed of $total sets. This workout won’t count toward the weekly plan."
        AppLanguage.Es -> "Has completado $performed de $total series. Este entrenamiento no contará para el plan semanal."
    }

    fun workoutElapsed(clock: String): String = when (language) {
        AppLanguage.En -> "Workout  ·  $clock"
        AppLanguage.Es -> "Entrenamiento  ·  $clock"
    }

    fun planWeek(week: String): String = "Plan  ·  $week"

    fun setSkipped(number: Int): String = when (language) {
        AppLanguage.En -> "Set $number  ·  Skipped"
        AppLanguage.Es -> "Serie $number  ·  Omitida"
    }

    fun setReps(number: Int, reps: Int): String = when (language) {
        AppLanguage.En -> "Set $number  ·  $reps reps"
        AppLanguage.Es -> "Serie $number  ·  $reps reps"
    }

    fun opensExternally(channel: String): String = when (language) {
        AppLanguage.En -> "$channel  ·  Opens externally"
        AppLanguage.Es -> "$channel  ·  Se abre externamente"
    }

    fun reminderTitle(pendingCount: Int): String = when (language) {
        AppLanguage.En -> if (pendingCount == 1) {
            "1 routine pending this week"
        } else {
            "$pendingCount routines pending this week"
        }
        AppLanguage.Es -> if (pendingCount == 1) {
            "1 rutina pendiente esta semana"
        } else {
            "$pendingCount rutinas pendientes esta semana"
        }
    }

    fun settingsCycleSummary(daysPerWeek: Int, totalWeeks: Int): String = when (language) {
        AppLanguage.En -> {
            val daysText = if (daysPerWeek == 1) "1 day/week" else "$daysPerWeek days/week"
            val cycleText = if (totalWeeks == 1) "1-week cycle" else "$totalWeeks-week cycle"
            "$daysText  ·  $cycleText"
        }
        AppLanguage.Es -> {
            val daysText = if (daysPerWeek == 1) "1 día/semana" else "$daysPerWeek días/semana"
            val cycleText = if (totalWeeks == 1) "ciclo de 1 semana" else "ciclo de $totalWeeks semanas"
            "$daysText  ·  $cycleText"
        }
    }

    fun settingsRemindersCount(count: Int): String = when (language) {
        AppLanguage.En -> if (count == 1) "1 hour" else "$count hours"
        AppLanguage.Es -> if (count == 1) "1 hora" else "$count horas"
    }
}

private val EnglishStrings = AppStrings(
    language = AppLanguage.En,
    appName = "Workout Journal",
    navWeeklyPlan = "Weekly plan",
    navHistory = "History",
    navSettings = "Settings",
    backWorkout = "Workout",
    errorSaveTitle = "Couldn’t save changes",
    errorOpenTitle = "Couldn’t open journal",
    errorStorageBody = "Check your device storage and try again.",
    close = "Close",
    retry = "Retry",
    thisWeekSection = "This week",
    todayBadge = "Today",
    statusRest = "Rest",
    statusPending = "Pending",
    statusInProgress = "In progress",
    statusComplete = "Complete",
    statusPartial = "Partial",
    restDay = "Rest day",
    restAndRecovery = "Rest & recovery",
    nextWorkout = "Next workout",
    hideRoutineDetails = "Hide routine details",
    showRoutineDetails = "Show routine details",
    expanded = "Expanded",
    collapsed = "Collapsed",
    resumeWorkout = "Resume workout",
    continueWorkout = "Continue workout",
    repeatWorkout = "Repeat workout",
    startWorkout = "Start workout",
    finishInProgressFirst = "Finish your in-progress workout first.",
    openExerciseGuide = "Open exercise guide",
    workoutSummary = "Workout summary",
    exerciseGuide = "Exercise guide",
    saveWorkout = "Save workout",
    savePartialWorkout = "Save partial workout",
    startSet = "Start set",
    finishSet = "Finish set",
    endWorkoutEarly = "End workout early",
    loggedSets = "Logged sets",
    savePartialDialogTitle = "Save a partial workout?",
    keepGoing = "Keep going",
    totalTime = "Total time",
    actualRepetitions = "Actual repetitions",
    decreaseRepetitions = "Decrease repetitions",
    repetitions = "Repetitions",
    increaseRepetitions = "Increase repetitions",
    confirmSkippedSet = "Confirm skipped set",
    confirmReps = "Confirm reps",
    skipSetZeroReps = "Skip set (0 reps)",
    noSavedWorkoutsTitle = "No saved workouts yet",
    noSavedWorkoutsBody = "Save a workout to review your sets and times here.",
    noSetsRecorded = "No sets recorded",
    startingPosition = "Starting position",
    movement = "Movement",
    formCues = "Form cues",
    techniqueVideo = "Technique video",
    watchOnYoutube = "Watch on YouTube",
    videoErrorTitle = "Couldn’t open video",
    videoErrorBody = "No YouTube app or browser is available on this device. You can still follow the offline guide above.",
    reminderChannelName = "Workout reminders",
    reminderChannelDescription = "Reminders at your chosen hours when routines are still pending for this week’s plan.",
    reminderTodayMarker = "Today",
    settingsTitle = "Settings",
    settingsLanguageTitle = "Language",
    settingsLanguageSubtitle = "Applies immediately to screens, offline guides, and reminders.",
    settingsTrainingDaysTitle = "Training days",
    settingsTrainingDaysHint = "Choose 1 to 7 days. Consecutive training days rotate full body, upper body, and lower body & core.",
    settingsMinOneDayHint = "Keep at least one training day selected.",
    settingsRemindersTitle = "Reminder hours",
    settingsRemindersSubtitle = "Choose whole hours in local time to be reminded when routines are still pending this week.",
    settingsRemindersOff = "Off",
    settingsClearAllHours = "Clear all",
    settingsRemindersOffHint = "Reminders are off. Select any hour to re-enable them.",
    settingsPermissionDeniedTitle = "Notifications are off",
    settingsPermissionDeniedBody = "Your reminder hours are saved, but Android notifications are blocked for this app.",
    settingsEnableNotifications = "Enable notifications",
)

private val SpanishStrings = AppStrings(
    language = AppLanguage.Es,
    appName = "Diario de entrenamiento",
    navWeeklyPlan = "Plan semanal",
    navHistory = "Historial",
    navSettings = "Ajustes",
    backWorkout = "Entrenamiento",
    errorSaveTitle = "No se pudieron guardar los cambios",
    errorOpenTitle = "No se pudo abrir el diario",
    errorStorageBody = "Comprueba el almacenamiento del dispositivo e inténtalo de nuevo.",
    close = "Cerrar",
    retry = "Reintentar",
    thisWeekSection = "Esta semana",
    todayBadge = "Hoy",
    statusRest = "Descanso",
    statusPending = "Pendiente",
    statusInProgress = "En curso",
    statusComplete = "Completada",
    statusPartial = "Parcial",
    restDay = "Día de descanso",
    restAndRecovery = "Descanso y recuperación",
    nextWorkout = "Próximo entrenamiento",
    hideRoutineDetails = "Ocultar detalles de la rutina",
    showRoutineDetails = "Mostrar detalles de la rutina",
    expanded = "Expandido",
    collapsed = "Contraído",
    resumeWorkout = "Reanudar entrenamiento",
    continueWorkout = "Continuar entrenamiento",
    repeatWorkout = "Repetir entrenamiento",
    startWorkout = "Iniciar entrenamiento",
    finishInProgressFirst = "Termina primero tu entrenamiento en curso.",
    openExerciseGuide = "Abrir guía del ejercicio",
    workoutSummary = "Resumen del entrenamiento",
    exerciseGuide = "Guía del ejercicio",
    saveWorkout = "Guardar entrenamiento",
    savePartialWorkout = "Guardar entrenamiento parcial",
    startSet = "Iniciar serie",
    finishSet = "Terminar serie",
    endWorkoutEarly = "Terminar antes",
    loggedSets = "Series registradas",
    savePartialDialogTitle = "¿Guardar entrenamiento parcial?",
    keepGoing = "Seguir",
    totalTime = "Tiempo total",
    actualRepetitions = "Repeticiones realizadas",
    decreaseRepetitions = "Reducir repeticiones",
    repetitions = "Repeticiones",
    increaseRepetitions = "Aumentar repeticiones",
    confirmSkippedSet = "Confirmar serie omitida",
    confirmReps = "Confirmar repeticiones",
    skipSetZeroReps = "Omitir serie (0 reps)",
    noSavedWorkoutsTitle = "Aún no hay entrenamientos guardados",
    noSavedWorkoutsBody = "Guarda un entrenamiento para revisar aquí tus series y tiempos.",
    noSetsRecorded = "No se registraron series",
    startingPosition = "Posición inicial",
    movement = "Movimiento",
    formCues = "Claves técnicas",
    techniqueVideo = "Vídeo de técnica",
    watchOnYoutube = "Ver en YouTube",
    videoErrorTitle = "No se pudo abrir el vídeo",
    videoErrorBody = "No hay ninguna aplicación de YouTube ni navegador disponible en este dispositivo. Puedes seguir la guía sin conexión de arriba.",
    reminderChannelName = "Recordatorios de entrenamiento",
    reminderChannelDescription = "Recordatorios a las horas elegidas cuando quedan rutinas pendientes en el plan de esta semana.",
    reminderTodayMarker = "Hoy",
    settingsTitle = "Ajustes",
    settingsLanguageTitle = "Idioma",
    settingsLanguageSubtitle = "Se aplica al instante a pantallas, guías sin conexión y recordatorios.",
    settingsTrainingDaysTitle = "Días de entrenamiento",
    settingsTrainingDaysHint = "Elige de 1 a 7 días. Los entrenamientos alternan cuerpo completo, tren superior y tren inferior y core.",
    settingsMinOneDayHint = "Mantén al menos un día de entrenamiento seleccionado.",
    settingsRemindersTitle = "Horas de recordatorio",
    settingsRemindersSubtitle = "Elige horas en punto en tu hora local para recibir recordatorios cuando queden rutinas pendientes esta semana.",
    settingsRemindersOff = "Desactivados",
    settingsClearAllHours = "Borrar todas",
    settingsRemindersOffHint = "Los recordatorios están desactivados. Selecciona cualquier hora para volver a activarlos.",
    settingsPermissionDeniedTitle = "Notificaciones desactivadas",
    settingsPermissionDeniedBody = "Tus horas de recordatorio están guardadas, pero las notificaciones de Android están bloqueadas para esta aplicación.",
    settingsEnableNotifications = "Activar notificaciones",
)

fun appStrings(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.En -> EnglishStrings
    AppLanguage.Es -> SpanishStrings
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.En }
val LocalAppStrings = compositionLocalOf { EnglishStrings }

private val spanishRoutineNames: Map<String, String> = mapOf(
    fullBody.id to "Fuerza de cuerpo completo",
    upperBody.id to "Tren superior empuje y tracción",
    lowerBodyCore.id to "Tren inferior y core",
    fullBodyStability.id to "Estabilidad de cuerpo completo",
    upperBodyShoulders.id to "Tren superior hombros y brazos",
    lowerBodyGlutesCore.id to "Glúteos, piernas y core",
)

private val spanishExerciseNames: Map<String, String> = mapOf(
    "goblet squat" to "Sentadilla copa",
    "dumbbell floor press" to "Press de suelo con mancuernas",
    "glute bridge" to "Puente de glúteos",
    "push-up on handles" to "Flexión con agarraderas",
    "chest expander pull-apart" to "Apertura con tensor de pecho",
    "bent-over dumbbell row" to "Remo inclinado con mancuernas",
    "dumbbell romanian deadlift" to "Peso muerto rumano con mancuernas",
    "ankle-weight donkey kick" to "Patada de glúteo con lastres",
    "dead bug" to "Bicho muerto",
    "dumbbell reverse lunge" to "Zancada atrás con mancuernas",
    "dumbbell overhead press" to "Press militar con mancuernas",
    "bird dog" to "Perro pájaro",
    "diamond push-up on handles" to "Flexión diamante con agarraderas",
    "chest expander bicep curl" to "Curl de bíceps con tensor de pecho",
    "dumbbell lateral raise" to "Elevación lateral con mancuernas",
    "dumbbell sumo squat" to "Sentadilla sumo con mancuerna",
    "ankle-weight side-lying leg lift" to "Elevación lateral de pierna con lastres",
    "bicycle crunch" to "Abdominales bicicleta",
)

private val spanishEquipmentNames: Map<String, String> = mapOf(
    "dumbbell" to "Mancuerna",
    "dumbbells" to "Mancuernas",
    "dumbbells & mat" to "Mancuernas y esterilla",
    "exercise mat" to "Esterilla",
    "push-up handles" to "Agarraderas para flexiones",
    "chest expander band" to "Tensor de pecho",
    "ankle weights & mat" to "Lastres de tobillo y esterilla",
    "ankle weights" to "Lastres de tobillo",
)

fun localizedRoutineName(routine: Routine, language: AppLanguage): String = when (language) {
    AppLanguage.En -> routine.name
    AppLanguage.Es -> spanishRoutineNames[routine.id] ?: routine.name
}

fun localizedExerciseName(canonicalName: String, language: AppLanguage): String = when (language) {
    AppLanguage.En -> canonicalName
    AppLanguage.Es -> spanishExerciseNames[canonicalName.trim().lowercase(Locale.ROOT)] ?: canonicalName
}

fun localizedEquipment(canonicalEquipment: String, language: AppLanguage): String = when (language) {
    AppLanguage.En -> canonicalEquipment
    AppLanguage.Es -> spanishEquipmentNames[canonicalEquipment.trim().lowercase(Locale.ROOT)] ?: canonicalEquipment
}

fun localizedExerciseGuide(guide: ExerciseGuide, language: AppLanguage): ExerciseGuide = when (language) {
    AppLanguage.En -> guide
    AppLanguage.Es -> {
        val localized = spanishGuideContent(guide.art)
        guide.copy(
            exerciseName = localized.exerciseName,
            equipment = localized.equipment,
            summary = localized.summary,
            startingPosition = localized.startingPosition,
            movement = localized.movement,
            cues = localized.cues,
        )
    }
}

fun formatHour(hour: Int): String = "%02d:00".format(Locale.ROOT, hour)

fun formatSecondsPerRep(avg: Double, language: AppLanguage = AppLanguage.En): String =
    "%.2f s/rep".format(language.locale, avg)

enum class TimestampStyle {
    HistoryCard,
    SessionDetails,
    SetTime,
}

fun weekLabel(monday: LocalDate, language: AppLanguage = AppLanguage.En): String {
    val sunday = monday.plusDays(6)
    val (first, last) = when (language) {
        AppLanguage.En -> {
            val f = if (monday.year == sunday.year) "MMM d" else "MMM d, yyyy"
            val l = if (monday.month == sunday.month) "d, yyyy" else "MMM d, yyyy"
            f to l
        }
        AppLanguage.Es -> {
            val f = when {
                monday.year != sunday.year -> "d MMM yyyy"
                monday.month != sunday.month -> "d MMM"
                else -> "d"
            }
            f to "d MMM yyyy"
        }
    }
    return monday.format(DateTimeFormatter.ofPattern(first, language.locale)) + " – " +
        sunday.format(DateTimeFormatter.ofPattern(last, language.locale))
}

fun formatTimestamp(
    millis: Long,
    style: TimestampStyle,
    language: AppLanguage = AppLanguage.En,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(zone)
    return when (style) {
        TimestampStyle.SetTime -> zoned.format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT))
        TimestampStyle.HistoryCard -> {
            val pattern = when (language) {
                AppLanguage.En -> "EEE, MMM d, yyyy  ·  HH:mm"
                AppLanguage.Es -> "EEE, d MMM yyyy  ·  HH:mm"
            }
            zoned.format(DateTimeFormatter.ofPattern(pattern, language.locale))
                .replaceFirstChar { ch -> ch.titlecase(language.locale) }
        }
        TimestampStyle.SessionDetails -> {
            val pattern = when (language) {
                AppLanguage.En -> "EEEE, MMM d, yyyy  ·  HH:mm"
                AppLanguage.Es -> "EEEE, d MMM yyyy  ·  HH:mm"
            }
            zoned.format(DateTimeFormatter.ofPattern(pattern, language.locale))
                .replaceFirstChar { ch -> ch.titlecase(language.locale) }
        }
    }
}
