package com.ablanco.workoutjournal

import androidx.compose.runtime.compositionLocalOf
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface AppStrings {
    val language: AppLanguage
    val appName: String
    val navWeeklyPlan: String
    val navHistory: String
    val navSettings: String
    val backWorkout: String
    val errorSaveTitle: String
    val errorOpenTitle: String
    val errorStorageBody: String
    val close: String
    val retry: String
    val thisWeekSection: String
    val todayBadge: String
    val statusRest: String
    val statusPending: String
    val statusInProgress: String
    val statusComplete: String
    val statusPartial: String
    val restDay: String
    val restAndRecovery: String
    val nextWorkout: String
    val hideRoutineDetails: String
    val showRoutineDetails: String
    val expanded: String
    val collapsed: String
    val resumeWorkout: String
    val continueWorkout: String
    val repeatWorkout: String
    val startWorkout: String
    val finishInProgressFirst: String
    val openExerciseGuide: String
    val workoutSummary: String
    val exerciseGuide: String
    val saveWorkout: String
    val savePartialWorkout: String
    val startSet: String
    val finishSet: String
    val endWorkoutEarly: String
    val loggedSets: String
    val savePartialDialogTitle: String
    val keepGoing: String
    val totalTime: String
    val actualRepetitions: String
    val decreaseRepetitions: String
    val repetitions: String
    val increaseRepetitions: String
    val confirmSkippedSet: String
    val confirmReps: String
    val skipSetZeroReps: String
    val weightSingleLabel: String
    val weightPerDumbbellLabel: String
    val weightPerDumbbellHelper: String
    val weightOptionalPlaceholder: String
    val weightUnitKg: String
    val weightInvalidError: String
    val weightNotRecorded: String
    val weightSingleContentDescription: String
    val weightPerDumbbellContentDescription: String
    val noSavedWorkoutsTitle: String
    val noSavedWorkoutsBody: String
    val noSetsRecorded: String
    val cancel: String
    val delete: String
    val deleteWorkoutTitle: String
    val startingPosition: String
    val movement: String
    val formCues: String
    val techniqueVideo: String
    val watchOnYoutube: String
    val videoErrorTitle: String
    val videoErrorBody: String
    val reminderChannelName: String
    val reminderChannelDescription: String
    val reminderTodayMarker: String
    val settingsTitle: String
    val settingsLanguageTitle: String
    val settingsLanguageSubtitle: String
    val settingsTrainingDaysTitle: String
    val settingsTrainingDaysHint: String
    val settingsMinOneDayHint: String
    val settingsRemindersTitle: String
    val settingsRemindersSubtitle: String
    val settingsRemindersOff: String
    val settingsAddReminderTime: String
    val settingsRemindersOffHint: String
    val settingsPermissionDeniedTitle: String
    val settingsPermissionDeniedBody: String
    val settingsEnableNotifications: String
    val progressSectionTitle: String
    val savedWorkoutsSectionTitle: String
    val chartRoutineSelectorLabel: String
    val chartDurationAxisLabel: String
    val chartNoCompletedTitle: String
    val chartNoCompletedBody: String
    val chartPartialOnlyNote: String
    val chartPreviousSession: String
    val chartNextSession: String
    val intensityPromptTitle: String
    val intensityPromptSubtitle: String
    val intensitySaveRating: String
    val intensitySkipRating: String
    val settingsIntensityTitle: String
    val settingsIntensitySubtitle: String
    val settingsIntensityReset: String
    val settingsIntensityActiveSessionNote: String

    fun weekOfCycle(weekNumber: Int, totalWeeks: Int): String
    fun weeklyProgressLabel(completed: Int, total: Int): String
    fun todaySection(day: String): String
    fun noWorkoutScheduled(day: String): String
    fun routineStats(exercises: Int, sets: Int): String
    fun scheduledRoutineStats(exercises: Int, sets: Int, day: String): String
    fun setsPerformed(performed: Int, total: Int): String
    fun finishPreviousWeekHint(week: String): String
    fun resumeRoutine(name: String): String
    fun continueRoutine(name: String): String
    fun repeatRoutine(name: String): String
    fun startRoutine(name: String): String
    fun setsCount(sets: Int): String
    fun repsCount(reps: Long): String = "$reps reps"
    fun summaryStats(performed: Int, total: Int, reps: Long): String
    fun setPrescription(number: Int, total: Int, target: Int): String
    fun exercisePrescription(sets: Int, target: Int): String
    fun savePartialDialogBody(performed: Int, total: Int): String
    fun workoutElapsed(clock: String): String
    fun planWeek(week: String): String = "Plan  ·  $week"
    fun setSkipped(number: Int): String
    fun setReps(number: Int, reps: Int): String
    fun weightPerDumbbell(formattedKg: String): String
    fun deleteWorkoutBody(name: String): String
    fun deleteWorkoutAction(name: String): String
    fun opensExternally(channel: String): String
    fun reminderTitle(pendingCount: Int): String
    fun settingsCycleSummary(daysPerWeek: Int, totalWeeks: Int): String
    fun settingsRemindersCount(count: Int): String
    fun settingsRemoveReminderTime(time: String): String
    fun chartCompletedSessionsCount(count: Int): String
    fun chartSessionPosition(current: Int, total: Int): String
    fun chartPointSummary(dateTime: String, duration: String, reps: Long): String =
        "$dateTime, $duration, ${repsCount(reps)}"
    fun chartAccessibilityDescription(routineName: String, count: Int): String
    fun intensityRatingLabel(rating: IntensityRating): String
    fun intensityRatingEffect(current: IntensityLevel, rating: IntensityRating): String
    fun intensityRatingPreview(current: IntensityLevel, rating: IntensityRating): String
    fun intensityRecordedLabel(rating: IntensityRating): String
    fun intensityLevelName(level: IntensityLevel): String
    fun intensityLevelReadout(level: IntensityLevel): String
    fun intensityPrescriptionSummary(level: IntensityLevel): String
    fun intensityExampleTargets(
        level: IntensityLevel,
        routines: List<Routine> = catalogRoutines,
    ): String
}

