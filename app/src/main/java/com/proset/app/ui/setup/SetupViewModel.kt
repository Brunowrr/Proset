package com.proset.app.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.DietRepository
import com.proset.app.data.repository.WorkoutRepository
import com.proset.app.domain.generator.RoutineGenerator
import com.proset.app.domain.model.BodyCircumferences
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.CardioPreference
import com.proset.app.domain.model.DayActivity
import com.proset.app.domain.model.DietStyle
import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.ScreeningResult
import com.proset.app.domain.model.SessionLength
import com.proset.app.domain.model.SleepBand
import com.proset.app.domain.model.SplitType
import com.proset.app.domain.model.SupplementKind
import com.proset.app.domain.model.TrainPlace
import com.proset.app.domain.model.TrainingFocus
import com.proset.app.domain.screening.ProgramIntelligence
import com.proset.app.domain.screening.ScreeningEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

data class SetupUiState(
    val step: Int = 0,
    val body: BodyProfile? = null,
    val experience: ExperienceLevel? = null,
    val days: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
    val goals: Set<TrainingFocus> = setOf(TrainingFocus.HYPERTROPHY),
    val groups: Set<MuscleGroup> = emptySet(),
    val avoided: Set<MuscleGroup> = emptySet(),
    val adapted: Set<MuscleGroup> = emptySet(),
    val autoRest: Boolean = true,
    val autoFichaSwap: Boolean = true,
    val cardioPreference: CardioPreference = CardioPreference.TREADMILL,
    val split: SplitType = SplitType.ABC,
    val age: Int = 0,
    val weightKg: Float = 0f,
    val heightCm: Float = 0f,
    val ageText: String = "",
    val weightText: String = "",
    val heightText: String = "",
    val targetWeightText: String = "",
    val mealCount: Int = 4,
    val bicepsCm: String = "",
    val tricepsCm: String = "",
    val chestCm: String = "",
    val legsCm: String = "",
    val glutesCm: String = "",
    val targetWeightKg: Float = 0f,
    val dayActivity: DayActivity = DayActivity.DESK,
    val sleepBand: SleepBand = SleepBand.GOOD,
    val sessionLength: SessionLength = SessionLength.STANDARD,
    val trainPlace: TrainPlace = TrainPlace.GYM,
    val dietStyle: DietStyle = DietStyle.OMNIVORE,
    val nutritionEnabled: Boolean = true,
    val supplements: Set<SupplementKind> = emptySet(),
    val programStartEpochDay: Long = 0L,
    val screening: ScreeningResult? = null,
    val coachReason: String = "",
    val generating: Boolean = false,
    val saving: Boolean = false,
    val identityLocked: Boolean = false,
    val lifeAsk: Int = 0,
    val prefAsk: Int = 0
) {
    val lastStep: Int get() = 11
    val minStep: Int get() = if (identityLocked) 2 else 0
    val canBack: Boolean
        get() = step > minStep || (step == 3 && lifeAsk > 0) || (step == 10 && prefAsk > 0)
    val progress: Float
        get() {
            val inner = when (step) {
                3 -> lifeAsk.coerceIn(0, 3) / 4f
                10 -> prefAsk.coerceIn(0, 2) / 3f
                else -> 0f
            }
            return (step + inner + 1f) / (lastStep + 1f)
        }
    val canContinue: Boolean
        get() = when (step) {
            1 -> body != null
            2 -> age in 14..80 &&
                weightKg in 40f..220f &&
                heightCm in 140f..220f &&
                (!nutritionEnabled || mealCount in 3..5) &&
                (targetWeightText.isBlank() || targetWeightKg in 40f..220f)
            6 -> goals.isNotEmpty() && (TrainingFocus.SPECIFIC_GROUPS !in goals || groups.isNotEmpty())
            7 -> experience != null
            9 -> days.size in 3..6
            11 -> !generating
            else -> true
        }
}

