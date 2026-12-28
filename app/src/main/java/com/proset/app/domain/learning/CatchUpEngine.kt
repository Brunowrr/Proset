package com.proset.app.domain.learning

import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.domain.model.GeneratedSession
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.PlannedExercise
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.WeeklyPlan
import com.proset.app.domain.screening.ProgramBrain
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

data class CatchUpPrefs(
    val weekStart: Long? = null,
    val mode: String? = null,
    val overrides: Map<DayOfWeek, Char> = emptyMap()
)

data class CatchUpAdvice(
    val headline: String,
    val body: String,
    val pushLabel: String,
    val mergeLabel: String?,
    val dismissLabel: String = "Seguir a grade",
    val canMerge: Boolean,
    val canApply: Boolean,
    val weekStart: Long,
    val overrides: Map<DayOfWeek, Char>,
    val pushSession: GeneratedSession,
    val mergeSession: GeneratedSession?
)

/**
 * Detecta treino perdido nesta semana (segunda–hoje) e monta duas saídas:
 * empurrar o que faltou para os dias que restam, ou juntar se os grupos combinam.
 */
object CatchUpEngine {

    const val MODE_PUSH = "PUSH"
    const val MODE_MERGE = "MERGE"
    const val MODE_DISMISS = "DISMISS"

    fun advise(
        config: RoutineConfig,
        plan: WeeklyPlan,
        history: List<WorkoutDayEntity>,
        today: LocalDate = LocalDate.now(),
        resolved: CatchUpPrefs = CatchUpPrefs(),
        todayHasProgress: Boolean = false,
        todayCompleted: Boolean = false
    ): CatchUpAdvice? {
        if (today.dayOfWeek !in config.trainingDays) return null
        if (todayCompleted) return null
        val weekStart = DeloadEngine.weekStart(today.toEpochDay())
        if (resolved.weekStart == weekStart && resolved.mode in setOf(MODE_PUSH, MODE_MERGE, MODE_DISMISS)) {
            return null
        }
        val weekEnd = LocalDate.ofEpochDay(weekStart + 6)
        val datesThisWeek = generateSequence(LocalDate.ofEpochDay(weekStart)) { it.plusDays(1) }
            .takeWhile { !it.isAfter(weekEnd) }
            .filter { it.dayOfWeek in config.trainingDays }
            .toList()
        val missedDates = datesThisWeek.filter { it.isBefore(today) && !completedOn(it, history) }
        val remainingDates = datesThisWeek.filter { !it.isBefore(today) }
        if (missedDates.isEmpty() || remainingDates.isEmpty()) return null

        val missed = missedDates.mapNotNull { date ->
            val session = plan.sessionsByDay[date.dayOfWeek] ?: return@mapNotNull null
            date to session
        }
        if (missed.isEmpty()) return null

        val originalRemaining = remainingDates.mapNotNull { date ->
            plan.sessionsByDay[date.dayOfWeek]?.let { date to it }
        }
        val queue = missed.map { it.second } + originalRemaining.map { it.second }
        val assigned = remainingDates.mapIndexed { index, date ->
            date.dayOfWeek to queue[index]
        }.toMap()
        val overrides = assigned.mapValues { it.value.letter }
        val pushSession = assigned[today.dayOfWeek] ?: missed.first().second
        val todaySession = plan.sessionsByDay[today.dayOfWeek] ?: return null
        val firstMiss = missed.first().second
        val canMerge = complementary(firstMiss, todaySession)
        val cap = (ProgramBrain.exerciseCap(config) + 1).coerceAtMost(8)
        val mergeSession = if (canMerge) mergeTwo(firstMiss, todaySession, cap) else null

        val weekday = weekdayShort(missed.first().first.dayOfWeek)
        val missTitle = firstMiss.title
        val later = remainingDates.drop(1)
        val headline = if (missed.size == 1) {
            "Faltou $weekday ($missTitle)"
        } else {
            val bits = missed.joinToString(" e ") { "${weekdayShort(it.first.dayOfWeek)} (${it.second.title})" }
            "Faltaram $bits"
        }
        val pushLabel: String
        val body: String
        if (later.isEmpty()) {
            pushLabel = "Fazer $missTitle hoje"
            body = "Semana não precisa ir embora. Eu coloco $missTitle no lugar de ${todaySession.title}. " +
                "${todaySession.title} fica para a semana que vem."
        } else {
            val nextDate = later.first()
            val nextSession = assigned[nextDate.dayOfWeek]
            pushLabel = "Reordenar a semana"
            body = "Eu empurro o que faltou: hoje vira $missTitle" +
                (if (nextSession != null) " e ${weekdayShort(nextDate.dayOfWeek)} fica ${nextSession.title}" else "") +
                ". O que não couber nesta semana volta na grade normal."
        }
        val mergeNote = when {
            mergeSession == null ->
                "Perna com um treino curto de superior eu não junto — o volume explode. Melhor empurrar."
            else ->
                "Se preferir, junto ${firstMiss.title} com ${todaySession.title} numa sessão só, um pouco mais longa, sem repetir o mesmo aparelho."
        }
        val fullBody = listOf(body, mergeNote).joinToString(" ")
        return CatchUpAdvice(
            headline = headline,
            body = fullBody,
            pushLabel = pushLabel,
            mergeLabel = if (canMerge) "Juntar com o treino de hoje" else null,
            canMerge = canMerge,
            canApply = !todayHasProgress,
            weekStart = weekStart,
            overrides = overrides,
            pushSession = pushSession,
            mergeSession = mergeSession
        )
    }

