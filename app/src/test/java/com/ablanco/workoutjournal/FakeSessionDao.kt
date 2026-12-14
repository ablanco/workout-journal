package com.ablanco.workoutjournal

import kotlinx.coroutines.CompletableDeferred

internal class FakeSessionDao(
    initialSessions: List<WorkoutSession> = emptyList(),
) : SessionDao() {
    private val stored = initialSessions.toMutableList()
    var saveGate: CompletableDeferred<Unit>? = null
    var saveCalls: Int = 0
        private set

    override suspend fun sessions(): List<WorkoutSession> = stored.toList()

    override suspend fun active(): WorkoutSession? = stored.firstOrNull { it.duration == null }

    override suspend fun insert(session: WorkoutSession): Long {
        val id = (stored.maxOfOrNull { it.id } ?: 0L) + 1L
        stored.add(0, session.copy(id = id))
        return id
    }

    override suspend fun update(session: WorkoutSession) {
        val index = stored.indexOfFirst { it.id == session.id }
        if (index >= 0) stored[index] = session
    }

    override suspend fun save(previous: WorkoutSession?, next: WorkoutSession): WorkoutSession? {
        saveCalls += 1
        saveGate?.await()
        return super.save(previous, next)
    }
}