private object EnglishStrings : AppStrings {
    override val language = AppLanguage.En
    override val appName = "Workout Journal"
    override val navWeeklyPlan = "Weekly plan"
    override val navHistory = "History"
    override val navSettings = "Settings"
    override val backWorkout = "Workout"
    override val errorSaveTitle = "Couldn’t save changes"
    override val errorOpenTitle = "Couldn’t open journal"
    override val errorStorageBody = "Check your device storage and try again."
    override val close = "Close"
    override val retry = "Retry"
    override val thisWeekSection = "This week"
    override val todayBadge = "Today"
    override val statusRest = "Rest"
    override val statusPending = "Pending"
    override val statusInProgress = "In progress"
    override val statusComplete = "Complete"
    override val statusPartial = "Partial"
    override val restDay = "Rest day"
    override val restAndRecovery = "Rest & recovery"
    override val nextWorkout = "Next workout"
    override val hideRoutineDetails = "Hide routine details"
    override val showRoutineDetails = "Show routine details"
    override val expanded = "Expanded"
    override val collapsed = "Collapsed"
    override val resumeWorkout = "Resume workout"
    override val continueWorkout = "Continue workout"
    override val repeatWorkout = "Repeat workout"
    override val startWorkout = "Start workout"
    override val finishInProgressFirst = "Finish your in-progress workout first."
    override val openExerciseGuide = "Open exercise guide"
    override val workoutSummary = "Workout summary"
    override val exerciseGuide = "Exercise guide"
    override val saveWorkout = "Save workout"
    override val savePartialWorkout = "Save partial workout"
    override val startSet = "Start set"
    override val finishSet = "Finish set"
    override val endWorkoutEarly = "End workout early"
    override val loggedSets = "Logged sets"
    override val savePartialDialogTitle = "Save a partial workout?"
    override val keepGoing = "Keep going"
    override val totalTime = "Total time"
    override val actualRepetitions = "Actual repetitions"
    override val decreaseRepetitions = "Decrease repetitions"
    override val repetitions = "Repetitions"
    override val increaseRepetitions = "Increase repetitions"
    override val confirmSkippedSet = "Confirm skipped set"
    override val confirmReps = "Confirm reps"
    override val skipSetZeroReps = "Skip set (0 reps)"
    override val weightSingleLabel = "Dumbbell weight (kg)"
    override val weightPerDumbbellLabel = "Weight per dumbbell (kg)"
    override val weightPerDumbbellHelper = "Enter the weight of one dumbbell, not the pair."
    override val weightOptionalPlaceholder = "Optional"
    override val weightUnitKg = "kg"
    override val weightInvalidError = "Enter a weight above 0 kg or leave blank."
    override val weightNotRecorded = "No weight recorded"
    override val weightSingleContentDescription = "Dumbbell weight in kilograms, optional"
    override val weightPerDumbbellContentDescription = "Weight per dumbbell in kilograms, optional"
    override val noSavedWorkoutsTitle = "No saved workouts yet"
    override val noSavedWorkoutsBody = "Save a workout to review your sets and times here."
    override val noSetsRecorded = "No sets recorded"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val deleteWorkoutTitle = "Delete workout?"
    override val startingPosition = "Starting position"
    override val movement = "Movement"
    override val formCues = "Form cues"
    override val techniqueVideo = "Technique video"
    override val watchOnYoutube = "Watch on YouTube"
    override val videoErrorTitle = "Couldn’t open video"
    override val videoErrorBody = "No YouTube app or browser is available on this device. You can still follow the offline guide above."
    override val reminderChannelName = "Workout reminders"
    override val reminderChannelDescription = "Reminders at your chosen times when routines are still pending for this week’s plan."
    override val reminderTodayMarker = "Today"
    override val settingsTitle = "Settings"
    override val settingsLanguageTitle = "Language"
    override val settingsLanguageSubtitle = "Applies immediately to screens, offline guides, and reminders."
    override val settingsTrainingDaysTitle = "Training days"
    override val settingsTrainingDaysHint = "Choose 1 to 7 days. Consecutive training days rotate full body, upper body, and lower body & core."
    override val settingsMinOneDayHint = "Keep at least one training day selected."
    override val settingsRemindersTitle = "Reminder times"
    override val settingsRemindersSubtitle = "Choose local times to be reminded when routines are still pending this week."
    override val settingsRemindersOff = "Off"
    override val settingsAddReminderTime = "Add reminder time"
    override val settingsRemindersOffHint = "Reminders are off. Add a time to re-enable them."
    override val settingsPermissionDeniedTitle = "Notifications are off"
    override val settingsPermissionDeniedBody = "Your reminder times are saved, but Android notifications are blocked for this app."
    override val settingsEnableNotifications = "Enable notifications"
    override val progressSectionTitle = "Progress"
    override val savedWorkoutsSectionTitle = "Saved workouts"
    override val chartRoutineSelectorLabel = "Routine"
    override val chartDurationAxisLabel = "Total time"
    override val chartNoCompletedTitle = "No completed sessions yet"
    override val chartNoCompletedBody = "Complete all sets of this routine to plot its duration and repetitions here."
    override val chartPartialOnlyNote = "Partial sessions for this routine remain visible in your history below."
    override val chartPreviousSession = "Previous session"
    override val chartNextSession = "Next session"
    override val intensityPromptTitle = "How tiring was this workout?"
    override val intensityPromptSubtitle = "Optional. Your rating adjusts the sets and repetitions of future workouts."
    override val intensitySaveRating = "Save rating"
    override val intensitySkipRating = "Skip"
    override val settingsIntensityTitle = "Intensity level"
    override val settingsIntensitySubtitle = "Applies to all routines immediately. Future ratings keep adjusting from the active level."
    override val settingsIntensityReset = "Reset to default (Level ${IntensityLevel.DEFAULT.number})"
    override val settingsIntensityActiveSessionNote = "Changes apply to future workouts; your in-progress workout keeps its current targets."

