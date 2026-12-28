package com.proset.app.data.backup

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.proset.app.data.local.ProSetDatabase
import com.proset.app.data.local.entity.DietMealEntity
import com.proset.app.data.local.entity.DietPlanEntity
import com.proset.app.data.local.entity.FoodLogEntity
import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.data.local.entity.UserEntity
import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.data.local.entity.WorkoutExerciseEntity
import com.proset.app.data.local.entity.WorkoutSetEntity
import com.proset.app.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Cópia local: treino, comida e cargas. Sem nuvem. */
class LocalVault(
    private val db: ProSetDatabase,
    private val prefs: UserPreferencesRepository
) {
    private val workouts get() = db.workoutDao()
    private val diet get() = db.userDietDao()

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        JSONObject()
            .put("app", APP)
            .put("kind", KIND)
            .put("v", VERSION)
            .put("savedAt", System.currentTimeMillis())
            .put("prefs", prefs.snapshotEntries())
            .put("user", diet.getUser()?.let { userJson(it) } ?: JSONObject.NULL)
            .put("plan", diet.getPlan()?.let { planJson(it) } ?: JSONObject.NULL)
            .put("meals", jsonArray(diet.dumpMeals().map { mealJson(it) }))
            .put("food", jsonArray(diet.dumpFood().map { foodJson(it) }))
            .put("days", jsonArray(workouts.dumpDays().map { dayJson(it) }))
            .put("exercises", jsonArray(workouts.dumpExercises().map { exJson(it) }))
            .put("sets", jsonArray(workouts.dumpSets().map { setJson(it) }))
            .put("loads", jsonArray(workouts.getLoads().map { loadJson(it) }))
            .toString()
    }

    suspend fun importJson(raw: String): Boolean = withContext(Dispatchers.IO) {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext false
        if (root.optString("app") != APP || root.optInt("v") != VERSION) return@withContext false
        if (root.optString("kind") == "web") return@withContext false
        val prefArr = root.optJSONArray("prefs") ?: return@withContext false
        db.withTransaction {
            diet.clearFoodLogs()
            workouts.clearDays()
            workouts.clearLoads()
            diet.clearPlans()
            diet.clearUsers()
            root.optJSONObject("user")?.let { diet.upsertUser(userFrom(it)) }
            root.optJSONObject("plan")?.let { diet.upsertPlan(planFrom(it)) }
            val meals = jsonList(root.optJSONArray("meals")) { mealFrom(it) }
            if (meals.isNotEmpty()) diet.insertMeals(meals)
            val food = jsonList(root.optJSONArray("food")) { foodFrom(it) }
            if (food.isNotEmpty()) diet.insertFoodLogs(food)
            val dayId = mutableMapOf<Long, Long>()
            jsonList(root.optJSONArray("days")) { dayFrom(it) }.forEach { day ->
                dayId[day.id] = workouts.insertDay(day.copy(id = 0))
            }
            val exId = mutableMapOf<Long, Long>()
            jsonList(root.optJSONArray("exercises")) { exFrom(it) }.forEach { ex ->
                val parent = dayId[ex.workoutDayId] ?: return@forEach
                exId[ex.id] = workouts.insertExercise(ex.copy(id = 0, workoutDayId = parent))
            }
            val sets = jsonList(root.optJSONArray("sets")) { setFrom(it) }.mapNotNull { set ->
                val parent = exId[set.exerciseRowId] ?: return@mapNotNull null
                set.copy(id = 0, exerciseRowId = parent)
            }
            if (sets.isNotEmpty()) workouts.insertSets(sets)
            jsonList(root.optJSONArray("loads")) { loadFrom(it) }.forEach { load ->
                workouts.insertLoad(load.copy(id = 0))
            }
        }
        prefs.restoreEntries(prefArr)
        true
    }

    suspend fun share(context: Context) {
        val json = exportJson()
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, fileName())
        file.writeText(json)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ProSet · cópia")
            putExtra(Intent.EXTRA_TEXT, "Cópia local do ProSet. Sem nuvem. Em Ajustes, Trazer cópia.")
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Guardar cópia")
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    suspend fun importUri(context: Context, uri: Uri): Boolean {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: return false
        return importJson(raw)
    }

    fun fileName(): String {
        val stamp = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale("pt", "BR")))
        return "proset-copia-$stamp.json"
    }

    private fun userJson(u: UserEntity) = JSONObject()
        .put("age", u.age).put("sex", u.sex).put("weightKg", u.weightKg.toDouble())
        .put("heightCm", u.heightCm.toDouble()).put("experience", u.experience)
        .put("trainingDays", u.trainingDays).put("goal", u.goal).put("splitType", u.splitType)
        .put("avoided", u.avoided).put("adapted", u.adapted).put("goals", u.goals)
        .put("circumferences", u.circumferences).put("autoRest", u.autoRest).put("mealCount", u.mealCount)

    private fun userFrom(o: JSONObject) = UserEntity(
        age = o.optInt("age"),
        sex = o.optString("sex"),
        weightKg = o.optDouble("weightKg").toFloat(),
        heightCm = o.optDouble("heightCm").toFloat(),
        experience = o.optString("experience"),
        trainingDays = o.optString("trainingDays"),
        goal = o.optString("goal"),
        splitType = o.optString("splitType"),
        avoided = o.optString("avoided"),
        adapted = o.optString("adapted"),
        goals = o.optString("goals"),
        circumferences = o.optString("circumferences"),
        autoRest = o.optBoolean("autoRest", true),
        mealCount = o.optInt("mealCount", 4)
    )

    private fun planJson(p: DietPlanEntity) = JSONObject()
        .put("bmi", p.bmi.toDouble()).put("bmiClass", p.bmiClass).put("bmr", p.bmr)
        .put("tdee", p.tdee).put("calories", p.calories).put("proteinG", p.proteinG)
        .put("carbsG", p.carbsG).put("fatG", p.fatG).put("weeklySets", p.weeklySets)
        .put("intensityNote", p.intensityNote)

    private fun planFrom(o: JSONObject) = DietPlanEntity(
        bmi = o.optDouble("bmi").toFloat(),
        bmiClass = o.optString("bmiClass"),
        bmr = o.optInt("bmr"),
        tdee = o.optInt("tdee"),
        calories = o.optInt("calories"),
        proteinG = o.optInt("proteinG"),
        carbsG = o.optInt("carbsG"),
        fatG = o.optInt("fatG"),
        weeklySets = o.optInt("weeklySets"),
        intensityNote = o.optString("intensityNote")
    )

    private fun mealJson(m: DietMealEntity) = JSONObject()
        .put("mealIndex", m.mealIndex).put("title", m.title).put("calories", m.calories)
        .put("proteinG", m.proteinG).put("carbsG", m.carbsG).put("fatG", m.fatG)
        .put("suggestions", m.suggestions)

    private fun mealFrom(o: JSONObject) = DietMealEntity(
        planId = 1,
        mealIndex = o.optInt("mealIndex"),
        title = o.optString("title"),
        calories = o.optInt("calories"),
        proteinG = o.optInt("proteinG"),
        carbsG = o.optInt("carbsG"),
        fatG = o.optInt("fatG"),
        suggestions = o.optString("suggestions")
    )

    private fun foodJson(f: FoodLogEntity) = JSONObject()
        .put("title", f.title).put("food", f.food).put("epochDay", f.epochDay)
        .put("timeLabel", f.timeLabel).put("proteinG", f.proteinG).put("carbsG", f.carbsG)
        .put("fatG", f.fatG).put("calories", f.calories).put("mealIndex", f.mealIndex)

    private fun foodFrom(o: JSONObject) = FoodLogEntity(
        title = o.optString("title"),
        food = o.optString("food"),
        epochDay = o.optLong("epochDay"),
        timeLabel = o.optString("timeLabel"),
        proteinG = o.optInt("proteinG"),
        carbsG = o.optInt("carbsG"),
        fatG = o.optInt("fatG"),
        calories = o.optInt("calories"),
        mealIndex = o.optInt("mealIndex")
    )

    private fun dayJson(d: WorkoutDayEntity) = JSONObject()
        .put("id", d.id).put("epochDay", d.epochDay).put("letter", d.letter)
        .put("title", d.title).put("subtitle", d.subtitle).put("splitType", d.splitType)
        .put("completed", d.completed)
        .put("finishedAtMillis", d.finishedAtMillis ?: JSONObject.NULL)

    private fun dayFrom(o: JSONObject) = WorkoutDayEntity(
        id = o.optLong("id"),
        epochDay = o.optLong("epochDay"),
        letter = o.optString("letter"),
        title = o.optString("title"),
        subtitle = o.optString("subtitle"),
        splitType = o.optString("splitType"),
        completed = o.optBoolean("completed"),
        finishedAtMillis = if (o.isNull("finishedAtMillis")) null else o.optLong("finishedAtMillis")
    )

    private fun exJson(e: WorkoutExerciseEntity) = JSONObject()
        .put("id", e.id).put("workoutDayId", e.workoutDayId).put("exerciseId", e.exerciseId)
        .put("name", e.name).put("muscleGroup", e.muscleGroup).put("equipment", e.equipment)
        .put("setsCount", e.setsCount).put("reps", e.reps).put("restSeconds", e.restSeconds)
        .put("technique", e.technique ?: JSONObject.NULL)
        .put("pairedExerciseId", e.pairedExerciseId ?: JSONObject.NULL)
        .put("notes", e.notes).put("gifUri", e.gifUri).put("executionTips", e.executionTips)
        .put("sortOrder", e.sortOrder).put("completed", e.completed)

    private fun exFrom(o: JSONObject) = WorkoutExerciseEntity(
        id = o.optLong("id"),
        workoutDayId = o.optLong("workoutDayId"),
        exerciseId = o.optString("exerciseId"),
        name = o.optString("name"),
        muscleGroup = o.optString("muscleGroup"),
        equipment = o.optString("equipment"),
        setsCount = o.optInt("setsCount"),
        reps = o.optString("reps"),
        restSeconds = o.optInt("restSeconds"),
        technique = o.optString("technique").takeIf { it.isNotBlank() && !o.isNull("technique") },
        pairedExerciseId = o.optString("pairedExerciseId").takeIf { it.isNotBlank() && !o.isNull("pairedExerciseId") },
        notes = o.optString("notes"),
        gifUri = o.optString("gifUri"),
        executionTips = o.optString("executionTips"),
        sortOrder = o.optInt("sortOrder"),
        completed = o.optBoolean("completed")
    )

    private fun setJson(s: WorkoutSetEntity) = JSONObject()
        .put("id", s.id).put("exerciseRowId", s.exerciseRowId).put("setIndex", s.setIndex)
        .put("targetReps", s.targetReps)
        .put("loadKg", s.loadKg?.toDouble() ?: JSONObject.NULL)
        .put("completed", s.completed)

    private fun setFrom(o: JSONObject) = WorkoutSetEntity(
        id = o.optLong("id"),
        exerciseRowId = o.optLong("exerciseRowId"),
        setIndex = o.optInt("setIndex"),
        targetReps = o.optString("targetReps"),
        loadKg = if (o.isNull("loadKg")) null else o.optDouble("loadKg").toFloat(),
        completed = o.optBoolean("completed")
    )

    private fun loadJson(l: LoadHistoryEntity) = JSONObject()
        .put("exerciseId", l.exerciseId).put("epochDay", l.epochDay)
        .put("loadKg", l.loadKg.toDouble()).put("reps", l.reps)

    private fun loadFrom(o: JSONObject) = LoadHistoryEntity(
        exerciseId = o.optString("exerciseId"),
        epochDay = o.optLong("epochDay"),
        loadKg = o.optDouble("loadKg").toFloat(),
        reps = o.optString("reps")
    )

    private fun jsonArray(items: List<JSONObject>): JSONArray {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr
    }

    private fun <T> jsonList(arr: JSONArray?, map: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(map(o))
            }
        }
    }

    companion object {
        const val APP = "proset"
        const val KIND = "android"
        const val VERSION = 1
    }
}
