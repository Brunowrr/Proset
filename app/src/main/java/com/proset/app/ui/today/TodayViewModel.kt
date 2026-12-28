package com.proset.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proset.app.ProSetApplication
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.TodayWorkout
import com.proset.app.data.repository.WorkoutRepository
import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.catalog.ExerciseDemos
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.domain.learning.CatchUpAdvice
import com.proset.app.domain.learning.CatchUpEngine
import com.proset.app.domain.learning.DeloadAdvice
import com.proset.app.domain.learning.DeloadEngine
import com.proset.app.domain.learning.HoldClock
import com.proset.app.domain.learning.ProximityCoach
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.model.AdvancedTechnique
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.EquipmentKind
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.screening.RecoveryAnalyst
import com.proset.app.platform.CoachLines
import com.proset.app.platform.CoachVoice
import com.proset.app.platform.RestCue
import com.proset.app.platform.notify.RestTimerNotification
import com.proset.app.platform.work.RestTimerWorker
import com.proset.app.widget.WidgetBridge
import com.proset.app.widget.WidgetBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SetUi(
    val id: Long,
    val index: Int,
    val reps: String,
    val loadKg: String,
    val done: Boolean
)

data class SwapOption(
    val id: String,
    val name: String,
    val equipment: String,
    val reason: String
)

data class ExerciseUi(
    val rowId: Long,
    val exerciseId: String,
    val name: String,
    val muscle: MuscleGroup,
    val muscleLabel: String,
    val equipment: String,
    val restSeconds: Int,
    val technique: AdvancedTechnique?,
    val pairedExerciseId: String? = null,
    val gifUri: String,
    val demo: com.proset.app.domain.model.ExerciseDemo,
    val tips: String,
    val notes: String,
    val formCues: List<String>,
    val sets: List<SetUi>,
    val allDone: Boolean,
    val swaps: List<SwapOption> = emptyList(),
    val usesBar: Boolean = false
)

data class TodayUiState(
    val loading: Boolean = true,
    val needsSetup: Boolean = false,
    val restDay: Boolean = false,
    val dateLabel: String = "",
    val splitLetter: String = "",
    val title: String = "",
    val subtitle: String = "",
    val focusLabel: String = "",
    val bodyLabel: String = "",
    val coachLine: String = "",
    val exercises: List<ExerciseUi> = emptyList(),
    val currentIndex: Int = 0,
    val workoutFinished: Boolean = false,
    val finishedAtLabel: String = "",
    val dayId: Long = 0,
    val autoRest: Boolean = true,
    val resting: Boolean = false,
    val restLeft: Int = 0,
    val restTotal: Int = 90,
    val restPaused: Boolean = false,
    val showTechniqueInfo: Boolean = false,
    val recovery: RecoveryAnalyst.Report? = null,
    val stampTitle: String? = null,
    val stampSub: String? = null,
    val barKg: Float = 20f,
    val deload: DeloadAdvice? = null,
    val catchUp: CatchUpAdvice? = null,
    val duration: WorkoutClock.Estimate? = null,
    val lastSetOfSession: Boolean = false,
    val proximityEnabled: Boolean = true,
    val askFeelEnabled: Boolean = true,
    val cardioWeekLine: String = "",
    val fichaCycle: com.proset.app.domain.catalog.MesoCycle.CycleAdvice? = null,
    val nextTrainWhen: String = "",
    val nextTrainSession: String = "",
    val nextTrainWait: String = "",
    val feelAsk: com.proset.app.domain.learning.SetReaction.Ask? = null,
    val reactNotice: com.proset.app.domain.learning.SetReaction.Notice? = null,
    val weekRecap: com.proset.app.domain.learning.WeekStaff.Recap? = null,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val waterGlassMl: Int = 250
) {
    val doneCount: Int get() = exercises.count { it.allDone }
    val totalCount: Int get() = exercises.size
    val progress: Float get() = if (totalCount == 0) 0f else doneCount / totalCount.toFloat()
    val current: ExerciseUi? get() = exercises.getOrNull(currentIndex)
    val currentSet: SetUi? get() = current?.sets?.firstOrNull { !it.done }
}