    override fun weekOfCycle(weekNumber: Int, totalWeeks: Int) = "Week $weekNumber of $totalWeeks"

    override fun weeklyProgressLabel(completed: Int, total: Int) = when {
        total == 1 && completed == 1 -> "1 routine complete"
        total == 1 -> "$completed of 1 routine complete"
        total > 0 && completed == total -> "All $total routines complete"
        else -> "$completed of $total routines complete"
    }

    override fun todaySection(day: String) = "Today · $day"
    override fun noWorkoutScheduled(day: String) = "No workout scheduled for $day."
    override fun routineStats(exercises: Int, sets: Int) = "$exercises exercises  ·  $sets sets"
    override fun scheduledRoutineStats(exercises: Int, sets: Int, day: String) =
        "$exercises exercises  ·  $sets sets  ·  Scheduled for $day"
    override fun setsPerformed(performed: Int, total: Int) = "$performed of $total sets performed"
    override fun finishPreviousWeekHint(week: String) =
        "Finish your workout from $week to start this week’s routines."
    override fun resumeRoutine(name: String) = "Resume $name"
    override fun continueRoutine(name: String) = "Continue $name"
    override fun repeatRoutine(name: String) = "Repeat $name"
    override fun startRoutine(name: String) = "Start $name"
    override fun setsCount(sets: Int) = if (sets == 1) "1 set" else "$sets sets"
    override fun summaryStats(performed: Int, total: Int, reps: Long) =
        "$performed of $total sets performed  ·  $reps reps"
    override fun setPrescription(number: Int, total: Int, target: Int) =
        "Set $number of $total  ·  Target $target reps"
    override fun exercisePrescription(sets: Int, target: Int) =
        "${setsCount(sets)}  ·  Target $target reps"
    override fun savePartialDialogBody(performed: Int, total: Int) =
        "You performed $performed of $total sets. This workout won’t count toward the weekly plan."
    override fun workoutElapsed(clock: String) = "Workout  ·  $clock"
    override fun setSkipped(number: Int) = "Set $number  ·  Skipped"
    override fun setReps(number: Int, reps: Int) = "Set $number  ·  $reps reps"
    override fun weightPerDumbbell(formattedKg: String) = "$formattedKg each"
    override fun deleteWorkoutBody(name: String) = "This permanently removes $name from your history."
    override fun deleteWorkoutAction(name: String) = "Delete $name"
    override fun opensExternally(channel: String) = "$channel  ·  Opens externally"
    override fun reminderTitle(pendingCount: Int) = if (pendingCount == 1) {
        "1 routine pending this week"
    } else {
        "$pendingCount routines pending this week"
    }
    override fun settingsCycleSummary(daysPerWeek: Int, totalWeeks: Int): String {
        val daysText = if (daysPerWeek == 1) "1 day/week" else "$daysPerWeek days/week"
        val cycleText = if (totalWeeks == 1) "1-week cycle" else "$totalWeeks-week cycle"
        return "$daysText  ·  $cycleText"
    }
    override fun settingsRemindersCount(count: Int) = if (count == 1) "1 reminder" else "$count reminders"
    override fun settingsRemoveReminderTime(time: String) = "Remove $time reminder"
    override fun chartCompletedSessionsCount(count: Int) =
        if (count == 1) "1 completed session" else "$count completed sessions"
    override fun chartSessionPosition(current: Int, total: Int) = "Session $current of $total"
    override fun chartAccessibilityDescription(routineName: String, count: Int) =
        "Duration chart for $routineName with ${chartCompletedSessionsCount(count)}"