class SetupViewModel(
    private val repository: WorkoutRepository,
    private val dietRepository: DietRepository,
    private val preferences: UserPreferencesRepository,
    private val generator: RoutineGenerator = RoutineGenerator()
) : ViewModel() {

    private val _state = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = _state

    init {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            _state.value = fromConfig(config)
        }
    }

    fun setBody(body: BodyProfile) = _state.update { it.copy(body = body) }
    fun setExperience(level: ExperienceLevel) = _state.update { it.copy(experience = level) }
    fun setAutoRest(enabled: Boolean) = _state.update { it.copy(autoRest = enabled) }
    fun setAutoFichaSwap(enabled: Boolean) = _state.update { it.copy(autoFichaSwap = enabled) }
    fun setCardioPreference(pref: CardioPreference) = _state.update { it.copy(cardioPreference = pref) }
    fun setAge(raw: String) {
        val clean = raw.filter { it.isDigit() }.take(3)
        _state.update { it.copy(ageText = clean, age = clean.toIntOrNull() ?: 0) }
    }
    fun setWeight(raw: String) {
        val clean = sanitizeDecimal(raw)
        _state.update { it.copy(weightText = clean, weightKg = parseDecimal(clean) ?: 0f) }
    }
    fun setHeight(raw: String) {
        val clean = sanitizeDecimal(raw)
        _state.update { it.copy(heightText = clean, heightCm = parseHeightCm(clean)) }
    }
    fun setMeals(count: Int) = _state.update { it.copy(mealCount = count.coerceIn(3, 5)) }
    fun setTargetWeight(raw: String) {
        val clean = sanitizeDecimal(raw)
        _state.update { it.copy(targetWeightText = clean, targetWeightKg = parseDecimal(clean) ?: 0f) }
    }
    fun setDayActivity(value: DayActivity) = _state.update { it.copy(dayActivity = value) }
    fun setSleepBand(value: SleepBand) = _state.update { it.copy(sleepBand = value) }
    fun setSessionLength(value: SessionLength) = _state.update { it.copy(sessionLength = value) }
    fun setTrainPlace(value: TrainPlace) = _state.update { it.copy(trainPlace = value) }
    fun setDietStyle(value: DietStyle) = _state.update { it.copy(dietStyle = value) }
    fun setNutrition(enabled: Boolean) = _state.update { it.copy(nutritionEnabled = enabled) }
    fun toggleSupplement(kind: SupplementKind) {
        _state.update {
            val next = it.supplements.toMutableSet().apply { if (!add(kind)) remove(kind) }
            it.copy(supplements = next)
        }
    }
    fun setCirc(field: String, raw: String) {
        val clean = raw.filter { it.isDigit() || it == ',' || it == '.' }.take(5)
        _state.update {
            when (field) {
                "biceps" -> it.copy(bicepsCm = clean)
                "triceps" -> it.copy(tricepsCm = clean)
                "chest" -> it.copy(chestCm = clean)
                "legs" -> it.copy(legsCm = clean)
                else -> it.copy(glutesCm = clean)
            }
        }
    }

    fun toggleDay(day: DayOfWeek) {
        _state.update { current ->
            val next = current.days.toMutableSet().apply { if (!add(day)) remove(day) }.toSet()
            current.copy(days = next, split = generator.suggestSplit(next.size.coerceAtLeast(3), current.goals, current.experience ?: ExperienceLevel.INTERMEDIATE))
        }
    }

    fun toggleGoal(focus: TrainingFocus) {
        _state.update { current ->
            val next = current.goals.toMutableSet().apply {
                if (!add(focus)) {
                    if (size > 1) remove(focus)
                }
            }
            current.copy(
                goals = next,
                split = generator.suggestSplit(current.days.size.coerceAtLeast(3), next, current.experience ?: ExperienceLevel.INTERMEDIATE)
            )
        }
    }

    fun toggleGroup(group: MuscleGroup) {
        _state.update {
            val next = it.groups.toMutableSet().apply { if (!add(group)) remove(group) }
            it.copy(groups = next)
        }
    }

    fun cycleRestriction(group: MuscleGroup) {
        _state.update { current ->
            when {
                group in current.adapted -> current.copy(
                    adapted = current.adapted - group,
                    avoided = current.avoided + group
                )
                group in current.avoided -> current.copy(avoided = current.avoided - group)
                else -> current.copy(adapted = current.adapted + group)
            }
        }
    }

    fun next() {
        val current = _state.value
        if (current.step == 3 && current.lifeAsk < 3) {
            _state.update { it.copy(lifeAsk = it.lifeAsk + 1) }
            return
        }
        if (current.step == 10) {
            if (current.prefAsk < 2) {
                _state.update { it.copy(prefAsk = it.prefAsk + 1) }
                return
            }
            val split = generator.suggestSplit(current.days.size.coerceAtLeast(3), current.goals, current.experience ?: ExperienceLevel.INTERMEDIATE)
            val draft = draftConfig(current.copy(split = split))
            val screening = ScreeningEngine.evaluate(draft)
            viewModelScope.launch {
                _state.update {
                    it.copy(
                        step = 11,
                        generating = true,
                        split = split,
                        screening = screening,
                        coachReason = ProgramIntelligence.explain(draft, screening)
                    )
                }
                delay(900)
                _state.update { it.copy(generating = false) }
            }
            return
        }
        _state.update { now ->
            var next = (now.step + 1).coerceAtMost(now.lastStep)
            if (now.identityLocked && next == 1) next = 2
            if (next == 4 && !now.nutritionEnabled) next = 5
            now.copy(
                step = next,
                lifeAsk = if (next == 3) 0 else now.lifeAsk,
                prefAsk = if (next == 10) 0 else now.prefAsk
            )
        }
    }

    fun back() {
        _state.update { current ->
            if (current.step == 3 && current.lifeAsk > 0) {
                return@update current.copy(lifeAsk = current.lifeAsk - 1, generating = false)
            }
            if (current.step == 10 && current.prefAsk > 0) {
                return@update current.copy(prefAsk = current.prefAsk - 1, generating = false)
            }
            var next = current.step - 1
            if (current.identityLocked && next == 1) next = current.minStep
            if (next == 4 && !current.nutritionEnabled) next = 3
            next = next.coerceAtLeast(current.minStep)
            current.copy(
                step = next,
                lifeAsk = if (next == 3) 3 else current.lifeAsk,
                prefAsk = if (next == 10) 2 else current.prefAsk,
                generating = false
            )
        }
    }

    fun save(onDone: () -> Unit) {
        val current = _state.value
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val draft = draftConfig(current)
            val prev = preferences.currentConfig()
            val config = if (current.identityLocked && prev != null)
                draft.copy(
                    dietDeltaKcal = prev.dietDeltaKcal,
                    programStartEpochDay = prev.programStartEpochDay.takeIf { it > 0L } ?: draft.programStartEpochDay
                )
            else draft
            if (!current.identityLocked) preferences.resetDietAdapt()
            dietRepository.persistFrom(config)
            repository.regenerateFromConfig(config)
            preferences.logWeighIn(config.weightKg)
            preferences.seedMeasures(
                config.circumferences,
                config.programStartEpochDay.takeIf { it > 0L } ?: LocalDate.now().toEpochDay()
            )
            com.proset.app.ProSetApplication.instance?.let {
                com.proset.app.platform.work.ReminderScheduler.sync(it)
            }
            onDone()
        }
    }

    private fun parseCm(raw: String): Float? =
        raw.replace(",", ".").toFloatOrNull()?.takeIf { it > 0f }

    private fun draftConfig(state: SetupUiState): RoutineConfig {
        val experience = state.experience ?: ExperienceLevel.INTERMEDIATE
        val focus = ProgramIntelligence.primaryFocus(state.goals)
        val draft = RoutineConfig(
            trainingDays = state.days.sortedBy { it.value },
            focus = focus,
            bodyProfile = state.body ?: BodyProfile.MALE,
            experience = experience,
            age = state.age,
            weightKg = state.weightKg,
            heightCm = state.heightCm,
            mealCount = state.mealCount,
            goals = state.goals,
            avoidedGroups = state.avoided,
            adaptedGroups = state.adapted,
            specificGroups = if (TrainingFocus.SPECIFIC_GROUPS in state.goals) state.groups else emptySet(),
            circumferences = BodyCircumferences(
                bicepsCm = parseCm(state.bicepsCm),
                tricepsCm = parseCm(state.tricepsCm),
                chestCm = parseCm(state.chestCm),
                legsCm = parseCm(state.legsCm),
                glutesCm = parseCm(state.glutesCm)
            ),
            advancedTechniquesEnabled = false,
            autoRestEnabled = state.autoRest,
            autoFichaSwap = state.autoFichaSwap,
            fichaLockedBlock = 0,
            splitType = state.split,
            cardioPreference = state.cardioPreference,
            targetWeightKg = state.targetWeightKg,
            dayActivity = state.dayActivity,
            sleepBand = state.sleepBand,
            sessionLength = state.sessionLength,
            trainPlace = state.trainPlace,
            dietStyle = state.dietStyle,
            supplements = state.supplements,
            nutritionEnabled = state.nutritionEnabled,
            programStartEpochDay = state.programStartEpochDay.takeIf { it > 0L } ?: LocalDate.now().toEpochDay()
        )
        return draft.copy(advancedTechniquesEnabled = ScreeningEngine.allowAdvancedTechniques(draft))
    }

    private fun fromConfig(config: RoutineConfig): SetupUiState {
        val circ = config.circumferences
        return SetupUiState(
            step = 2,
            identityLocked = true,
            body = config.bodyProfile,
            experience = config.experience,
            days = config.trainingDays.toSet(),
            goals = config.effectiveGoals,
            groups = config.specificGroups,
            avoided = config.avoidedGroups,
            adapted = config.adaptedGroups,
            autoRest = config.autoRestEnabled,
            autoFichaSwap = config.autoFichaSwap,
            cardioPreference = config.cardioPreference,
            split = config.splitType,
            age = config.age,
            weightKg = config.weightKg,
            heightCm = config.heightCm,
            ageText = if (config.age > 0) config.age.toString() else "",
            weightText = fmtNum(config.weightKg),
            heightText = fmtNum(config.heightCm),
            targetWeightText = if (config.targetWeightKg >= 40f) fmtNum(config.targetWeightKg) else "",
            mealCount = config.mealCount,
            bicepsCm = fmtCm(circ.bicepsCm),
            tricepsCm = fmtCm(circ.tricepsCm),
            chestCm = fmtCm(circ.chestCm),
            legsCm = fmtCm(circ.legsCm),
            glutesCm = fmtCm(circ.glutesCm),
            targetWeightKg = config.targetWeightKg,
            dayActivity = config.dayActivity,
            sleepBand = config.sleepBand,
            sessionLength = config.sessionLength,
            trainPlace = config.trainPlace,
            dietStyle = config.dietStyle,
            nutritionEnabled = config.nutritionEnabled,
            supplements = config.supplements,
            programStartEpochDay = config.programStartEpochDay
        )
    }

    private fun fmtCm(value: Float?): String = when {
        value == null || value <= 0f -> ""
        value % 1f == 0f -> value.toInt().toString()
        else -> "%.1f".format(value)
    }

    private fun fmtNum(value: Float): String = when {
        value <= 0f -> ""
        value % 1f == 0f -> value.toInt().toString()
        else -> value.toString().replace('.', ',')
    }

    private fun sanitizeDecimal(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
        val sep = filtered.indexOfFirst { it == ',' || it == '.' }
        if (sep < 0) return filtered
        return filtered.take(sep + 1) + filtered.drop(sep + 1).filter { it.isDigit() }
    }

    private fun parseDecimal(raw: String): Float? =
        raw.replace(",", ".").toFloatOrNull()

    private fun parseHeightCm(raw: String): Float {
        val value = parseDecimal(raw) ?: return 0f
        val meters = (raw.contains(',') || raw.contains('.')) && value > 0f && value < 3f
        return if (meters) value * 100f else value
    }
}
