package com.proset.app.ui.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.DietRepository
import com.proset.app.data.repository.DietUi
import com.proset.app.domain.model.MealPlan
import com.proset.app.domain.nutrition.DietPlanner
import com.proset.app.domain.nutrition.SupplementPlan
import com.proset.app.domain.nutrition.WaterGoal
import com.proset.app.domain.screening.ScreeningEngine
import com.proset.app.platform.RestCue
import com.proset.app.widget.WidgetBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NutritionUi(
    val diet: DietUi,
    val pending: List<MealPlan>,
    val doneLabels: List<String>,
    val remainingKcal: Int,
    val remainingP: Int,
    val remainingC: Int,
    val remainingF: Int,
    val eatenKcal: Int,
    val eatenP: Int,
    val eatenC: Int,
    val eatenF: Int,
    val surplusKcal: Int,
    val overGoal: Boolean,
    val plannedDone: Int,
    val extraCount: Int,
    val extraHint: String?,
    val extraTitles: Set<String> = emptySet(),
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val waterDone: Boolean = false,
    val kcalDone: Boolean = false,
    val stampTitle: String? = null,
    val stampSub: String? = null,
    val waterGlassMl: Int = WaterGoal.GLASS_ML,
    val mealPlates: Map<String, String> = emptyMap(),
    val mealPicks: Map<String, Int> = emptyMap(),
    val supplementTips: List<com.proset.app.domain.nutrition.SupplementTip> = emptyList(),
    val shopBonus: Map<String, Int> = emptyMap(),
    val dietStyle: com.proset.app.domain.model.DietStyle = com.proset.app.domain.model.DietStyle.OMNIVORE,
    val usesWhey: Boolean = false,
    val dietAdvice: com.proset.app.domain.nutrition.DietAdapt.Advice? = null,
    val weightKg: Float = 75f,
    val heightCm: Float = 175f,
    val waistCm: Float? = null,
    val shopGot: Set<String> = emptySet()
)