    override fun intensityRatingLabel(rating: IntensityRating) = when (rating) {
        IntensityRating.VeryEasy -> "Very easy"
        IntensityRating.Easy -> "Easy"
        IntensityRating.Moderate -> "Moderate"
        IntensityRating.Hard -> "Hard"
        IntensityRating.Exhausting -> "Exhausting"
    }

    override fun intensityRatingEffect(current: IntensityLevel, rating: IntensityRating): String =
        when (intensityAdjustmentOutcome(current, rating)) {
            IntensityAdjustmentOutcome.Raised -> "Raises next targets"
            IntensityAdjustmentOutcome.Lowered -> "Lowers next targets"
            IntensityAdjustmentOutcome.AtMax -> "Already at maximum"
            IntensityAdjustmentOutcome.AtMin -> "Already at minimum"
            IntensityAdjustmentOutcome.Unchanged -> "Keeps current targets"
        }

    override fun intensityRatingPreview(current: IntensityLevel, rating: IntensityRating): String {
        val next = adjustIntensityLevel(current, rating)
        return if (next != current) {
            "Next workouts: ${intensityLevelReadout(next)}"
        } else {
            "Next workouts stay at ${intensityLevelReadout(current)}"
        }
    }

    override fun intensityRecordedLabel(rating: IntensityRating) =
        "Intensity: ${intensityRatingLabel(rating)}"

    override fun intensityLevelName(level: IntensityLevel) = when (level) {
        IntensityLevel.Level1 -> "Very light"
        IntensityLevel.Level2 -> "Light"
        IntensityLevel.Level3 -> "Mild"
        IntensityLevel.Level4 -> "Standard"
        IntensityLevel.Level5 -> "Challenging"
        IntensityLevel.Level6 -> "Intense"
        IntensityLevel.Level7 -> "Maximum"
    }

    override fun intensityLevelReadout(level: IntensityLevel) =
        "Level ${level.number} of ${IntensityLevel.entries.size} — ${intensityLevelName(level)}"

