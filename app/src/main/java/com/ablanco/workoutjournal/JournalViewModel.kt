package com.ablanco.workoutjournal

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JournalApp : Application() {
    val database by lazy {
        Room.databaseBuilder(this, JournalDatabase::class.java, "journal.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
    }
    val settingsStore: SettingsStore by lazy { SharedPrefsSettingsStore(this) }
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        DailyReminders.ensureChannel(this, settingsStore.load().language)
    }
}

enum class Screen { Plan, Workout, History, Details, Settings }

class JournalViewModel internal constructor(
    private val dao: SessionDao,
    private val savedState: SavedStateHandle,
    private val scope: CoroutineScope? = null,
    autoLoad: Boolean = true,
    private val now: () -> Moment = { Moment(System.currentTimeMillis(), SystemClock.elapsedRealtime()) },
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val settingsStore: SettingsStore = InMemorySettingsStore(),
    private val onSettingsChanged: (previous: AppSettings, updated: AppSettings) -> Unit = { _, _ -> },
) : ViewModel() {
    var active by mutableStateOf<WorkoutSession?>(null)
        private set
    var history by mutableStateOf<List<WorkoutSession>>(emptyList())
        private set
    var screen by mutableStateOf(Screen.Plan)
        private set
    var selected by mutableStateOf<WorkoutSession?>(null)
        private set
    var guide by mutableStateOf(savedState.get<String>(GUIDE_STATE_KEY)?.let(::exerciseGuide))
        private set
    private var pendingRatingSessionId by mutableStateOf(savedState.get<Long>(PENDING_RATING_SESSION_KEY))
    val pendingRatingSession: WorkoutSession?
        get() = pendingRatingSessionId?.let { id ->
            history.firstOrNull { it.id == id && it.intensityRating == null }
        }
    var settings by mutableStateOf(settingsStore.load())
        private set
    var loaded by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set
    val currentZone: ZoneId get() = zone()

    init {
        if (guide == null && savedState.contains(GUIDE_STATE_KEY)) {
            savedState.remove<String>(GUIDE_STATE_KEY)
        }
        if (autoLoad) reload()
    }

    fun reload() = runOperation { loadSessions() }

    private suspend fun loadSessions() {
        val sessions = dao.sessions()
        active = sessions.firstOrNull { it.duration == null }
        history = sessions.filter { it.duration != null }
        val pending = pendingRatingSessionId?.let { id ->
            history.firstOrNull { it.id == id && it.intensityRating == null }
        }
        if (active == null && pending != null) {
            selected = pending
            screen = Screen.Details
        } else {
            updatePendingRating(null)
            screen = if (active == null) Screen.Plan else Screen.Workout
        }
        loaded = true
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val previous = settings
        val updated = transform(previous)
        if (updated == previous) return
        settingsStore.save(updated)
        settings = updated
        onSettingsChanged(previous, updated)
    }

    fun setLanguage(language: AppLanguage) {
        updateSettings { it.copy(language = language) }
    }

    fun setTrainingDays(days: Set<java.time.DayOfWeek>) {
        if (days.isEmpty()) return
        updateSettings { it.copy(trainingDays = days) }
    }

    fun toggleTrainingDay(day: java.time.DayOfWeek) {
        val current = settings.trainingDays
        val updated = if (day in current) {
            if (current.size <= 1) return
            current - day
        } else {
            current + day
        }
        setTrainingDays(updated)
    }

    fun setReminderTimes(times: Set<ReminderTime>) {
        val valid = normalizeReminderTimes(times).toSet()
        updateSettings { it.copy(reminderTimes = valid) }
    }

    fun addReminderTime(time: ReminderTime) {
        setReminderTimes(settings.reminderTimes + time)
    }

    fun removeReminderTime(time: ReminderTime) {
        setReminderTimes(settings.reminderTimes - time)
    }

    fun setIntensityLevel(level: IntensityLevel) {
        updateSettings { it.copy(intensityLevel = level) }
    }

    fun resetIntensityLevel() {
        setIntensityLevel(IntensityLevel.DEFAULT)
    }

    private fun updateGuide(next: ExerciseGuide?) {
        guide = next
        if (next == null) {
            savedState.remove<String>(GUIDE_STATE_KEY)
        } else {
            savedState[GUIDE_STATE_KEY] = next.exerciseName
        }
    }

    private fun updatePendingRating(sessionId: Long?) {
        pendingRatingSessionId = sessionId
        if (sessionId == null) {
            savedState.remove<Long>(PENDING_RATING_SESSION_KEY)
        } else {
            savedState[PENDING_RATING_SESSION_KEY] = sessionId
        }
    }

    fun navigate(destination: Screen) {
        if (!busy) {
            updateGuide(null)
            updatePendingRating(null)
            screen = destination
        }
    }

    fun openGuide(exercise: Exercise) {
        if (busy) return
        updateGuide(exercise.guide())
    }

    fun closeGuide() {
        updateGuide(null)
    }

    fun showDetails(session: WorkoutSession) {
        if (busy) return
        updatePendingRating(null)
        openDetails(session)
    }

    private fun openDetails(session: WorkoutSession) {
        updateGuide(null)
        selected = session
        screen = Screen.Details
    }

    fun resume() {
        if (busy || active == null) return
        navigate(Screen.Workout)
    }

    fun start(routine: Routine) {
        if (busy) return
        val started = now()
        val today = Instant.ofEpochMilli(started.wallMillis).atZone(zone()).toLocalDate()
        val monday = today.monday()
        val current = active
        if (current != null) {
            if (current.isFor(routine, monday)) {
                navigate(Screen.Workout)
            }
            return
        }
        val scheduled = routineFor(today, settings.trainingDays, settings.intensityLevel)
        if (scheduled?.id != routine.id) return
        save(
            null,
            WorkoutSession(
                routine = scheduled,
                monday = monday.toString(),
                startedAt = started.wallMillis,
                startedElapsed = started.elapsedMillis,
                plannedDay = today.dayOfWeek.name,
            ),
        )
    }

    fun startSet(session: WorkoutSession) = save(session, session.startSet(now()))
    fun finishSet(session: WorkoutSession) = save(session, session.finishSet(now().elapsedMillis))
    fun confirm(session: WorkoutSession, reps: Int, weightKg: Double? = null) =
        save(session, session.confirm(reps, weightKg))
    fun finish(session: WorkoutSession) = save(session, session.finish(now().elapsedMillis))

    fun rateSession(sessionId: Long, rating: IntensityRating) {
        if (busy) return
        val target = history.firstOrNull { it.id == sessionId && it.intensityRating == null } ?: return
        runOperation {
            val updated = dao.recordIntensityRating(target.id, rating)
            if (updated > 0) {
                val rated = target.copy(intensityRating = rating)
                history = history.map { if (it.id == target.id) rated else it }
                if (selected?.id == target.id) {
                    selected = rated
                }
                updateSettings { current ->
                    current.copy(intensityLevel = adjustIntensityLevel(current.intensityLevel, rating))
                }
                if (pendingRatingSessionId == target.id) {
                    updatePendingRating(null)
                }
            } else {
                loadSessions()
            }
        }
    }

    fun skipRating() {
        if (busy) return
        updatePendingRating(null)
    }

    fun deleteHistorySession(session: WorkoutSession) {
        if (busy || session.duration == null) return
        runOperation {
            dao.deleteHistorySession(session.id)
            history = history.filterNot { it.id == session.id }
            if (pendingRatingSessionId == session.id) {
                updatePendingRating(null)
            }
            if (selected?.id == session.id) {
                selected = null
                if (screen == Screen.Details) {
                    screen = Screen.History
                }
            }
        }
    }

    private fun save(previous: WorkoutSession?, next: WorkoutSession) = runOperation {
        updateGuide(null)
        val saved = dao.save(previous, next)
        when {
            saved == null -> loadSessions()
            saved.duration == null -> {
                updatePendingRating(null)
                active = saved
                screen = Screen.Workout
            }
            else -> {
                active = null
                history = listOf(saved) + history
                openDetails(saved)
                updatePendingRating(saved.id)
            }
        }
    }

    private fun runOperation(operation: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = false
        (scope ?: viewModelScope).launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = true
                runCatching { android.util.Log.e("Journal", "Storage operation failed", failure) }
            } finally {
                busy = false
            }
        }
    }

    fun dismissError() {
        error = false
    }

    companion object {
        internal const val GUIDE_STATE_KEY = "open_guide_exercise"
        internal const val PENDING_RATING_SESSION_KEY = "pending_rating_session_id"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as JournalApp
                JournalViewModel(
                    dao = app.database.sessions(),
                    savedState = createSavedStateHandle(),
                    settingsStore = app.settingsStore,
                    onSettingsChanged = { previous, updated ->
                        if (previous.language != updated.language) {
                            DailyReminders.ensureChannel(app, updated.language)
                        }
                        if (previous.reminderTimes != updated.reminderTimes) {
                            DailyReminders.syncAsync(app, forceReschedule = true)
                        }
                    },
                )
            }
        }
    }
}