    fun complementary(a: GeneratedSession, b: GeneratedSession): Boolean {
        val ma = liftMuscles(a)
        val mb = liftMuscles(b)
        if (ma.isEmpty() || mb.isEmpty()) return false
        if (isFullBody(ma) && isFullBody(mb)) return false
        val aLegs = isLegSession(ma)
        val bLegs = isLegSession(mb)
        if (aLegs && bLegs) return false
        if (aLegs xor bLegs) {
            val upper = if (aLegs) mb else ma
            return MuscleGroup.CHEST in upper && MuscleGroup.BACK in upper
        }
        return true
    }

    fun mergeTwo(missed: GeneratedSession, today: GeneratedSession, cap: Int): GeneratedSession {
        val seen = mutableSetOf<String>()
        val lifts = mutableListOf<PlannedExercise>()
        (liftsOf(missed) + liftsOf(today)).forEach { exercise ->
            if (seen.add(exercise.definition.id)) lifts += exercise
        }
        val chosen = (lifts.filter { it.definition.isCompound } + lifts.filter { !it.definition.isCompound })
            .take(cap)
        val extras = listOfNotNull(
            accessory(today, missed) { it.definition.muscleGroup == MuscleGroup.CORE },
            accessory(today, missed) {
                it.definition.kind == MovementKind.CARDIO || it.definition.muscleGroup == MuscleGroup.CARDIO
            }
        )
        return GeneratedSession(
            letter = missed.letter,
            title = "${missed.title} + ${today.title}",
            subtitle = "Sessão junta · volume cortado para caber no dia",
            exercises = chosen + extras
        )
    }

    fun encodeOverrides(map: Map<DayOfWeek, Char>): String =
        map.entries.joinToString(",") { "${it.key.name}:${it.value}" }

    fun decodeOverrides(raw: String?): Map<DayOfWeek, Char> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size != 2) return@mapNotNull null
            val day = runCatching { DayOfWeek.valueOf(bits[0]) }.getOrNull() ?: return@mapNotNull null
            val letter = bits[1].trim().firstOrNull() ?: return@mapNotNull null
            day to letter
        }.toMap()
    }

    private fun completedOn(date: LocalDate, history: List<WorkoutDayEntity>): Boolean =
        history.any { it.epochDay == date.toEpochDay() && it.completed }

    private fun weekdayShort(day: DayOfWeek): String =
        day.getDisplayName(java.time.format.TextStyle.FULL, Locale("pt", "BR"))
            .lowercase(Locale("pt", "BR"))
            .replace("-feira", "")

    private fun liftsOf(session: GeneratedSession): List<PlannedExercise> =
        session.exercises.filterNot { accessoryOf(it) }

    private fun accessoryOf(exercise: PlannedExercise): Boolean {
        val group = exercise.definition.muscleGroup
        return group == MuscleGroup.CORE ||
            group == MuscleGroup.CARDIO ||
            exercise.definition.kind == MovementKind.CARDIO
    }

    private fun accessory(
        today: GeneratedSession,
        missed: GeneratedSession,
        predicate: (PlannedExercise) -> Boolean
    ): PlannedExercise? =
        today.exercises.firstOrNull(predicate) ?: missed.exercises.firstOrNull(predicate)

    private fun liftMuscles(session: GeneratedSession): Set<MuscleGroup> =
        liftsOf(session).map { it.definition.muscleGroup }.toSet() - MuscleGroup.CALVES

    private fun isLegSession(muscles: Set<MuscleGroup>): Boolean =
        muscles.isNotEmpty() && muscles.all { it == MuscleGroup.LEGS }

    private fun isFullBody(muscles: Set<MuscleGroup>): Boolean =
        MuscleGroup.LEGS in muscles &&
            (MuscleGroup.CHEST in muscles || MuscleGroup.BACK in muscles)
}