    override fun intensityPrescriptionSummary(level: IntensityLevel): String {
        val repText = when {
            level.repDelta < 0 -> "−${-level.repDelta} reps from base"
            level.repDelta > 0 -> "+${level.repDelta} reps from base"
            else -> "Standard reps"
        }
        return "${level.setsPerExercise} sets per exercise  ·  $repText"
    }

    override fun intensityExampleTargets(
        level: IntensityLevel,
        routines: List<Routine>,
    ): String {
        val preview = intensityPrescriptionPreview(level, routines)
        val totalSetsText = if (preview.minTotalSets == preview.maxTotalSets) {
            "${setsCount(preview.minTotalSets)} per routine"
        } else {
            "${preview.minTotalSets}–${preview.maxTotalSets} sets per routine"
        }
        if (preview.targets.isEmpty()) return totalSetsText
        val samples = preview.targets.joinToString(" / ")
        return "$totalSetsText  ·  Example targets: $samples reps"
    }
}

private object SpanishStrings : AppStrings {
    override val language = AppLanguage.Es
    override val appName = "Diario de entrenamiento"
    override val navWeeklyPlan = "Plan semanal"
    override val navHistory = "Historial"
    override val navSettings = "Ajustes"
    override val backWorkout = "Entrenamiento"
    override val errorSaveTitle = "No se pudieron guardar los cambios"
    override val errorOpenTitle = "No se pudo abrir el diario"
    override val errorStorageBody = "Comprueba el almacenamiento del dispositivo e inténtalo de nuevo."
    override val close = "Cerrar"
    override val retry = "Reintentar"
    override val thisWeekSection = "Esta semana"
    override val todayBadge = "Hoy"
    override val statusRest = "Descanso"
    override val statusPending = "Pendiente"
    override val statusInProgress = "En curso"
    override val statusComplete = "Completada"
    override val statusPartial = "Parcial"
    override val restDay = "Día de descanso"
    override val restAndRecovery = "Descanso y recuperación"
    override val nextWorkout = "Próximo entrenamiento"
    override val hideRoutineDetails = "Ocultar detalles de la rutina"
    override val showRoutineDetails = "Mostrar detalles de la rutina"
    override val expanded = "Expandido"
    override val collapsed = "Contraído"
    override val resumeWorkout = "Reanudar entrenamiento"
    override val continueWorkout = "Continuar entrenamiento"
    override val repeatWorkout = "Repetir entrenamiento"
    override val startWorkout = "Iniciar entrenamiento"
    override val finishInProgressFirst = "Termina primero tu entrenamiento en curso."
    override val openExerciseGuide = "Abrir guía del ejercicio"
    override val workoutSummary = "Resumen del entrenamiento"
    override val exerciseGuide = "Guía del ejercicio"
    override val saveWorkout = "Guardar entrenamiento"
    override val savePartialWorkout = "Guardar entrenamiento parcial"
    override val startSet = "Iniciar serie"
    override val finishSet = "Terminar serie"
    override val endWorkoutEarly = "Terminar antes"
    override val loggedSets = "Series registradas"
    override val savePartialDialogTitle = "¿Guardar entrenamiento parcial?"
    override val keepGoing = "Seguir"
    override val totalTime = "Tiempo total"
    override val actualRepetitions = "Repeticiones realizadas"
    override val decreaseRepetitions = "Reducir repeticiones"
    override val repetitions = "Repeticiones"
    override val increaseRepetitions = "Aumentar repeticiones"
    override val confirmSkippedSet = "Confirmar serie omitida"
    override val confirmReps = "Confirmar repeticiones"
    override val skipSetZeroReps = "Omitir serie (0 reps)"
    override val weightSingleLabel = "Peso de la mancuerna (kg)"
    override val weightPerDumbbellLabel = "Peso por mancuerna (kg)"
    override val weightPerDumbbellHelper = "Introduce el peso de una sola mancuerna, no del par."
    override val weightOptionalPlaceholder = "Opcional"
    override val weightUnitKg = "kg"
    override val weightInvalidError = "Introduce un peso mayor que 0 kg o déjalo vacío."
    override val weightNotRecorded = "Sin peso registrado"
    override val weightSingleContentDescription = "Peso de la mancuerna en kilogramos, opcional"
    override val weightPerDumbbellContentDescription = "Peso por mancuerna en kilogramos, opcional"
    override val noSavedWorkoutsTitle = "Aún no hay entrenamientos guardados"
    override val noSavedWorkoutsBody = "Guarda un entrenamiento para revisar aquí tus series y tiempos."
    override val noSetsRecorded = "No se registraron series"
    override val cancel = "Cancelar"
    override val delete = "Eliminar"
    override val deleteWorkoutTitle = "¿Eliminar entrenamiento?"
    override val startingPosition = "Posición inicial"
    override val movement = "Movimiento"
    override val formCues = "Claves técnicas"
    override val techniqueVideo = "Vídeo de técnica"
    override val watchOnYoutube = "Ver en YouTube"
    override val videoErrorTitle = "No se pudo abrir el vídeo"
    override val videoErrorBody = "No hay ninguna aplicación de YouTube ni navegador disponible en este dispositivo. Puedes seguir la guía sin conexión de arriba."
    override val reminderChannelName = "Recordatorios de entrenamiento"
    override val reminderChannelDescription = "Recordatorios a las horas elegidas cuando quedan rutinas pendientes en el plan de esta semana."
    override val reminderTodayMarker = "Hoy"
    override val settingsTitle = "Ajustes"
    override val settingsLanguageTitle = "Idioma"
    override val settingsLanguageSubtitle = "Se aplica al instante a pantallas, guías sin conexión y recordatorios."
    override val settingsTrainingDaysTitle = "Días de entrenamiento"
    override val settingsTrainingDaysHint = "Elige de 1 a 7 días. Los entrenamientos alternan cuerpo completo, tren superior y tren inferior y core."
    override val settingsMinOneDayHint = "Mantén al menos un día de entrenamiento seleccionado."
    override val settingsRemindersTitle = "Horas de recordatorio"
    override val settingsRemindersSubtitle = "Elige las horas en tu hora local para recibir recordatorios cuando queden rutinas pendientes esta semana."
    override val settingsRemindersOff = "Desactivados"
    override val settingsAddReminderTime = "Añadir hora de recordatorio"
    override val settingsRemindersOffHint = "Los recordatorios están desactivados. Añade una hora para volver a activarlos."
    override val settingsPermissionDeniedTitle = "Notificaciones desactivadas"
    override val settingsPermissionDeniedBody = "Tus horas de recordatorio están guardadas, pero las notificaciones de Android están bloqueadas para esta aplicación."
    override val settingsEnableNotifications = "Activar notificaciones"
    override val progressSectionTitle = "Progreso"
    override val savedWorkoutsSectionTitle = "Entrenamientos guardados"
    override val chartRoutineSelectorLabel = "Rutina"
    override val chartDurationAxisLabel = "Tiempo total"
    override val chartNoCompletedTitle = "Aún no hay sesiones completadas"
    override val chartNoCompletedBody = "Completa todas las series de esta rutina para ver aquí su duración y repeticiones."
    override val chartPartialOnlyNote = "Las sesiones parciales de esta rutina siguen visibles en tu historial abajo."
    override val chartPreviousSession = "Sesión anterior"
    override val chartNextSession = "Sesión siguiente"
    override val intensityPromptTitle = "¿Qué tan agotador fue este entrenamiento?"
    override val intensityPromptSubtitle = "Opcional. Tu valoración ajusta las series y repeticiones de futuros entrenamientos."
    override val intensitySaveRating = "Guardar valoración"
    override val intensitySkipRating = "Omitir"
    override val settingsIntensityTitle = "Nivel de intensidad"
    override val settingsIntensitySubtitle = "Se aplica a todas las rutinas al instante. Las próximas valoraciones seguirán ajustando desde el nivel activo."
    override val settingsIntensityReset = "Restablecer predeterminado (Nivel ${IntensityLevel.DEFAULT.number})"
    override val settingsIntensityActiveSessionNote = "Los cambios se aplican a futuros entrenamientos; tu entrenamiento en curso mantiene sus objetivos actuales."