class NutritionViewModel(
    private val dietRepository: DietRepository,
    private val preferences: UserPreferencesRepository,
    private val workouts: com.proset.app.data.repository.WorkoutRepository,
    private val restCue: RestCue
) : ViewModel() {

    private val stamp = MutableStateFlow<Pair<String, String>?>(null)
    private val dietAdvice = MutableStateFlow<com.proset.app.domain.nutrition.DietAdapt.Advice?>(null)

    val ui: StateFlow<NutritionUi?> = combine(
        combine(
            dietRepository.diet,
            dietRepository.foodToday(),
            preferences.extraMeals,
            preferences.waterToday,
            preferences.config
        ) { diet, logs, extraMeals, waterMl, config ->
            Triple(diet, logs to extraMeals, waterMl to config)
        },
        stamp,
        preferences.waterGlassMl,
        preferences.mealPlates,
        preferences.mealPicks
    ) { packed, mark, glass, plates, picks ->
        val diet = packed.first ?: return@combine null
        val logs = packed.second.first
        val extraMeals = packed.second.second
        val waterMl = packed.third.first
        val config = packed.third.second
        val eatenTitles = logs.map { it.title }.toSet()
        val pendingPlan = diet.meals.filter { it.title !in eatenTitles }
        val pendingExtra = extraMeals.filter { it.title !in eatenTitles }
        val eatenK = logs.sumOf { it.calories }
        val eatenP = logs.sumOf { it.proteinG }
        val eatenC = logs.sumOf { it.carbsG }
        val eatenF = logs.sumOf { it.fatG }
        val planTitles = diet.meals.map { it.title }.toSet()
        val taken = diet.meals.map { it.title } + logs.map { it.title } + extraMeals.map { it.title }
        val training = config != null && LocalDate.now().dayOfWeek in config.trainingDays
        val waterGoal = WaterGoal.milliliters(config?.weightKg ?: 75f, training)
        NutritionUi(
            diet = diet,
            pending = pendingPlan + pendingExtra,
            doneLabels = logs.map { shortMealLabel(it.title) },
            remainingKcal = diet.calories - eatenK,
            remainingP = diet.proteinG - eatenP,
            remainingC = diet.carbsG - eatenC,
            remainingF = diet.fatG - eatenF,
            eatenKcal = eatenK,
            eatenP = eatenP,
            eatenC = eatenC,
            eatenF = eatenF,
            surplusKcal = (eatenK - diet.calories).coerceAtLeast(0),
            overGoal = eatenK > diet.calories,
            plannedDone = diet.meals.count { it.title in eatenTitles },
            extraCount = logs.count { it.title !in planTitles },
            extraHint = DietPlanner.hintSlot(takenTitles = taken)?.label,
            extraTitles = extraMeals.map { it.title }.toSet(),
            waterMl = waterMl,
            waterGoalMl = waterGoal,
            waterDone = waterMl >= waterGoal,
            kcalDone = eatenK >= diet.calories,
            stampTitle = mark?.first,
            stampSub = mark?.second,
            waterGlassMl = glass,
            mealPlates = plates,
            mealPicks = picks,
            supplementTips = config?.let { SupplementPlan.tips(it) }.orEmpty(),
            shopBonus = config?.let { SupplementPlan.weekShop(it) }.orEmpty(),
            dietStyle = config?.dietStyle ?: com.proset.app.domain.model.DietStyle.OMNIVORE,
            usesWhey = config?.usesWhey == true,
            weightKg = config?.weightKg ?: 75f,
            heightCm = config?.heightCm ?: 175f
        )
    }.combine(dietAdvice) { ui, advice ->
        ui?.copy(dietAdvice = advice)
    }.combine(preferences.weighIns) { ui, marks ->
        ui?.copy(waistCm = marks.maxByOrNull { it.epochDay }?.waistCm)
    }.combine(preferences.shopChecked) { ui, got ->
        ui?.copy(shopGot = got)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { preferences.ensureWaterRollover() }
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            preferences.ensureCadastroWeighIn(config.weightKg)
            val diet = dietRepository.diet.first()
            if (diet == null || preferences.mealMenuVersion() < DietPlanner.MENU_VERSION) {
                dietRepository.persistFrom(config)
                preferences.setMealMenuVersion(DietPlanner.MENU_VERSION)
                preferences.clearMealChoices()
            }
        }
        viewModelScope.launch {
            combine(
                preferences.weighIns,
                preferences.dietNotice,
                preferences.dietAskSnoozeWeek
            ) { marks, notice, snooze ->
                com.proset.app.domain.nutrition.DietAdapt.advise(
                    marks = marks,
                    noticeHeadline = notice?.first,
                    noticeBody = notice?.second,
                    snoozedWeekStart = snooze
                ).takeIf { it.show }
            }.collect { dietAdvice.value = it }
        }
    }

    fun setMealCount(count: Int) {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val next = config.copy(mealCount = count.coerceIn(3, 5))
            preferences.save(next)
            dietRepository.persistFrom(next)
        }
    }

    fun logWeight(rawKg: String, rawWaist: String = "") {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val parsed = rawKg.replace(",", ".").trim().toFloatOrNull()
            val kg = when {
                parsed != null && parsed in 40f..220f -> parsed
                config.weightKg in 40f..220f -> config.weightKg
                else -> 75f
            }
            val waist = rawWaist.replace(",", ".").trim().toFloatOrNull()?.takeIf { it in 50f..150f }
            val clocked = workouts.clocked(config)
            val weeks = com.proset.app.domain.catalog.MesoCycle.clockWeeks(clocked)
            val day = LocalDate.now().toEpochDay()
            val marks = com.proset.app.domain.nutrition.DietAdapt.upsert(
                preferences.currentWeighIns(), kg, day, waist
            )
            val adj = com.proset.app.domain.nutrition.DietAdapt.review(
                config, marks, weeks, preferences.currentDietAdjustWeek()
            )
            preferences.logWeighIn(kg, day, waist)
            val next = config.copy(weightKg = kg, dietDeltaKcal = adj.delta)
            preferences.save(next)
            val week = com.proset.app.domain.learning.DeloadEngine.weekStart(day)
            if (adj.delta != config.dietDeltaKcal) {
                preferences.setDietAdjustWeek(week)
                preferences.setDietNotice(adj.headline, adj.body)
            } else {
                preferences.clearDietNotice()
                preferences.snoozeDietAsk(week)
            }
            dietRepository.persistFrom(next)
            WidgetBridge.refresh()
        }
    }

    fun ackDietSwap() {
        viewModelScope.launch {
            val config = preferences.currentConfig()
            preferences.clearDietNotice()
            if (config != null) preferences.ensureCadastroWeighIn(config.weightKg)
            preferences.snoozeDietAsk(
                com.proset.app.domain.learning.DeloadEngine.weekStart(LocalDate.now().toEpochDay())
            )
        }
    }

    fun snoozeDietAsk() {
        viewModelScope.launch {
            preferences.snoozeDietAsk(
                com.proset.app.domain.learning.DeloadEngine.weekStart(LocalDate.now().toEpochDay())
            )
        }
    }

    fun eat(meal: MealPlan, food: String) {
        viewModelScope.launch {
            val diet = dietRepository.diet.first() ?: return@launch
            val before = dietRepository.foodToday().first().sumOf { it.calories }
            dietRepository.logMeal(meal, food)
            preferences.saveExtraMeals(preferences.currentExtraMeals().filterNot { it.title == meal.title })
            WidgetBridge.refresh()
            val after = dietRepository.foodToday().first().sumOf { it.calories }
            if (before < diet.calories && after >= diet.calories) {
                celebrate(
                    "Calorias do dia",
                    if (after > diet.calories) "Meta e um pouco mais. Superávit."
                    else "Meta fechada. ${diet.calories} kcal."
                )
            }
        }
    }

    fun cyclePlate(meal: MealPlan) {
        viewModelScope.launch {
            preferences.cycleMealPlate(meal.title, meal.suggestions.size)
        }
    }

    fun swapPlate(title: String, text: String) {
        viewModelScope.launch {
            preferences.setMealPlate(title, text)
        }
    }

    fun addWater() {
        viewModelScope.launch {
            val config = preferences.currentConfig()
            val training = config != null && LocalDate.now().dayOfWeek in config.trainingDays
            val goal = WaterGoal.milliliters(config?.weightKg ?: 75f, training)
            val before = preferences.waterMlToday()
            val after = preferences.addWaterGlass()
            WidgetBridge.refresh()
            if (before < goal && after >= goal) {
                celebrate("Água do dia", "Meta fechada. $goal ml.")
            }
        }
    }

    private fun celebrate(title: String, sub: String) {
        viewModelScope.launch {
            restCue.alertSetComplete(preferences.currentSound())
            stamp.value = title to sub
            delay(1100)
            stamp.value = null
        }
    }

    fun addExtra() {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val screening = ScreeningEngine.evaluate(config)
            val diet = dietRepository.diet.first() ?: return@launch
            val logs = dietRepository.foodToday().first()
            val extras = preferences.currentExtraMeals()
            val taken = diet.meals.map { it.title } + logs.map { it.title } + extras.map { it.title }
            val meal = DietPlanner.extraMeal(screening, taken, config) ?: return@launch
            preferences.saveExtraMeals(extras + meal)
        }
    }

    fun dismissExtra(title: String) {
        viewModelScope.launch {
            preferences.saveExtraMeals(preferences.currentExtraMeals().filterNot { it.title == title })
        }
    }

    fun toggleShop(id: String) {
        viewModelScope.launch { preferences.toggleShopItem(id) }
    }
}

private fun shortMealLabel(title: String): String =
    title.split("·").drop(1).joinToString("·").trim().ifBlank { title }
