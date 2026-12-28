package com.proset.app.data.repository

import com.proset.app.data.local.dao.WorkoutDao
import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.data.local.entity.WorkoutExerciseEntity
import com.proset.app.data.local.entity.WorkoutSetEntity
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.domain.generator.RoutineGenerator
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.model.GeneratedSession
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.WeeklyPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import kotlin.math.roundToInt

data class TodayWorkout(
    val day: WorkoutDayEntity,
    val exercises: List<WorkoutExerciseEntity>,
    val setsByExercise: Map<Long, List<WorkoutSetEntity>>
)

class WorkoutRepository(
    private val dao: WorkoutDao,
    private val prefs: UserPreferencesRepository,
    private val generator: RoutineGenerator = RoutineGenerator()
) {

    fun observeHistory(): Flow<List<WorkoutDayEntity>> = dao.observeHistory()

    fun observeLoads() = dao.observeLoads()

    suspend fun dayOn(date: LocalDate = LocalDate.now()) = dao.getDay(date.toEpochDay())

    suspend fun clearHistory() {
        dao.clearDays()
        dao.clearLoads()
    }

    fun weeklyPlan(config: RoutineConfig): WeeklyPlan = generator.generateWeeklyPlan(config)

    suspend fun clocked(config: RoutineConfig): RoutineConfig {
        val days = dao.getHistory()
        val loads = dao.getLoads()
        val trained = MesoCycle.trainedWeeks(config, days.filter { it.completed }.map { it.epochDay })
        val stall = MesoCycle.stalled(
            config,
            loads.map { MesoCycle.LoadMark(it.exerciseId, it.epochDay, it.loadKg) },
            trained
        )
        return MesoCycle.applyClock(config, trained, stall, hasSessions = days.any { it.completed })
    }

    fun sessionFromLetter(config: RoutineConfig, letter: Char): GeneratedSession? =
        generator.sessionFromLetter(config, letter)

    fun sessionForDay(
        config: RoutineConfig,
        day: java.time.DayOfWeek,
        overrides: Map<java.time.DayOfWeek, Char> = emptyMap()
    ): GeneratedSession? {
        val planned = generator.sessionForDay(config, day)
        val letter = overrides[day] ?: return planned
        if (planned?.letter == 'F') return planned
        val swapped = generator.sessionFromLetter(config, letter) ?: return planned
        return keepDayCardio(planned, swapped)
    }

    private fun keepDayCardio(
        original: GeneratedSession?,
        swapped: GeneratedSession
    ): GeneratedSession {
        val cardio = original?.exercises?.find { it.definition.kind == MovementKind.CARDIO }
            ?: return swapped
        if (swapped.exercises.any { it.definition.kind == MovementKind.CARDIO }) return swapped
        return swapped.copy(exercises = swapped.exercises + cardio)
    }

    suspend fun todayHasProgress(date: LocalDate = LocalDate.now()): Boolean {
        val day = dao.getDay(date.toEpochDay()) ?: return false
        if (day.completed) return true
        return dao.getExercises(day.id).any { exercise ->
            exercise.completed || dao.getSetsOnce(exercise.id).any { it.completed }
        }
    }

    suspend fun replaceTodaySession(
        session: GeneratedSession,
        date: LocalDate = LocalDate.now()
    ) {
        val config = prefs.currentConfig() ?: return
        val existing = dao.getDay(date.toEpochDay())
        if (existing?.completed == true) return
        if (existing != null && todayHasProgress(date)) return
        if (existing != null) dao.deleteDay(existing.id)
        persistSession(date, config, session)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeToday(date: LocalDate = LocalDate.now()): Flow<TodayWorkout?> {
        val epoch = date.toEpochDay()
        return dao.observeDay(epoch).flatMapLatest { day ->
            if (day == null) {
                flowOf(null)
            } else {
                dao.observeExercises(day.id).flatMapLatest { exercises ->
                    if (exercises.isEmpty()) {
                        flowOf(TodayWorkout(day, emptyList(), emptyMap()))
                    } else {
                        dao.observeSetsForExercises(exercises.map { it.id }).map { sets ->
                            TodayWorkout(
                                day = day,
                                exercises = exercises,
                                setsByExercise = sets.groupBy { it.exerciseRowId }
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun ensureTodaySession(date: LocalDate = LocalDate.now()): TodayState {
        val config = prefs.currentConfig() ?: return TodayState.NeedsSetup
        prefs.ensureProgramStart()
        val existing = dao.getDay(date.toEpochDay())
        if (existing != null) return TodayState.Ready
        val catch = prefs.currentCatchUp()
        val week = com.proset.app.domain.learning.DeloadEngine.weekStart(date.toEpochDay())
        val overrides = if (catch.weekStart == week) catch.overrides else emptyMap()
        val session = sessionForDay(clocked(config), date.dayOfWeek, overrides) ?: return TodayState.Rest
        persistSession(date, config, session)
        return TodayState.Ready
    }

    suspend fun regenerateFromConfig(config: RoutineConfig, date: LocalDate = LocalDate.now()) {
        prefs.save(config)
        prefs.clearCatchUp()
        val existing = dao.getDay(date.toEpochDay())
        if (existing?.completed == true) return
        if (existing != null) dao.deleteDay(existing.id)
        val session = sessionForDay(clocked(config), date.dayOfWeek) ?: return
        persistSession(date, config, session)
    }

    suspend fun refreshTodayIfIdle(config: RoutineConfig, date: LocalDate = LocalDate.now()) {
        if (todayHasProgress(date)) return
        val existing = dao.getDay(date.toEpochDay())
        if (existing?.completed == true) return
        if (existing != null) dao.deleteDay(existing.id)
        val session = sessionForDay(clocked(config), date.dayOfWeek) ?: return
        persistSession(date, config, session)
    }

    private suspend fun persistSession(
        date: LocalDate,
        config: RoutineConfig,
        session: GeneratedSession
    ) {
        val dayId = dao.insertDay(
            WorkoutDayEntity(
                epochDay = date.toEpochDay(),
                letter = session.letter.toString(),
                title = session.title,
                subtitle = session.subtitle,
                splitType = config.splitType.name
            )
        )
        session.exercises.forEachIndexed { index, planned ->
            val lastLoad = prefs.nextLoadFor(planned.definition.id) ?: dao.lastLoad(planned.definition.id)
            val exerciseRowId = dao.insertExercise(
                WorkoutExerciseEntity(
                    workoutDayId = dayId,
                    exerciseId = planned.definition.id,
                    name = planned.definition.name,
                    muscleGroup = planned.definition.muscleGroup.name,
                    equipment = planned.definition.equipment,
                    setsCount = planned.sets,
                    reps = planned.reps,
                    restSeconds = planned.restSeconds,
                    technique = planned.technique?.name,
                    pairedExerciseId = planned.pairedExerciseId,
                    notes = planned.notes,
                    gifUri = planned.definition.assetGifUri,
                    executionTips = planned.definition.executionTips,
                    sortOrder = index
                )
            )
            val sets = (1..planned.sets).map { setIndex ->
                WorkoutSetEntity(
                    exerciseRowId = exerciseRowId,
                    setIndex = setIndex,
                    targetReps = planned.reps,
                    loadKg = lastLoad
                )
            }
            dao.insertSets(sets)
        }
    }

    suspend fun clockForToday(restLeft: Int = 0): WorkoutClock.Estimate? {
        val day = dao.getDay(LocalDate.now().toEpochDay()) ?: return null
        val items = dao.getExercises(day.id)
        val slots = items.flatMap { exercise ->
            val muscle = runCatching { MuscleGroup.valueOf(exercise.muscleGroup) }
                .getOrDefault(MuscleGroup.CHEST)
            val sets = dao.getSetsOnce(exercise.id)
            if (sets.isEmpty()) {
                List(exercise.setsCount.coerceAtLeast(1)) {
                    WorkoutClock.slotFromCatalog(
                        exerciseId = exercise.exerciseId,
                        muscle = muscle,
                        reps = exercise.reps,
                        restSeconds = exercise.restSeconds,
                        done = exercise.completed
                    )
                }
            } else {
                sets.map { set ->
                    WorkoutClock.slotFromCatalog(
                        exerciseId = exercise.exerciseId,
                        muscle = muscle,
                        reps = set.targetReps.ifBlank { exercise.reps },
                        restSeconds = exercise.restSeconds,
                        done = set.completed
                    )
                }
            }
        }
        return WorkoutClock.estimate(slots, restLeft)
    }

    suspend fun toggleSet(setId: Long) {
        val set = dao.getSet(setId) ?: return
        val completing = !set.completed
        dao.updateSet(set.copy(completed = completing))
        if (completing) recordSetLoad(set)
        syncExerciseCompletion(set.exerciseRowId)
        dao.getExercise(set.exerciseRowId)?.let { maybeFinishDay(it.workoutDayId) }
    }

    private suspend fun recordSetLoad(set: WorkoutSetEntity) {
        val kg = set.loadKg ?: return
        if (kg <= 0f) return
        val exercise = dao.getExercise(set.exerciseRowId) ?: return
        dao.insertLoad(
            LoadHistoryEntity(
                exerciseId = exercise.exerciseId,
                epochDay = LocalDate.now().toEpochDay(),
                loadKg = kg,
                reps = set.targetReps
            )
        )
    }

    suspend fun copyLoadToRemaining(exerciseRowId: Long, loadKg: Float?) {
        if (loadKg == null || loadKg <= 0f) return
        dao.getSetsOnce(exerciseRowId).filter { !it.completed }.forEach { set ->
            dao.updateSet(set.copy(loadKg = loadKg))
        }
    }

    suspend fun replaceExercise(exerciseRowId: Long, newExerciseId: String) {
        val row = dao.getExercise(exerciseRowId) ?: return
        if (row.completed) return
        val def = ExerciseCatalog.get(newExerciseId) ?: return
        val used = dao.getExercises(row.workoutDayId).map { it.exerciseId }.toSet() - row.exerciseId
        if (def.id in used) return
        dao.updateExercise(
            row.copy(
                exerciseId = def.id,
                name = def.name,
                muscleGroup = def.muscleGroup.name,
                equipment = def.equipment,
                gifUri = def.assetGifUri,
                executionTips = def.executionTips,
                notes = def.staffNote.ifBlank { "Troca porque o aparelho estava ocupado. Mesmo foco muscular." },
                completed = false
            )
        )
        val lastLoad = prefs.nextLoadFor(def.id) ?: dao.lastLoad(def.id)
        dao.getSetsOnce(exerciseRowId).forEach { set ->
            dao.updateSet(set.copy(completed = false, loadKg = lastLoad))
        }
    }

    suspend fun completeExercise(exerciseRowId: Long) {
        dao.completeExerciseSets(exerciseRowId)
        dao.getExercise(exerciseRowId)?.let {
            dao.updateExercise(it.copy(completed = true))
            maybeFinishDay(it.workoutDayId)
        }
    }

    suspend fun applyDeloadLoads(dayId: Long, factor: Float = 0.5f) {
        val exercises = dao.getExercises(dayId)
        for (exercise in exercises) {
            val sets = dao.getSetsOnce(exercise.id)
            val ref = sets.mapNotNull { it.loadKg }.maxOrNull()
                ?: dao.lastLoad(exercise.exerciseId)
                ?: continue
            val next = ((ref * factor * 2f).roundToInt() / 2f).coerceAtLeast(0.5f)
            sets.filter { !it.completed }.forEach { set ->
                dao.updateSet(set.copy(loadKg = next))
            }
        }
    }

    suspend fun updateLoad(setId: Long, loadKg: Float?) {
        val set = dao.getSet(setId) ?: return
        dao.updateSet(set.copy(loadKg = loadKg))
    }

    suspend fun reopenWorkout(dayId: Long): Int {
        val day = dao.getDayById(dayId) ?: return 0
        dao.updateDay(day.copy(completed = false, finishedAtMillis = null))
        val exercises = dao.getExercises(dayId)
        exercises.asReversed().forEachIndexed { reverseIndex, exercise ->
            val lastDone = dao.getSetsOnce(exercise.id).lastOrNull { it.completed } ?: return@forEachIndexed
            dao.updateSet(lastDone.copy(completed = false))
            dao.updateExercise(exercise.copy(completed = false))
            return exercises.lastIndex - reverseIndex
        }
        return (exercises.size - 1).coerceAtLeast(0)
    }

    suspend fun reopenExercise(exerciseRowId: Long) {
        dao.getSetsOnce(exerciseRowId).forEach { set ->
            dao.updateSet(set.copy(completed = false))
        }
        dao.getExercise(exerciseRowId)?.let { exercise ->
            dao.updateExercise(exercise.copy(completed = false))
            val day = dao.getDayById(exercise.workoutDayId) ?: return
            if (day.completed) {
                dao.updateDay(day.copy(completed = false, finishedAtMillis = null))
            }
        }
    }

    suspend fun finishWorkout(dayId: Long) {
        val day = dao.getDayById(dayId) ?: return
        dao.updateDay(
            day.copy(
                completed = true,
                finishedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private suspend fun maybeFinishDay(dayId: Long) {
        val exercises = dao.getExercises(dayId)
        val allDone = exercises.isNotEmpty() && exercises.all { it.completed }
        val day = dao.getDayById(dayId) ?: return
        if (allDone && !day.completed) {
            finishWorkout(dayId)
        } else if (!allDone && day.completed) {
            dao.updateDay(day.copy(completed = false, finishedAtMillis = null))
        }
    }

    private suspend fun syncExerciseCompletion(exerciseRowId: Long) {
        val sets = dao.getSetsOnce(exerciseRowId)
        val allDone = sets.isNotEmpty() && sets.all { it.completed }
        dao.getExercise(exerciseRowId)?.let { dao.updateExercise(it.copy(completed = allDone)) }
    }

    sealed interface TodayState {
        data object NeedsSetup : TodayState
        data object Rest : TodayState
        data object Ready : TodayState
    }
}