    override fun weekOfCycle(weekNumber: Int, totalWeeks: Int) = "Semana $weekNumber de $totalWeeks"

    override fun weeklyProgressLabel(completed: Int, total: Int) = when {
        total == 1 && completed == 1 -> "1 rutina completada"
        total == 1 -> "$completed de 1 rutina completada"
        total > 0 && completed == total -> "Las $total rutinas completadas"
        else -> "$completed de $total rutinas completadas"
    }

    override fun todaySection(day: String) = "Hoy · $day"
    override fun noWorkoutScheduled(day: String) =
        "No hay entrenamiento programado para el ${day.lowercase(language.locale)}."
    override fun routineStats(exercises: Int, sets: Int) = "$exercises ejercicios  ·  $sets series"
    override fun scheduledRoutineStats(exercises: Int, sets: Int, day: String) =
        "$exercises ejercicios  ·  $sets series  ·  Programada para el ${day.lowercase(language.locale)}"
    override fun setsPerformed(performed: Int, total: Int) = "$performed de $total series completadas"
    override fun finishPreviousWeekHint(week: String) =
        "Termina tu entrenamiento de $week para empezar las rutinas de esta semana."
    override fun resumeRoutine(name: String) = "Reanudar $name"
    override fun continueRoutine(name: String) = "Continuar $name"
    override fun repeatRoutine(name: String) = "Repetir $name"
    override fun startRoutine(name: String) = "Iniciar $name"
    override fun setsCount(sets: Int) = if (sets == 1) "1 serie" else "$sets series"
    override fun summaryStats(performed: Int, total: Int, reps: Long) =
        "$performed de $total series completadas  ·  $reps reps"
    override fun setPrescription(number: Int, total: Int, target: Int) =
        "Serie $number de $total  ·  Objetivo $target reps"
    override fun exercisePrescription(sets: Int, target: Int) =
        "${setsCount(sets)}  ·  Objetivo $target reps"
    override fun savePartialDialogBody(performed: Int, total: Int) =
        "Has completado $performed de $total series. Este entrenamiento no contará para el plan semanal."
    override fun workoutElapsed(clock: String) = "Entrenamiento  ·  $clock"
    override fun setSkipped(number: Int) = "Serie $number  ·  Omitida"
    override fun setReps(number: Int, reps: Int) = "Serie $number  ·  $reps reps"
    override fun weightPerDumbbell(formattedKg: String) = "$formattedKg por mancuerna"
    override fun deleteWorkoutBody(name: String) = "Esto eliminará permanentemente $name de tu historial."
    override fun deleteWorkoutAction(name: String) = "Eliminar $name"
    override fun opensExternally(channel: String) = "$channel  ·  Se abre externamente"
    override fun reminderTitle(pendingCount: Int) = if (pendingCount == 1) {
        "1 rutina pendiente esta semana"
    } else {
        "$pendingCount rutinas pendientes esta semana"
    }
    override fun settingsCycleSummary(daysPerWeek: Int, totalWeeks: Int): String {
        val daysText = if (daysPerWeek == 1) "1 día/semana" else "$daysPerWeek días/semana"
        val cycleText = if (totalWeeks == 1) "ciclo de 1 semana" else "ciclo de $totalWeeks semanas"
        return "$daysText  ·  $cycleText"
    }
    override fun settingsRemindersCount(count: Int) = if (count == 1) "1 recordatorio" else "$count recordatorios"
    override fun settingsRemoveReminderTime(time: String) = "Eliminar recordatorio de las $time"
    override fun chartCompletedSessionsCount(count: Int) =
        if (count == 1) "1 sesión completada" else "$count sesiones completadas"
    override fun chartSessionPosition(current: Int, total: Int) = "Sesión $current de $total"
    override fun chartAccessibilityDescription(routineName: String, count: Int) =
        "Gráfico de duración de $routineName con ${chartCompletedSessionsCount(count)}"

