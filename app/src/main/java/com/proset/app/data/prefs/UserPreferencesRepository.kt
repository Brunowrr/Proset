package com.proset.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.proset.app.domain.generator.RoutineGenerator
import com.proset.app.domain.nutrition.DietAdapt
import com.proset.app.domain.nutrition.WaterGoal
import com.proset.app.domain.learning.CatchUpEngine
import com.proset.app.domain.learning.CatchUpPrefs
import com.proset.app.domain.learning.LaudoEngine
import com.proset.app.domain.model.BodyCircumferences
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.CardioPreference
import com.proset.app.domain.model.DayActivity
import com.proset.app.domain.model.DietStyle
import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.SessionLength
import com.proset.app.domain.model.SleepBand
import com.proset.app.domain.model.SupplementKind
import com.proset.app.domain.model.TrainPlace
import com.proset.app.domain.model.MealPlan
import com.proset.app.domain.model.SplitType
import com.proset.app.domain.model.TrainingFocus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private val Context.dataStore by preferencesDataStore("proset_prefs")

class UserPreferencesRepository(private val context: Context) {

    val config: Flow<RoutineConfig?> = context.dataStore.data.map { prefs ->
        if (prefs[ONBOARDED] != true) null else prefs.toConfig()
    }

    val onboarded: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDED] == true }

    suspend fun currentConfig(): RoutineConfig? {
        val prefs = context.dataStore.data.first()
        return if (prefs[ONBOARDED] == true) prefs.toConfig() else null
    }

    suspend fun save(config: RoutineConfig) {
        context.dataStore.edit { prefs ->
            prefs[ONBOARDED] = true
            prefs[FOCUS] = config.focus.name
            prefs[SPLIT] = config.splitType.name
            prefs[DAYS] = config.trainingDays.joinToString(",") { it.name }
            prefs[GROUPS] = config.specificGroups.joinToString(",") { it.name }
            prefs[AVOIDED] = config.avoidedGroups.joinToString(",") { it.name }
            prefs[BODY] = config.bodyProfile.name
            prefs[EXPERIENCE] = config.experience.name
            prefs[TECHNIQUES] = config.advancedTechniquesEnabled
            prefs[AUTO_REST] = config.autoRestEnabled
            prefs[AUTO_FICHA] = config.autoFichaSwap
            prefs[FICHA_LOCKED] = config.fichaLockedBlock
            prefs[AGE] = config.age
            prefs[WEIGHT] = config.weightKg
            prefs[HEIGHT] = config.heightCm
            prefs[MEALS] = config.mealCount
            prefs[GOALS] = config.effectiveGoals.joinToString(",") { it.name }
            prefs[ADAPTED] = config.adaptedGroups.joinToString(",") { it.name }
            prefs[CIRC] = config.circumferences.encoded()
            prefs[CARDIO_PREF] = config.cardioPreference.name
            prefs[TARGET_WEIGHT] = config.targetWeightKg
            prefs[DAY_ACTIVITY] = config.dayActivity.name
            prefs[SLEEP_BAND] = config.sleepBand.name
            prefs[SESSION_LENGTH] = config.sessionLength.name
            prefs[TRAIN_PLACE] = config.trainPlace.name
            prefs[DIET_STYLE] = config.dietStyle.name
            prefs[SUPPLEMENTS] = config.supplements.joinToString(",") { it.name }
            prefs[NUTRITION] = config.nutritionEnabled
            prefs[DIET_DELTA] = config.dietDeltaKcal.coerceIn(-400, 400)
            val start = when {
                config.programStartEpochDay > 0L -> config.programStartEpochDay
                prefs[PROGRAM_START] != null -> prefs[PROGRAM_START]!!
                else -> LocalDate.now().toEpochDay()
            }
            prefs[PROGRAM_START] = start
        }
    }

    suspend fun ensureProgramStart() {
        context.dataStore.edit { prefs ->
            if (prefs[PROGRAM_START] == null) prefs[PROGRAM_START] = LocalDate.now().toEpochDay()
        }
    }

    val soundCue: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SOUND_CUE] ?: "spark"
    }

    suspend fun currentSound(): String =
        context.dataStore.data.first()[SOUND_CUE] ?: "spark"

    val voiceCoach: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[VOICE_COACH] != false
    }

    val proximityEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[PROXIMITY] != false
    }

    suspend fun voiceCoachEnabled(): Boolean =
        context.dataStore.data.first()[VOICE_COACH] != false

    suspend fun updateVoiceCoach(enabled: Boolean) {
        context.dataStore.edit { it[VOICE_COACH] = enabled }
    }

    suspend fun updateProximity(enabled: Boolean) {
        context.dataStore.edit { it[PROXIMITY] = enabled }
    }

    val askFeelEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[ASK_FEEL] != false
    }

    suspend fun updateAskFeel(enabled: Boolean) {
        context.dataStore.edit { it[ASK_FEEL] = enabled }
    }

    val oledBlack: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[OLED_BLACK] != false
    }

    suspend fun updateOledBlack(enabled: Boolean) {
        context.dataStore.edit { it[OLED_BLACK] = enabled }
    }

    data class NotificationPrefs(
        val waterReminder: Boolean = true,
        val workoutReminder: Boolean = true,
        val restAlert: Boolean = true
    )

    val notificationPrefs: Flow<NotificationPrefs> = context.dataStore.data.map { prefs ->
        NotificationPrefs(
            waterReminder = prefs[WATER_REMINDER] != false,
            workoutReminder = prefs[WORKOUT_REMINDER] != false,
            restAlert = prefs[REST_ALERT] != false
        )
    }

    suspend fun waterReminderEnabled(): Boolean =
        context.dataStore.data.first()[WATER_REMINDER] != false

    suspend fun workoutReminderEnabled(): Boolean =
        context.dataStore.data.first()[WORKOUT_REMINDER] != false

    suspend fun restAlertEnabled(): Boolean =
        context.dataStore.data.first()[REST_ALERT] != false

    suspend fun updateWaterReminder(enabled: Boolean) {
        context.dataStore.edit { it[WATER_REMINDER] = enabled }
    }

    suspend fun updateWorkoutReminder(enabled: Boolean) {
        context.dataStore.edit { it[WORKOUT_REMINDER] = enabled }
    }

    val workoutRemindAt: Flow<LocalTime> = context.dataStore.data.map { prefs ->
        LocalTime.of(
            (prefs[WORKOUT_HOUR] ?: 17).coerceIn(5, 22),
            (prefs[WORKOUT_MINUTE] ?: 30).let { if (it == 0 || it == 30) it else 30 }
        )
    }

    suspend fun workoutRemindTime(): LocalTime {
        val prefs = context.dataStore.data.first()
        return LocalTime.of(
            (prefs[WORKOUT_HOUR] ?: 17).coerceIn(5, 22),
            (prefs[WORKOUT_MINUTE] ?: 30).let { if (it == 0 || it == 30) it else 30 }
        )
    }

    suspend fun updateWorkoutRemindAt(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[WORKOUT_HOUR] = hour.coerceIn(5, 22)
            it[WORKOUT_MINUTE] = if (minute >= 30) 30 else 0
        }
    }

    data class RestSnap(
        val endsAtMillis: Long,
        val total: Int,
        val paused: Boolean,
        val left: Int
    )

    suspend fun saveRest(endsAtMillis: Long, total: Int, paused: Boolean, left: Int) {
        context.dataStore.edit {
            it[REST_ENDS] = endsAtMillis
            it[REST_TOTAL] = total
            it[REST_PAUSED] = paused
            it[REST_LEFT] = left
        }
    }

    suspend fun restSnapshot(): RestSnap? {
        val prefs = context.dataStore.data.first()
        val total = prefs[REST_TOTAL] ?: return null
        val left = prefs[REST_LEFT] ?: 0
        if (total <= 0 && left <= 0) return null
        return RestSnap(
            endsAtMillis = prefs[REST_ENDS] ?: 0L,
            total = total,
            paused = prefs[REST_PAUSED] == true,
            left = left
        )
    }

    suspend fun clearRest() {
        context.dataStore.edit {
            it.remove(REST_ENDS)
            it.remove(REST_TOTAL)
            it.remove(REST_PAUSED)
            it.remove(REST_LEFT)
        }
    }

    val extraMeals: Flow<List<MealPlan>> = context.dataStore.data.map { prefs ->
        val day = prefs[EXTRA_MEAL_DAY] ?: return@map emptyList()
        if (day != LocalDate.now().toEpochDay()) emptyList()
        else decodeMeals(prefs[EXTRA_MEALS])
    }

    suspend fun saveExtraMeals(meals: List<MealPlan>, epochDay: Long = LocalDate.now().toEpochDay()) {
        context.dataStore.edit {
            it[EXTRA_MEAL_DAY] = epochDay
            it[EXTRA_MEALS] = encodeMeals(meals)
        }
    }

    suspend fun currentExtraMeals(): List<MealPlan> {
        val prefs = context.dataStore.data.first()
        val day = prefs[EXTRA_MEAL_DAY] ?: return emptyList()
        if (day != LocalDate.now().toEpochDay()) return emptyList()
        return decodeMeals(prefs[EXTRA_MEALS])
    }

    val shopChecked: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[SHOP_GOT].orEmpty()
    }

    suspend fun toggleShopItem(id: String) {
        context.dataStore.edit { prefs ->
            val next = prefs[SHOP_GOT].orEmpty().toMutableSet()
            if (id in next) next -= id else next += id
            prefs[SHOP_GOT] = next
        }
    }

    suspend fun updateRestAlert(enabled: Boolean) {
        context.dataStore.edit { it[REST_ALERT] = enabled }
    }

    suspend fun updateSoundCue(value: String) {
        context.dataStore.edit { it[SOUND_CUE] = value }
    }

    suspend fun updateAutoRest(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_REST] = enabled }
    }

    suspend fun updateAutoFichaSwap(enabled: Boolean, lockedBlock: Int = 0) {
        context.dataStore.edit {
            it[AUTO_FICHA] = enabled
            it[FICHA_LOCKED] = lockedBlock.coerceIn(0, 1)
        }
    }

    val deloadAppliedWeek: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[DELOAD_APPLIED_WEEK]
    }

    val deloadSnoozedWeek: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[DELOAD_SNOOZED_WEEK]
    }

    val fichaCycleSnoozeWeek: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[FICHA_CYCLE_SNOOZE]
    }

    val fichaSeenBlock: Flow<Int?> = context.dataStore.data.map { prefs ->
        prefs[FICHA_SEEN_BLOCK]
    }

    suspend fun snoozeFichaCycle(weekStartEpoch: Long) {
        context.dataStore.edit { it[FICHA_CYCLE_SNOOZE] = weekStartEpoch }
    }

    suspend fun markFichaSeenBlock(block: Int) {
        context.dataStore.edit { it[FICHA_SEEN_BLOCK] = block }
    }

    val weighIns: Flow<List<DietAdapt.WeighIn>> = context.dataStore.data.map { prefs ->
        DietAdapt.decode(prefs[WEIGHT_LOG])
    }

    val measureLog: Flow<List<LaudoEngine.MeasureMark>> = context.dataStore.data.map { prefs ->
        LaudoEngine.decodeMarks(prefs[CIRC_LOG])
    }

    val dietAdjustWeek: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[DIET_ADJUST_WEEK]
    }

    val dietAskSnoozeWeek: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[DIET_ASK_SNOOZE]
    }

    val dietNotice: Flow<Pair<String, String>?> = context.dataStore.data.map { prefs ->
        val h = prefs[DIET_NOTICE_H].orEmpty()
        val b = prefs[DIET_NOTICE_B].orEmpty()
        if (h.isBlank()) null else h to b
    }

    suspend fun currentWeighIns(): List<DietAdapt.WeighIn> =
        DietAdapt.decode(context.dataStore.data.first()[WEIGHT_LOG])

    suspend fun currentMeasures(): List<LaudoEngine.MeasureMark> =
        LaudoEngine.decodeMarks(context.dataStore.data.first()[CIRC_LOG])

    suspend fun logMeasures(
        circ: BodyCircumferences,
        epochDay: Long = LocalDate.now().toEpochDay()
    ) {
        if (!circ.hasAny) return
        context.dataStore.edit { prefs ->
            val next = LaudoEngine.upsertMark(LaudoEngine.decodeMarks(prefs[CIRC_LOG]), circ, epochDay)
            prefs[CIRC_LOG] = LaudoEngine.encodeMarks(next)
        }
    }

    suspend fun seedMeasures(circ: BodyCircumferences, epochDay: Long = LocalDate.now().toEpochDay()) {
        if (!circ.hasAny) return
        val last = currentMeasures().maxByOrNull { it.epochDay }
        if (last != null && last.circ == circ) return
        logMeasures(circ, epochDay)
    }

    suspend fun currentDietAdjustWeek(): Long? =
        context.dataStore.data.first()[DIET_ADJUST_WEEK]

    suspend fun logWeighIn(kg: Float, epochDay: Long = LocalDate.now().toEpochDay(), waistCm: Float? = null) {
        context.dataStore.edit { prefs ->
            val next = DietAdapt.upsert(DietAdapt.decode(prefs[WEIGHT_LOG]), kg, epochDay, waistCm)
            prefs[WEIGHT_LOG] = DietAdapt.encode(next)
        }
    }

    suspend fun ensureCadastroWeighIn(kg: Float) {
        if (kg < 40f || kg > 220f) return
        if (currentWeighIns().isNotEmpty()) return
        logWeighIn(kg)
    }

    suspend fun setDietAdjustWeek(weekStartEpoch: Long) {
        context.dataStore.edit { it[DIET_ADJUST_WEEK] = weekStartEpoch }
    }

    suspend fun setDietNotice(headline: String, body: String) {
        context.dataStore.edit {
            it[DIET_NOTICE_H] = headline
            it[DIET_NOTICE_B] = body
        }
    }

    suspend fun clearDietNotice() {
        context.dataStore.edit {
            it.remove(DIET_NOTICE_H)
            it.remove(DIET_NOTICE_B)
        }
    }

    suspend fun snoozeDietAsk(weekStartEpoch: Long) {
        context.dataStore.edit { it[DIET_ASK_SNOOZE] = weekStartEpoch }
    }

    val nextLoads: Flow<Map<String, Float>> = context.dataStore.data.map { prefs ->
        decodeFloatMap(prefs[NEXT_LOAD])
    }

    suspend fun nextLoadFor(exerciseId: String): Float? =
        decodeFloatMap(context.dataStore.data.first()[NEXT_LOAD])[exerciseId]

    suspend fun setNextLoad(exerciseId: String, kg: Float) {
        context.dataStore.edit { prefs ->
            val map = decodeFloatMap(prefs[NEXT_LOAD]).toMutableMap()
            map[exerciseId] = kg
            prefs[NEXT_LOAD] = encodeFloatMap(map)
        }
    }

    suspend fun resetDietAdapt() {
        context.dataStore.edit {
            it.remove(WEIGHT_LOG)
            it.remove(DIET_DELTA)
            it.remove(DIET_ADJUST_WEEK)
            it.remove(DIET_ASK_SNOOZE)
            it.remove(DIET_NOTICE_H)
            it.remove(DIET_NOTICE_B)
        }
    }

    suspend fun markDeloadApplied(weekStartEpoch: Long) {
        context.dataStore.edit { it[DELOAD_APPLIED_WEEK] = weekStartEpoch }
    }

    suspend fun snoozeDeload(weekStartEpoch: Long) {
        context.dataStore.edit { it[DELOAD_SNOOZED_WEEK] = weekStartEpoch }
    }

    suspend fun ensureWaterRollover() {
        val today = LocalDate.now().toEpochDay()
        context.dataStore.edit { prefs ->
            val stored = prefs[WATER_DAY]
            if (stored == today) return@edit
            val prevMl = prefs[WATER_ML] ?: 0
            if (stored != null && prevMl > 0) {
                prefs[WATER_LOG] = encodeWaterLog(parseWaterLog(prefs[WATER_LOG]) + (stored to prevMl))
            }
            prefs[WATER_DAY] = today
            prefs[WATER_ML] = 0
        }
    }

    val waterToday: Flow<Int> = context.dataStore.data.map { prefs ->
        val today = LocalDate.now().toEpochDay()
        if (prefs[WATER_DAY] != today) 0 else prefs[WATER_ML] ?: 0
    }

    val waterGlassMl: Flow<Int> = context.dataStore.data.map { prefs ->
        WaterGoal.clampGlass(prefs[WATER_GLASS] ?: WaterGoal.GLASS_ML)
    }

    suspend fun currentWaterGlass(): Int =
        WaterGoal.clampGlass(context.dataStore.data.first()[WATER_GLASS] ?: WaterGoal.GLASS_ML)

    suspend fun updateWaterGlass(ml: Int) {
        context.dataStore.edit { it[WATER_GLASS] = WaterGoal.clampGlass(ml) }
    }

    val mealPlates: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        decodeStringMap(prefs[MEAL_PLATES])
    }

    val mealPicks: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        decodeIntMap(prefs[MEAL_PICKS])
    }

    suspend fun setMealPick(title: String, pick: Int) {
        context.dataStore.edit { prefs ->
            val next = decodeIntMap(prefs[MEAL_PICKS]).toMutableMap()
            next[title] = pick.coerceAtLeast(0)
            prefs[MEAL_PICKS] = encodeIntMap(next)
        }
    }

    suspend fun setMealPlate(title: String, text: String?) {
        context.dataStore.edit { prefs ->
            val next = decodeStringMap(prefs[MEAL_PLATES]).toMutableMap()
            val clean = text?.trim().orEmpty()
            if (clean.isEmpty()) next.remove(title) else next[title] = clean
            prefs[MEAL_PLATES] = encodeStringMap(next)
        }
    }

    suspend fun cycleMealPlate(title: String, suggestionCount: Int) {
        if (suggestionCount <= 0) return
        context.dataStore.edit { prefs ->
            val picks = decodeIntMap(prefs[MEAL_PICKS]).toMutableMap()
            val plates = decodeStringMap(prefs[MEAL_PLATES]).toMutableMap()
            picks[title] = ((picks[title] ?: 0) + 1) % suggestionCount
            plates.remove(title)
            prefs[MEAL_PICKS] = encodeIntMap(picks)
            prefs[MEAL_PLATES] = encodeStringMap(plates)
        }
    }

    suspend fun mealMenuVersion(): Int =
        context.dataStore.data.first()[MEAL_MENU] ?: 0

    suspend fun setMealMenuVersion(version: Int) {
        context.dataStore.edit { it[MEAL_MENU] = version }
    }

    suspend fun clearMealChoices() {
        context.dataStore.edit {
            it.remove(MEAL_PLATES)
            it.remove(MEAL_PICKS)
        }
    }

    suspend fun waterMlToday(): Int {
        val prefs = context.dataStore.data.first()
        val today = LocalDate.now().toEpochDay()
        return if (prefs[WATER_DAY] != today) 0 else prefs[WATER_ML] ?: 0
    }

    suspend fun addWaterGlass(ml: Int? = null): Int {
        val sip = WaterGoal.clampGlass(ml ?: currentWaterGlass())
        var total = 0
        context.dataStore.edit { prefs ->
            val today = LocalDate.now().toEpochDay()
            val current = if (prefs[WATER_DAY] != today) 0 else prefs[WATER_ML] ?: 0
            total = current + sip
            prefs[WATER_DAY] = today
            prefs[WATER_ML] = total
            prefs[WATER_LOG] = encodeWaterLog(parseWaterLog(prefs[WATER_LOG]) + (today to total))
        }
        return total
    }

    suspend fun waterLog(): Map<Long, Int> {
        val prefs = context.dataStore.data.first()
        val log = parseWaterLog(prefs[WATER_LOG]).toMutableMap()
        val today = LocalDate.now().toEpochDay()
        val todayMl = if (prefs[WATER_DAY] != today) 0 else prefs[WATER_ML] ?: 0
        if (todayMl > 0) log[today] = todayMl
        return log
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun snapshotEntries(): org.json.JSONArray {
        val prefs = context.dataStore.data.first()
        val arr = org.json.JSONArray()
        prefs.asMap().forEach { (key, value) ->
            val o = org.json.JSONObject().put("n", key.name)
            when (value) {
                is Boolean -> {
                    o.put("t", "b")
                    o.put("v", value)
                }
                is Int -> {
                    o.put("t", "i")
                    o.put("v", value)
                }
                is Long -> {
                    o.put("t", "l")
                    o.put("v", value)
                }
                is Float -> {
                    o.put("t", "f")
                    o.put("v", value.toDouble())
                }
                is String -> {
                    o.put("t", "s")
                    o.put("v", value)
                }
                is Set<*> -> {
                    o.put("t", "ss")
                    o.put("v", org.json.JSONArray(value.map { it.toString() }))
                }
                else -> return@forEach
            }
            arr.put(o)
        }
        return arr
    }

    suspend fun restoreEntries(arr: org.json.JSONArray) {
        context.dataStore.edit { prefs ->
            prefs.clear()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("n")
                if (name.isBlank()) continue
                when (o.optString("t")) {
                    "b" -> prefs[booleanPreferencesKey(name)] = o.optBoolean("v")
                    "i" -> prefs[intPreferencesKey(name)] = o.optInt("v")
                    "l" -> prefs[longPreferencesKey(name)] = o.optLong("v")
                    "f" -> prefs[floatPreferencesKey(name)] = o.optDouble("v").toFloat()
                    "s" -> prefs[stringPreferencesKey(name)] = o.optString("v")
                    "ss" -> {
                        val set = mutableSetOf<String>()
                        val values = o.optJSONArray("v")
                        if (values != null) {
                            for (j in 0 until values.length()) set += values.optString(j)
                        }
                        prefs[stringSetPreferencesKey(name)] = set
                    }
                }
            }
        }
    }

    val catchUp: Flow<CatchUpPrefs> = context.dataStore.data.map { prefs ->
        CatchUpPrefs(
            weekStart = prefs[CATCHUP_WEEK],
            mode = prefs[CATCHUP_MODE],
            overrides = CatchUpEngine.decodeOverrides(prefs[CATCHUP_OVERRIDES])
        )
    }

    suspend fun currentCatchUp(): CatchUpPrefs {
        val prefs = context.dataStore.data.first()
        return CatchUpPrefs(
            weekStart = prefs[CATCHUP_WEEK],
            mode = prefs[CATCHUP_MODE],
            overrides = CatchUpEngine.decodeOverrides(prefs[CATCHUP_OVERRIDES])
        )
    }

    suspend fun saveCatchUp(mode: String, weekStart: Long, overrides: Map<java.time.DayOfWeek, Char> = emptyMap()) {
        context.dataStore.edit {
            it[CATCHUP_WEEK] = weekStart
            it[CATCHUP_MODE] = mode
            it[CATCHUP_OVERRIDES] = CatchUpEngine.encodeOverrides(overrides)
        }
    }

    suspend fun clearCatchUp() {
        context.dataStore.edit {
            it.remove(CATCHUP_WEEK)
            it.remove(CATCHUP_MODE)
            it.remove(CATCHUP_OVERRIDES)
        }
    }

    private fun Preferences.toConfig(): RoutineConfig {
        val focus = TrainingFocus.valueOf(this[FOCUS] ?: TrainingFocus.HYPERTROPHY.name)
        val days = this[DAYS].orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .map { DayOfWeek.valueOf(it) }
        val groups = this[GROUPS].orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .map { MuscleGroup.valueOf(it) }
            .toSet()
        val avoided = this[AVOIDED].orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .map { MuscleGroup.valueOf(it) }
            .toSet()
        val adapted = this[ADAPTED].orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .map { MuscleGroup.valueOf(it) }
            .toSet()
        val goals = this[GOALS].orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .map { TrainingFocus.valueOf(it) }
            .toSet()
            .ifEmpty { setOf(focus) }
        val body = this[BODY]?.let { BodyProfile.valueOf(it) } ?: BodyProfile.MALE
        val experience = this[EXPERIENCE]?.let { ExperienceLevel.valueOf(it) } ?: ExperienceLevel.INTERMEDIATE
        val split = this[SPLIT]?.let { SplitType.valueOf(it) }
            ?: RoutineGenerator().suggestSplit(days.size.coerceAtLeast(3), goals, experience)
        return RoutineConfig(
            trainingDays = days,
            focus = focus,
            bodyProfile = body,
            experience = experience,
            avoidedGroups = avoided,
            adaptedGroups = adapted,
            specificGroups = groups,
            goals = goals,
            circumferences = BodyCircumferences.decode(this[CIRC]),
            advancedTechniquesEnabled = this[TECHNIQUES] == true || experience == ExperienceLevel.ADVANCED,
            autoRestEnabled = this[AUTO_REST] != false,
            autoFichaSwap = this[AUTO_FICHA] != false,
            fichaLockedBlock = this[FICHA_LOCKED] ?: 0,
            age = this[AGE] ?: 28,
            weightKg = this[WEIGHT] ?: 75f,
            heightCm = this[HEIGHT] ?: 175f,
            mealCount = this[MEALS] ?: 4,
            splitType = split,
            cardioPreference = this[CARDIO_PREF]?.let { runCatching { CardioPreference.valueOf(it) }.getOrNull() }
                ?: CardioPreference.TREADMILL,
            programStartEpochDay = this[PROGRAM_START] ?: LocalDate.now().toEpochDay(),
            targetWeightKg = this[TARGET_WEIGHT] ?: 0f,
            dayActivity = this[DAY_ACTIVITY]?.let { runCatching { DayActivity.valueOf(it) }.getOrNull() }
                ?: DayActivity.DESK,
            sleepBand = this[SLEEP_BAND]?.let { runCatching { SleepBand.valueOf(it) }.getOrNull() }
                ?: SleepBand.GOOD,
            sessionLength = this[SESSION_LENGTH]?.let { runCatching { SessionLength.valueOf(it) }.getOrNull() }
                ?: SessionLength.STANDARD,
            trainPlace = this[TRAIN_PLACE]?.let { runCatching { TrainPlace.valueOf(it) }.getOrNull() }
                ?: TrainPlace.GYM,
            dietStyle = this[DIET_STYLE]?.let { runCatching { DietStyle.valueOf(it) }.getOrNull() }
                ?: DietStyle.OMNIVORE,
            supplements = this[SUPPLEMENTS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .mapNotNull { runCatching { SupplementKind.valueOf(it) }.getOrNull() }
                .toSet(),
            nutritionEnabled = this[NUTRITION] != false,
            dietDeltaKcal = this[DIET_DELTA] ?: 0
        )
    }

    private fun parseWaterLog(raw: String?): Map<Long, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size != 2) return@mapNotNull null
            val day = bits[0].toLongOrNull() ?: return@mapNotNull null
            val ml = bits[1].toIntOrNull() ?: return@mapNotNull null
            day to ml
        }.toMap()
    }

    private fun encodeWaterLog(log: Map<Long, Int>): String =
        log.entries.sortedBy { it.key }.takeLast(60).joinToString(",") { "${it.key}:${it.value}" }

    private fun encodeStringMap(map: Map<String, String>): String =
        map.entries.joinToString("\u001e") { "${it.key}\u001f${it.value}" }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split('\u001e').mapNotNull { part ->
            val i = part.indexOf('\u001f')
            if (i <= 0) return@mapNotNull null
            part.substring(0, i) to part.substring(i + 1)
        }.toMap()
    }

    private fun encodeIntMap(map: Map<String, Int>): String =
        map.entries.joinToString("\u001e") { "${it.key}\u001f${it.value}" }

    private fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split('\u001e').mapNotNull { part ->
            val i = part.indexOf('\u001f')
            if (i <= 0) return@mapNotNull null
            val value = part.substring(i + 1).toIntOrNull() ?: return@mapNotNull null
            part.substring(0, i) to value
        }.toMap()
    }

    private fun encodeFloatMap(map: Map<String, Float>): String =
        map.entries.joinToString("\u001e") { "${it.key}\u001f${it.value}" }

    private fun decodeFloatMap(raw: String?): Map<String, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split('\u001e').mapNotNull { part ->
            val i = part.indexOf('\u001f')
            if (i <= 0) return@mapNotNull null
            val value = part.substring(i + 1).toFloatOrNull() ?: return@mapNotNull null
            part.substring(0, i) to value
        }.toMap()
    }

    private fun encodeMeals(meals: List<MealPlan>): String =
        meals.joinToString("\u001e") { meal ->
            listOf(
                meal.index.toString(),
                meal.title.replace('\u001f', ' ').replace('\u001e', ' '),
                meal.calories.toString(),
                meal.proteinG.toString(),
                meal.carbsG.toString(),
                meal.fatG.toString(),
                meal.suggestions.joinToString("||")
            ).joinToString("\u001f")
        }

    private fun decodeMeals(raw: String?): List<MealPlan> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\u001e').mapNotNull { part ->
            val bits = part.split('\u001f')
            if (bits.size < 6) return@mapNotNull null
            MealPlan(
                index = bits[0].toIntOrNull() ?: return@mapNotNull null,
                title = bits[1],
                calories = bits[2].toIntOrNull() ?: 0,
                proteinG = bits[3].toIntOrNull() ?: 0,
                carbsG = bits[4].toIntOrNull() ?: 0,
                fatG = bits[5].toIntOrNull() ?: 0,
                suggestions = bits.getOrNull(6).orEmpty().split("||").filter { it.isNotBlank() }
            )
        }
    }

    private companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val FOCUS = stringPreferencesKey("focus")
        val SPLIT = stringPreferencesKey("split")
        val DAYS = stringPreferencesKey("days")
        val GROUPS = stringPreferencesKey("groups")
        val AVOIDED = stringPreferencesKey("avoided")
        val BODY = stringPreferencesKey("body")
        val EXPERIENCE = stringPreferencesKey("experience")
        val TECHNIQUES = booleanPreferencesKey("techniques")
        val AUTO_REST = booleanPreferencesKey("auto_rest")
        val AUTO_FICHA = booleanPreferencesKey("auto_ficha_swap")
        val FICHA_LOCKED = intPreferencesKey("ficha_locked_block")
        val AGE = intPreferencesKey("age")
        val WEIGHT = floatPreferencesKey("weight")
        val HEIGHT = floatPreferencesKey("height")
        val MEALS = intPreferencesKey("meals")
        val SOUND_CUE = stringPreferencesKey("sound_cue")
        val VOICE_COACH = booleanPreferencesKey("voice_coach")
        val PROXIMITY = booleanPreferencesKey("proximity")
        val ASK_FEEL = booleanPreferencesKey("ask_feel")
        val OLED_BLACK = booleanPreferencesKey("oled_black")
        val WATER_REMINDER = booleanPreferencesKey("water_reminder")
        val WORKOUT_REMINDER = booleanPreferencesKey("workout_reminder")
        val WORKOUT_HOUR = intPreferencesKey("workout_remind_hour")
        val WORKOUT_MINUTE = intPreferencesKey("workout_remind_minute")
        val REST_ALERT = booleanPreferencesKey("rest_alert")
        val REST_ENDS = longPreferencesKey("rest_ends_at")
        val REST_TOTAL = intPreferencesKey("rest_total")
        val REST_PAUSED = booleanPreferencesKey("rest_paused")
        val REST_LEFT = intPreferencesKey("rest_left")
        val EXTRA_MEALS = stringPreferencesKey("extra_meals")
        val EXTRA_MEAL_DAY = longPreferencesKey("extra_meal_day")
        val SHOP_GOT = stringSetPreferencesKey("shop_got")
        val GOALS = stringPreferencesKey("goals")
        val ADAPTED = stringPreferencesKey("adapted")
        val CIRC = stringPreferencesKey("circ")
        val CIRC_LOG = stringPreferencesKey("circ_log")
        val CARDIO_PREF = stringPreferencesKey("cardio_pref")
        val TARGET_WEIGHT = floatPreferencesKey("target_weight_kg")
        val DAY_ACTIVITY = stringPreferencesKey("day_activity")
        val SLEEP_BAND = stringPreferencesKey("sleep_band")
        val SESSION_LENGTH = stringPreferencesKey("session_length")
        val TRAIN_PLACE = stringPreferencesKey("train_place")
        val DIET_STYLE = stringPreferencesKey("diet_style")
        val SUPPLEMENTS = stringPreferencesKey("supplements")
        val NUTRITION = booleanPreferencesKey("nutrition_enabled")
        val DELOAD_APPLIED_WEEK = longPreferencesKey("deload_applied_week")
        val DELOAD_SNOOZED_WEEK = longPreferencesKey("deload_snoozed_week")
        val FICHA_CYCLE_SNOOZE = longPreferencesKey("ficha_cycle_snooze")
        val FICHA_SEEN_BLOCK = intPreferencesKey("ficha_seen_block")
        val DIET_DELTA = intPreferencesKey("diet_delta_kcal")
        val WEIGHT_LOG = stringPreferencesKey("weight_log")
        val DIET_ADJUST_WEEK = longPreferencesKey("diet_adjust_week")
        val DIET_ASK_SNOOZE = longPreferencesKey("diet_ask_snooze")
        val DIET_NOTICE_H = stringPreferencesKey("diet_notice_h")
        val DIET_NOTICE_B = stringPreferencesKey("diet_notice_b")
        val WATER_DAY = longPreferencesKey("water_day")
        val WATER_ML = intPreferencesKey("water_ml")
        val WATER_LOG = stringPreferencesKey("water_log")
        val WATER_GLASS = intPreferencesKey("water_glass_ml")
        val MEAL_PLATES = stringPreferencesKey("meal_plates")
        val MEAL_PICKS = stringPreferencesKey("meal_picks")
        val MEAL_MENU = intPreferencesKey("meal_menu_version")
        val CATCHUP_WEEK = longPreferencesKey("catchup_week")
        val CATCHUP_MODE = stringPreferencesKey("catchup_mode")
        val CATCHUP_OVERRIDES = stringPreferencesKey("catchup_overrides")
        val PROGRAM_START = longPreferencesKey("program_start")
        val NEXT_LOAD = stringPreferencesKey("next_load")
    }
}
