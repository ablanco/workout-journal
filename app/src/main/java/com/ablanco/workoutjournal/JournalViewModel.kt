package com.ablanco.workoutjournal

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class JournalApp : Application() {
    val database by lazy {
        Room.databaseBuilder(this, JournalDatabase::class.java, "journal.db").build()
    }
}

enum class Screen { Plan, Workout, History, Details }

class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as JournalApp).database.sessions()
    var active by mutableStateOf<WorkoutSession?>(null)
        private set
    var history by mutableStateOf<List<WorkoutSession>>(emptyList())
        private set
    var screen by mutableStateOf(Screen.Plan)
        private set
    var selected by mutableStateOf<WorkoutSession?>(null)
        private set
    var guide by mutableStateOf<ExerciseGuide?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set

    init {
        reload()
    }

    fun reload() = runOperation { loadSessions() }

    private suspend fun loadSessions() {
        val sessions = dao.sessions()
        active = sessions.firstOrNull { it.duration == null }
        history = sessions.filter { it.duration != null }
        screen = if (active == null) Screen.Plan else Screen.Workout
        loaded = true
    }

    fun navigate(destination: Screen) {
        if (!busy) {
            guide = null
            screen = destination
        }
    }

    fun openGuide(exercise: Exercise) {
        guide = exercise.guide()
    }

    fun closeGuide() {
        guide = null
    }

    fun showDetails(session: WorkoutSession) {
        guide = null
        selected = session
        screen = Screen.Details
    }

    fun start() {
        if (active != null) {
            navigate(Screen.Workout)
            return
        }
        val now = moment()
        val date = Instant.ofEpochMilli(now.wallMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        save(null, WorkoutSession(
            routine = fullBody,
            monday = date.monday().toString(),
            startedAt = now.wallMillis,
            startedElapsed = now.elapsedMillis,
        ))
    }

    private fun moment() = Moment(System.currentTimeMillis(), SystemClock.elapsedRealtime())

    fun startSet(session: WorkoutSession) = save(session, session.startSet(moment()))
    fun finishSet(session: WorkoutSession) = save(session, session.finishSet(SystemClock.elapsedRealtime()))
    fun confirm(session: WorkoutSession, reps: Int) = save(session, session.confirm(reps))
    fun finish(session: WorkoutSession) = save(session, session.finish(SystemClock.elapsedRealtime()))

    private fun save(previous: WorkoutSession?, next: WorkoutSession) = runOperation {
        val saved = dao.save(previous, next)
        when {
            saved == null -> loadSessions()
            saved.duration == null -> {
                active = saved
                screen = Screen.Workout
            }
            else -> {
                active = null
                history = listOf(saved) + history
                showDetails(saved)
            }
        }
    }

    private fun runOperation(operation: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = false
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.e("Journal", "Storage operation failed", failure)
                error = true
            } finally {
                busy = false
            }
        }
    }

    fun dismissError() {
        error = false
    }
}