    override fun intensityRatingLabel(rating: IntensityRating) = when (rating) {
        IntensityRating.VeryEasy -> "Muy fácil"
        IntensityRating.Easy -> "Fácil"
        IntensityRating.Moderate -> "Moderado"
        IntensityRating.Hard -> "Difícil"
        IntensityRating.Exhausting -> "Agotador"
    }

    override fun intensityRatingEffect(current: IntensityLevel, rating: IntensityRating): String =
        when (intensityAdjustmentOutcome(current, rating)) {
            IntensityAdjustmentOutcome.Raised -> "Sube los próximos objetivos"
            IntensityAdjustmentOutcome.Lowered -> "Baja los próximos objetivos"
            IntensityAdjustmentOutcome.AtMax -> "Ya está al máximo"
            IntensityAdjustmentOutcome.AtMin -> "Ya está al mínimo"
            IntensityAdjustmentOutcome.Unchanged -> "Mantiene los objetivos actuales"
        }

    override fun intensityRatingPreview(current: IntensityLevel, rating: IntensityRating): String {
        val next = adjustIntensityLevel(current, rating)
        return if (next != current) {
            "Próximos entrenamientos: ${intensityLevelReadout(next)}"
        } else {
            "Los próximos entrenamientos siguen en ${intensityLevelReadout(current)}"
        }
    }