class TodayViewModel(
    private val repository: WorkoutRepository,
    private val dietRepository: com.proset.app.data.repository.DietRepository,
    private val preferences: UserPreferencesRepository,
    private val restCue: RestCue,
    private val coachVoice: CoachVoice
) : ViewModel() {

    private val bootstrap = MutableStateFlow(true)
    private val resting = MutableStateFlow(false)
    private val restLeft = MutableStateFlow(0)
    private val restTotal = MutableStateFlow(90)
    private val restPaused = MutableStateFlow(false)
    private val explain = MutableStateFlow(false)
    private val pickedIndex = MutableStateFlow<Int?>(null)
    private val stamp = MutableStateFlow<Pair<String, String>?>(null)
    private val deload = MutableStateFlow<DeloadAdvice?>(null)
    private val catchUp = MutableStateFlow<CatchUpAdvice?>(null)
    private val fichaCycle = MutableStateFlow<MesoCycle.CycleAdvice?>(null)
    private val feelAsk = MutableStateFlow<com.proset.app.domain.learning.SetReaction.Ask?>(null)
    private val reactNotice = MutableStateFlow<com.proset.app.domain.learning.SetReaction.Notice?>(null)
    private val weekRecap = MutableStateFlow<com.proset.app.domain.learning.WeekStaff.Recap?>(null)
    private var pendingStamp: Pair<String, String>? = null
    private var pendingRestAfterFeel: Int? = null
    private var restJob: Job? = null
    private var reactJob: Job? = null

    val uiState: StateFlow<TodayUiState> = combine(
        repository.observeToday(),
        preferences.config,
        bootstrap,
        resting,
        restLeft
    ) { workout, config, loading, isResting, left ->
        Triple(workout, config, loading) to (isResting to left)
    }.combine(combine(restTotal, explain, pickedIndex, restPaused, stamp) { total, open, pick, paused, mark ->
        RestBits(total, open, pick, paused, mark)
    }) { main, extra ->
        val (triple, restPair) = main
        val (workout, config, loading) = triple
        val (isResting, left) = restPair
        val today = LocalDate.now()
        val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("pt", "BR")))
            .replaceFirstChar { it.titlecase(Locale("pt", "BR")) }
        when {
            config == null -> TodayUiState(loading = false, needsSetup = true, dateLabel = dateLabel)
            workout == null && !loading -> {
                val plan = repository.weeklyPlan(config)
                val week = CardioPlanner.weekLine(plan)
                val next = nextTrainNotice(today, plan)
                TodayUiState(
                    loading = false, restDay = true, dateLabel = dateLabel,
                    focusLabel = config.focus.label, bodyLabel = config.bodyProfile.label,
                    cardioWeekLine = week,
                    coachLine = "Hoje não tem treino.",
                    nextTrainWhen = next.first,
                    nextTrainSession = next.second,
                    nextTrainWait = next.third
                )
            }
            workout == null -> TodayUiState(loading = true, dateLabel = dateLabel)
            else -> workout.toUi(dateLabel, config, isResting, left, extra.total, extra.explain, extra.pick, extra.paused, extra.stamp)
        }
    }.combine(deload) { ui, advice ->
        ui.copy(deload = advice)
    }.combine(catchUp) { ui, advice ->
        ui.copy(catchUp = advice)
    }.combine(fichaCycle) { ui, cycle ->
        ui.copy(fichaCycle = cycle)
    }.combine(preferences.proximityEnabled) { ui, prox ->
        ui.copy(proximityEnabled = prox)
    }.combine(preferences.askFeelEnabled) { ui, askOn ->
        ui.copy(askFeelEnabled = askOn)
    }.combine(feelAsk) { ui, ask ->
        ui.copy(feelAsk = ask)
    }.combine(reactNotice) { ui, note ->
        ui.copy(reactNotice = note)
    }.combine(weekRecap) { ui, recap ->
        ui.copy(weekRecap = recap)
    }.combine(preferences.waterToday) { ui, ml ->
        ui.copy(waterMl = ml)
    }.combine(preferences.waterGlassMl) { ui, glass ->
        ui.copy(waterGlassMl = glass)
    }.combine(preferences.config) { ui, config ->
        val training = config != null && LocalDate.now().dayOfWeek in config.trainingDays
        ui.copy(waterGoalMl = com.proset.app.domain.nutrition.WaterGoal.milliliters(config?.weightKg ?: 75f, training))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    init {
        viewModelScope.launch {
            repository.ensureTodaySession()
            restoreRestClock()
            bootstrap.value = false
        }
        viewModelScope.launch { preferences.ensureWaterRollover() }
        viewModelScope.launch {
            combine(
                repository.observeHistory(),
                dietRepository.foodLogs,
                preferences.weighIns,
                preferences.config
            ) { days, food, marks, config ->
                if (config == null) return@combine null
                com.proset.app.domain.learning.WeekStaff.recap(
                    trainingDays = config.trainingDays,
                    trainedEpochDays = days.filter { it.completed }.map { it.epochDay },
                    foodEpochDays = food.map { it.epochDay },
                    marks = marks,
                    weekendOnly = true,
                    nutritionEnabled = config.nutritionEnabled
                ).takeIf { it.show }
            }.collect { weekRecap.value = it }
        }
        viewModelScope.launch {
            combine(
                repository.observeHistory(),
                repository.observeLoads(),
                preferences.deloadAppliedWeek,
                preferences.deloadSnoozedWeek
            ) { days, loads, applied, snoozed ->
                DeloadEngine.advise(days, loads, appliedWeekStart = applied, snoozedWeekStart = snoozed)
            }.collect { deload.value = it }
        }
        viewModelScope.launch {
            combine(
                repository.observeHistory(),
                repository.observeLoads(),
                preferences.config,
                preferences.fichaCycleSnoozeWeek,
                preferences.fichaSeenBlock
            ) { days, loads, config, snooze, seen ->
                if (config == null) return@combine null
                val clocked = MesoCycle.clockFromHistory(
                    config,
                    days.filter { it.completed }.map { it.epochDay },
                    loads.map { MesoCycle.LoadMark(it.exerciseId, it.epochDay, it.loadKg) }
                )
                MesoCycle.advise(clocked, snoozedWeekStart = snooze, seenSwapBlock = seen)
                    .takeIf { it.show }
            }.collect { fichaCycle.value = it }
        }
        viewModelScope.launch {
            combine(
                repository.observeHistory(),
                repository.observeLoads(),
                preferences.config,
                repository.observeToday(),
                preferences.catchUp
            ) { days, loads, config, workout, resolved ->
                if (config == null) return@combine null
                val clocked = MesoCycle.clockFromHistory(
                    config,
                    days.filter { it.completed }.map { it.epochDay },
                    loads.map { MesoCycle.LoadMark(it.exerciseId, it.epochDay, it.loadKg) }
                )
                val progress = workout?.setsByExercise?.values?.any { sets -> sets.any { it.completed } } == true
                CatchUpEngine.advise(
                    config = clocked,
                    plan = repository.weeklyPlan(clocked),
                    history = days,
                    resolved = resolved,
                    todayHasProgress = progress,
                    todayCompleted = workout?.day?.completed == true
                )
            }.collect { catchUp.value = it }
        }
        viewModelScope.launch {
            preferences.askFeelEnabled.collect { on ->
                if (!on && feelAsk.value != null) {
                    feelAsk.value = null
                    resumeAfterFeel()
                }
            }
        }
    }

    fun confirmOk(rawLoad: String = "") {
        val state = uiState.value
        val set = state.currentSet ?: return
        val exercise = state.current ?: return
        val remaining = exercise.sets.count { !it.done }
        val kgRaw = rawLoad.ifBlank { set.loadKg }
        viewModelScope.launch {
            val kg = kgRaw.replace(",", ".").toFloatOrNull()
            repository.updateLoad(set.id, kg)
            repository.copyLoadToRemaining(exercise.rowId, kg)
            repository.toggleSet(set.id)
            WidgetBridge.refresh()
            restCue.alertSetComplete(preferences.currentSound())
            val moreSetsHere = remaining > 1
            val moreExercises = state.exercises.any { it.rowId != exercise.rowId && !it.allDone }
            val cardio = exercise.muscle == MuscleGroup.CARDIO
            val loads = repository.observeLoads().first()
            val peaks = com.proset.app.domain.learning.SetReaction.sessionPeaks(
                loads, exercise.exerciseId, LocalDate.now().toEpochDay()
            )
            val lastHere = !moreSetsHere
            val askOn = preferences.askFeelEnabled.first()
            val shouldAsk = lastHere && kg != null && kg > 0f && !cardio && askOn
            if (!shouldAsk) {
                com.proset.app.domain.learning.SetReaction.notice(
                    exercise.name, kg, peaks, lastHere
                )?.let { pulseNotice(it) }
            }
            if (shouldAsk) {
                feelAsk.value = com.proset.app.domain.learning.SetReaction.Ask(
                    exerciseId = exercise.exerciseId,
                    name = exercise.name,
                    kg = kg,
                    bar = exercise.usesBar
                )
            }
            val pair = state.exercises.find { it.exerciseId == exercise.pairedExerciseId }
            val pairSet = if (exercise.technique == AdvancedTechnique.BI_SET && pair != null)
                pair.sets.firstOrNull { it.index == set.index && !it.done }
            else null
            if (pair != null && pairSet != null) {
                feelAsk.value = null
                pendingRestAfterFeel = null
                pickedIndex.value = state.exercises.indexOfFirst { it.rowId == pair.rowId }.takeIf { it >= 0 }
                pulseNotice(
                    com.proset.app.domain.learning.SetReaction.Notice(
                        "Bi-set",
                        "Segue ${pair.name}, sem pausa."
                    )
                )
                return@launch
            }
            if (!moreSetsHere && moreExercises) {
                pickedIndex.value = null
                val done = state.doneCount + 1
                pendingStamp = "${exercise.name} fechado" to "$done de ${state.totalCount} exercícios"
                if (shouldAsk) {
                    pendingRestAfterFeel = exercise.restSeconds
                    return@launch
                }
                startRest(exercise.restSeconds)
            } else if (moreSetsHere) {
                startRest(exercise.restSeconds)
            }
        }
    }

    fun rateFeel(feel: com.proset.app.domain.learning.SetReaction.Feel) {
        val ask = feelAsk.value ?: return
        viewModelScope.launch {
            val next = com.proset.app.domain.learning.SetReaction.applyFeel(ask.kg, feel, ask.bar)
            preferences.setNextLoad(ask.exerciseId, next)
            feelAsk.value = null
            val head = when (feel) {
                com.proset.app.domain.learning.SetReaction.Feel.LIGHT -> "Próxima sobe"
                com.proset.app.domain.learning.SetReaction.Feel.ON_POINT -> "Carga mantida"
                com.proset.app.domain.learning.SetReaction.Feel.HEAVY -> "Próxima alivia"
            }
            pulseNotice(
                com.proset.app.domain.learning.SetReaction.Notice(
                    head,
                    "${ask.name} · ${com.proset.app.domain.learning.SetReaction.fmtKg(next)} kg."
                )
            )
            resumeAfterFeel()
        }
    }

    fun skipFeel() {
        if (feelAsk.value == null) return
        feelAsk.value = null
        resumeAfterFeel()
    }

    fun setAskFeel(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateAskFeel(enabled)
            if (!enabled && feelAsk.value != null) {
                feelAsk.value = null
                resumeAfterFeel()
            }
        }
    }

    fun addWater() {
        viewModelScope.launch {
            preferences.addWaterGlass()
            WidgetBridge.refresh()
        }
    }

    private fun resumeAfterFeel() {
        val rest = pendingRestAfterFeel
        pendingRestAfterFeel = null
        if (rest != null) startRest(rest)
    }

    private fun pulseNotice(note: com.proset.app.domain.learning.SetReaction.Notice) {
        reactJob?.cancel()
        reactNotice.value = note
        reactJob = viewModelScope.launch {
            delay(4200)
            if (reactNotice.value == note) reactNotice.value = null
        }
    }

    fun startRest(seconds: Int) {
        if (!uiState.value.autoRest || seconds < 20) {
            finishRestOrStamp()
            return
        }
        restJob?.cancel()
        restPaused.value = false
        restTotal.value = seconds.coerceAtLeast(15)
        restLeft.value = restTotal.value
        resting.value = true
        armRestAlert(restTotal.value)
        persistRestClock()
        restJob = viewModelScope.launch {
            while (restLeft.value > 0) {
                delay(1000)
                if (!restPaused.value) {
                    restLeft.value = restLeft.value - 1
                    persistRestClock()
                }
            }
            if (resting.value && restLeft.value <= 0) {
                restCue.alertRestOver(preferences.currentSound())
                clearRestWorker()
                if (preferences.restAlertEnabled()) {
                    restNotify { RestTimerNotification.alertFinished(it, nextRestHint()) }
                } else {
                    restNotify { RestTimerNotification.dismiss(it) }
                }
                finishRestOrStamp()
            }
        }
    }

    fun skipRest() {
        restJob?.cancel()
        clearRestWorker()
        viewModelScope.launch { preferences.clearRest() }
        restNotify { RestTimerNotification.dismiss(it) }
        finishRestOrStamp(announce = true)
    }

    private fun finishRestOrStamp(announce: Boolean = true) {
        resting.value = false
        restPaused.value = false
        restLeft.value = 0
        viewModelScope.launch { preferences.clearRest() }
        val mark = pendingStamp
        pendingStamp = null
        if (announce) announceNext()
        if (mark == null) return
        viewModelScope.launch {
            stamp.value = mark
            delay(1100)
            stamp.value = null
        }
    }

    private fun announceNext() {
        viewModelScope.launch {
            if (!preferences.voiceCoachEnabled()) return@launch
            delay(400)
            val state = uiState.value
            val exercise = state.current ?: return@launch
            val set = state.currentSet ?: return@launch
            val timed = exercise.muscle == MuscleGroup.CARDIO ||
                exercise.restSeconds == 0 ||
                HoldClock.isHold(exercise.exerciseId, set.reps, exercise.muscle)
            val starting = set.index <= 1 || exercise.sets.none { it.done }
            val line = CoachLines.nextWork(
                exerciseName = exercise.name,
                setIndex = set.index,
                setCount = exercise.sets.size,
                reps = set.reps,
                loadKg = set.loadKg.ifBlank { null },
                timed = timed,
                startingExercise = starting
            )
            coachVoice.speak(line)
        }
    }

    fun togglePauseRest() {
        if (!resting.value) return
        restPaused.value = !restPaused.value
        val app = ProSetApplication.instance ?: return
        if (restPaused.value) {
            RestTimerWorker.cancel(app)
        } else {
            viewModelScope.launch {
                if (preferences.restAlertEnabled()) {
                    RestTimerWorker.schedule(app, restLeft.value)
                }
            }
        }
        persistRestClock()
    }

    fun bumpRest(delta: Int) {
        val next = (restLeft.value + delta).coerceAtLeast(5)
        restLeft.value = next
        restTotal.value = maxOf(restTotal.value, next)
        persistRestClock()
        if (!resting.value || restPaused.value) return
        val app = ProSetApplication.instance ?: return
        viewModelScope.launch {
            if (preferences.restAlertEnabled()) RestTimerWorker.schedule(app, next)
        }
    }

    private fun armRestAlert(seconds: Int) {
        viewModelScope.launch {
            if (!preferences.restAlertEnabled()) return@launch
            val app = ProSetApplication.instance ?: return@launch
            RestTimerNotification.showRunning(app, seconds)
            RestTimerWorker.schedule(app, seconds)
        }
    }

    private fun clearRestWorker() {
        ProSetApplication.instance?.let { RestTimerWorker.cancel(it) }
    }

    private fun persistRestClock() {
        viewModelScope.launch {
            if (!resting.value) {
                preferences.clearRest()
                return@launch
            }
            val left = restLeft.value
            preferences.saveRest(
                endsAtMillis = if (restPaused.value) 0L else System.currentTimeMillis() + left * 1000L,
                total = restTotal.value,
                paused = restPaused.value,
                left = left
            )
        }
    }

    private fun restoreRestClock() {
        viewModelScope.launch {
            val snap = preferences.restSnapshot() ?: return@launch
            if (snap.paused) {
                if (snap.left <= 0) {
                    preferences.clearRest()
                    return@launch
                }
                restTotal.value = snap.total.coerceAtLeast(snap.left)
                restLeft.value = snap.left
                restPaused.value = true
                resting.value = true
                return@launch
            }
            val left = if (snap.endsAtMillis > 0L)
                ((snap.endsAtMillis - System.currentTimeMillis()) / 1000L).toInt()
            else snap.left
            if (left <= 1) {
                preferences.clearRest()
                return@launch
            }
            restTotal.value = snap.total.coerceAtLeast(left)
            restLeft.value = left
            restPaused.value = false
            resting.value = true
            armRestAlert(left)
            restJob?.cancel()
            restJob = viewModelScope.launch {
                while (restLeft.value > 0) {
                    delay(1000)
                    if (!restPaused.value) {
                        restLeft.value = restLeft.value - 1
                        persistRestClock()
                    }
                }
                if (resting.value && restLeft.value <= 0) {
                    restCue.alertRestOver(preferences.currentSound())
                    clearRestWorker()
                    if (preferences.restAlertEnabled()) {
                        restNotify { RestTimerNotification.alertFinished(it, nextRestHint()) }
                    } else {
                        restNotify { RestTimerNotification.dismiss(it) }
                    }
                    finishRestOrStamp()
                }
            }
        }
    }

    private fun restNotify(block: (android.content.Context) -> Unit) {
        ProSetApplication.instance?.let(block)
    }

    private fun nextRestHint(): String {
        val state = uiState.value
        val exercise = state.current ?: return "Próxima série. Volta ao ProSet."
        val set = state.currentSet
        return if (set != null) "Próximo: ${exercise.name} · série ${set.index}."
        else "Próximo: ${exercise.name}."
    }

    fun toggleExplain() {
        explain.value = !explain.value
    }

    fun setAutoRest(enabled: Boolean) {
        viewModelScope.launch { preferences.updateAutoRest(enabled) }
    }

    fun cueRep() {
        viewModelScope.launch {
            restCue.alertRep(preferences.currentSound())
        }
    }

    fun updateLoad(setId: Long, raw: String) {
        val value = raw.replace(",", ".").toFloatOrNull()
        viewModelScope.launch { repository.updateLoad(setId, value) }
    }

    fun applyDeload() {
        val id = uiState.value.dayId
        if (id == 0L) return
        viewModelScope.launch {
            repository.applyDeloadLoads(id, DeloadEngine.LOAD_FACTOR)
            preferences.markDeloadApplied(DeloadEngine.weekStart(LocalDate.now().toEpochDay()))
        }
    }

    fun snoozeDeload() {
        viewModelScope.launch {
            preferences.snoozeDeload(DeloadEngine.weekStart(LocalDate.now().toEpochDay()))
        }
    }

    fun acceptCycle() {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val clocked = repository.clocked(config.copy(autoFichaSwap = true))
            val next = MesoCycle.liveBlockIndex(clocked)
            preferences.updateAutoFichaSwap(false, next)
            preferences.markFichaSeenBlock(next)
            val saved = preferences.currentConfig() ?: return@launch
            repository.refreshTodayIfIdle(saved)
        }
    }

    fun snoozeCycle() {
        viewModelScope.launch {
            preferences.snoozeFichaCycle(DeloadEngine.weekStart(LocalDate.now().toEpochDay()))
        }
    }

    fun ackCycleSwap() {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val clocked = repository.clocked(config)
            preferences.markFichaSeenBlock(MesoCycle.blockIndex(clocked))
        }
    }

    fun applyCatchUpPush() {
        val advice = uiState.value.catchUp ?: return
        if (!advice.canApply) return
        viewModelScope.launch {
            pickedIndex.value = null
            repository.replaceTodaySession(advice.pushSession)
            preferences.saveCatchUp(CatchUpEngine.MODE_PUSH, advice.weekStart, advice.overrides)
            WidgetBridge.refresh()
        }
    }

    fun applyCatchUpMerge() {
        val advice = uiState.value.catchUp ?: return
        val merged = advice.mergeSession ?: return
        if (!advice.canApply) return
        viewModelScope.launch {
            pickedIndex.value = null
            repository.replaceTodaySession(merged)
            preferences.saveCatchUp(CatchUpEngine.MODE_MERGE, advice.weekStart)
            WidgetBridge.refresh()
        }
    }

    fun dismissCatchUp() {
        val advice = uiState.value.catchUp ?: return
        viewModelScope.launch {
            preferences.saveCatchUp(CatchUpEngine.MODE_DISMISS, advice.weekStart)
        }
    }

    fun pickExercise(index: Int) {
        val items = uiState.value.exercises
        val item = items.getOrNull(index) ?: return
        if (item.allDone) return
        restJob?.cancel()
        finishRestOrStamp(announce = false)
        pickedIndex.value = index
    }

    fun replaceExercise(newExerciseId: String) {
        val current = uiState.value.current ?: return
        if (current.allDone) return
        restJob?.cancel()
        finishRestOrStamp(announce = false)
        viewModelScope.launch {
            repository.replaceExercise(current.rowId, newExerciseId)
        }
    }

    fun reopenWorkout() {
        val id = uiState.value.dayId
        if (id == 0L) return
        pendingStamp = null
        restJob?.cancel()
        resting.value = false
        restPaused.value = false
        restLeft.value = 0
        viewModelScope.launch { preferences.clearRest() }
        viewModelScope.launch {
            pickedIndex.value = repository.reopenWorkout(id)
        }
    }

    fun finishWorkout(dayId: Long) {
        viewModelScope.launch { repository.finishWorkout(dayId) }
    }

    private fun TodayWorkout.toUi(
        dateLabel: String,
        config: com.proset.app.domain.model.RoutineConfig,
        isResting: Boolean,
        left: Int,
        total: Int,
        open: Boolean,
        pick: Int?,
        paused: Boolean,
        mark: Pair<String, String>?
    ): TodayUiState {
            val usedIds = exercises.map { it.exerciseId }.toSet()
        val barKg = if (config.bodyProfile == BodyProfile.FEMALE) 15f else 20f
        val items = exercises.map { exercise ->
            val sets = setsByExercise[exercise.id].orEmpty().map { set ->
                SetUi(
                    id = set.id,
                    index = set.setIndex,
                    reps = set.targetReps,
                    loadKg = set.loadKg?.let { formatLoad(it) } ?: "",
                    done = set.completed
                )
            }
            val allDone = exercise.completed || (sets.isNotEmpty() && sets.all { it.done })
            val excluding = usedIds - exercise.exerciseId
            val kind = ExerciseCatalog.get(exercise.exerciseId)?.equipmentKind
            ExerciseUi(
                rowId = exercise.id,
                exerciseId = exercise.exerciseId,
                name = exercise.name,
                muscle = runCatching { MuscleGroup.valueOf(exercise.muscleGroup) }.getOrDefault(MuscleGroup.CHEST),
                muscleLabel = runCatching { MuscleGroup.valueOf(exercise.muscleGroup).label }.getOrDefault(exercise.muscleGroup),
                equipment = exercise.equipment,
                restSeconds = exercise.restSeconds,
                technique = exercise.technique?.let { runCatching { AdvancedTechnique.valueOf(it) }.getOrNull() },
                pairedExerciseId = exercise.pairedExerciseId,
                gifUri = exercise.gifUri,
                demo = ExerciseDemos.forId(exercise.exerciseId),
                tips = exercise.executionTips,
                notes = exercise.notes,
                formCues = ExerciseDemos.formCues(exercise.exerciseId, exercise.executionTips),
                sets = sets,
                allDone = allDone,
                swaps = if (allDone) emptyList() else ExerciseCatalog.alternatives(exercise.exerciseId, excluding).map { alt ->
                    SwapOption(
                        id = alt.id,
                        name = alt.name,
                        equipment = alt.equipment,
                        reason = alt.staffNote.ifBlank { "Mesmo foco · ${alt.equipment}" }
                    )
                },
                usesBar = kind == EquipmentKind.BARBELL || kind == EquipmentKind.SMITH
            )
        }
        val currentIndex = pick?.takeIf { it in items.indices }
            ?: items.indexOfFirst { !it.allDone }.let { if (it < 0) items.lastIndex.coerceAtLeast(0) else it }
        val current = items.getOrNull(currentIndex)
        val set = current?.sets?.firstOrNull { !it.done }
        val avoided = if (config.avoidedGroups.isEmpty()) "" else " Sem ${config.avoidedGroups.joinToString(" e ") { it.label.lowercase() }}."
        val coreName = items.find { it.muscle == MuscleGroup.CORE }?.name
        val cardioName = items.find { it.muscle == MuscleGroup.CARDIO }?.name
        val extras = listOfNotNull(coreName, cardioName).joinToString(" + ")
        val finisher = if (extras.isNotEmpty()) " · $extras" else ""
        val coach = if (set == null) {
            "Treino fechado. Eu gravei no histórico."
        } else if (ProximityCoach.counts(current.exerciseId)) {
            "Série ${set.index} de ${current.sets.size}. Celular no chão, peito perto. Eu conto."
        } else if (HoldClock.isHold(current.exerciseId, set.reps, current.muscle)) {
            "Série ${set.index} de ${current.sets.size}. Isometria · eu conto os segundos."
        } else {
            "Série ${set.index} de ${current.sets.size}. Faz as ${set.reps} reps e toca OK."
        }
        val finished = day.completed || (items.isNotEmpty() && items.all { it.allDone })
        val recovery = if (finished) {
            val plan = repository.weeklyPlan(config)
            val next = RecoveryAnalyst.nextSession(config, plan)
            RecoveryAnalyst.analyze(
                stimuli = items.map { ex ->
                    RecoveryAnalyst.Stimulus(
                        exerciseId = ex.exerciseId,
                        muscle = ex.muscle,
                        setsDone = ex.sets.count { it.done }.coerceAtLeast(if (finished) ex.sets.size else 0)
                    )
                },
                config = config,
                next = next
            )
        } else null
        val slots = items.flatMap { ex ->
            val reps = ex.sets.firstOrNull()?.reps.orEmpty()
            ex.sets.map { set ->
                WorkoutClock.slotFromCatalog(
                    exerciseId = ex.exerciseId,
                    muscle = ex.muscle,
                    reps = set.reps.ifBlank { reps },
                    restSeconds = ex.restSeconds,
                    done = set.done
                )
            }
        }
        val duration = WorkoutClock.estimate(slots, restLeft = if (isResting) left else 0)
        val lastSetOfSession = current != null && set != null &&
            currentIndex == items.lastIndex &&
            set.id == current.sets.lastOrNull()?.id
        return TodayUiState(
            loading = false,
            dateLabel = dateLabel,
            splitLetter = day.letter,
            title = day.title,
            subtitle = day.subtitle,
            focusLabel = config.focus.label,
            bodyLabel = config.bodyProfile.label,
            coachLine = "Hoje: ${day.title}$finisher.$avoided $coach",
            exercises = items,
            currentIndex = currentIndex,
            workoutFinished = day.completed,
            finishedAtLabel = day.finishedAtMillis?.let { millis ->
                Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
            }.orEmpty(),
            dayId = day.id,
            autoRest = config.autoRestEnabled,
            resting = isResting,
            restLeft = left,
            restTotal = total,
            restPaused = paused,
            showTechniqueInfo = open,
            recovery = recovery,
            stampTitle = mark?.first,
            stampSub = mark?.second,
            barKg = barKg,
            duration = duration,
            lastSetOfSession = lastSetOfSession,
            cardioWeekLine = CardioPlanner.weekLine(repository.weeklyPlan(config))
        )
    }

    private fun formatLoad(value: Float): String =
        if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(Locale.US, value)

    private fun nextTrainNotice(
        today: LocalDate,
        plan: com.proset.app.domain.model.WeeklyPlan
    ): Triple<String, String, String> {
        val loc = Locale("pt", "BR")
        for (n in 1..7) {
            val date = today.plusDays(n.toLong())
            val session = plan.sessionsByDay[date.dayOfWeek] ?: continue
            val dayName = date.dayOfWeek
                .getDisplayName(java.time.format.TextStyle.FULL, loc)
                .replaceFirstChar { it.titlecase(loc) }
            val whenLabel = if (n == 1) "Amanhã" else dayName
            val wait = when (n) {
                1 -> dayName
                2 -> "Daqui 2 dias"
                else -> "Daqui $n dias"
            }
            val title = if (session.letter == 'F') session.title
            else "Treino ${session.letter} · ${session.title}"
            return Triple(whenLabel, title, wait)
        }
        return Triple("", "Próximo dia de treino", "Marca os dias na Rotina")
    }
}

private data class RestBits(
    val total: Int,
    val explain: Boolean,
    val pick: Int?,
    val paused: Boolean,
    val stamp: Pair<String, String>?
)