    override fun intensityRecordedLabel(rating: IntensityRating) =
        "Intensidad: ${intensityRatingLabel(rating)}"

    override fun intensityLevelName(level: IntensityLevel) = when (level) {
        IntensityLevel.Level1 -> "Muy suave"
        IntensityLevel.Level2 -> "Suave"
        IntensityLevel.Level3 -> "Ligero"
        IntensityLevel.Level4 -> "Estándar"
        IntensityLevel.Level5 -> "Exigente"
        IntensityLevel.Level6 -> "Intenso"
        IntensityLevel.Level7 -> "Máximo"
    }

    override fun intensityLevelReadout(level: IntensityLevel) =
        "Nivel ${level.number} de ${IntensityLevel.entries.size} — ${intensityLevelName(level)}"

    override fun intensityPrescriptionSummary(level: IntensityLevel): String {
        val repText = when {
            level.repDelta < 0 -> "−${-level.repDelta} reps respecto a la base"
            level.repDelta > 0 -> "+${level.repDelta} reps respecto a la base"
            else -> "Reps estándar"
        }
        return "${level.setsPerExercise} series por ejercicio  ·  $repText"
    }

    override fun intensityExampleTargets(
        level: IntensityLevel,
        routines: List<Routine>,
    ): String {
        val preview = intensityPrescriptionPreview(level, routines)
        val totalSetsText = if (preview.minTotalSets == preview.maxTotalSets) {
            "${setsCount(preview.minTotalSets)} por rutina"
        } else {
            "${preview.minTotalSets}–${preview.maxTotalSets} series por rutina"
        }
        if (preview.targets.isEmpty()) return totalSetsText
        val samples = preview.targets.joinToString(" / ")
        return "$totalSetsText  ·  Objetivos de ejemplo: $samples reps"
    }
}

fun appStrings(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.En -> EnglishStrings
    AppLanguage.Es -> SpanishStrings
}

val LocalAppStrings = compositionLocalOf<AppStrings> { EnglishStrings }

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

fun formatReminderTime(time: ReminderTime): String =
    "%02d:%02d".format(Locale.ROOT, time.hour, time.minute)

fun formatSecondsPerRep(avg: Double, language: AppLanguage = AppLanguage.En): String =
    "%.2f s/rep".format(language.locale, avg)

fun formatWeightInput(weightKg: Double, language: AppLanguage = AppLanguage.En): String {
    require(isValidWeightKg(weightKg))
    val separator = DecimalFormatSymbols.getInstance(language.locale).decimalSeparator
    return BigDecimal.valueOf(weightKg)
        .stripTrailingZeros()
        .toPlainString()
        .replace('.', separator)
}

fun formatWeightKg(weightKg: Double, language: AppLanguage = AppLanguage.En): String =
    "${formatWeightInput(weightKg, language)} ${appStrings(language).weightUnitKg}"

enum class TimestampStyle {
    HistoryCard,
    SessionDetails,
    SetTime,
    SetDateTime,
    ChartShortDate,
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
        TimestampStyle.SetDateTime -> {
            val pattern = when (language) {
                AppLanguage.En -> "MMM d, yyyy  ·  HH:mm:ss"
                AppLanguage.Es -> "d MMM yyyy  ·  HH:mm:ss"
            }
            zoned.format(DateTimeFormatter.ofPattern(pattern, language.locale))
        }
        TimestampStyle.ChartShortDate -> {
            val pattern = when (language) {
                AppLanguage.En -> "MMM d"
                AppLanguage.Es -> "d MMM"
            }
            zoned.format(DateTimeFormatter.ofPattern(pattern, language.locale))
        }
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

fun formatSetTimestamp(
    setStartedAt: Long,
    sessionStartedAt: Long,
    language: AppLanguage = AppLanguage.En,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val sessionDate = Instant.ofEpochMilli(sessionStartedAt).atZone(zone).toLocalDate()
    val setDate = Instant.ofEpochMilli(setStartedAt).atZone(zone).toLocalDate()
    val style = if (setDate != sessionDate) TimestampStyle.SetDateTime else TimestampStyle.SetTime
    return formatTimestamp(setStartedAt, style, language, zone)
}
