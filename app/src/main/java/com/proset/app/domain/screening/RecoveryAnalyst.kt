package com.proset.app.domain.screening

import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.model.GeneratedSession
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.TrainingFocus
import com.proset.app.domain.model.WeeklyPlan
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Recado de recuperação depois do treino. Não trava o app.
 *
 * Local: 24–48 h na hipertrofia típica (Schoenfeld). Axial (agachamento/terra)
 * pede mais por demanda neural. Isolador de braço volta antes.
 */
object RecoveryAnalyst {

    data class Stimulus(
        val exerciseId: String,
        val muscle: MuscleGroup,
        val setsDone: Int
    )

    data class GroupNeed(
        val muscle: String,
        val hours: Int,
        val band: String
    )

    data class Report(
        val hours: Int,
        val hoursLabel: String,
        val readyLabel: String,
        val nextHours: Int,
        val nextLabel: String,
        val overlap: Boolean,
        val verdict: String,
        val groups: List<GroupNeed>,
        val note: String = "Não trava o ProSet. É o recado do staff — o músculo cresce na recuperação."
    )

    fun analyze(
        stimuli: List<Stimulus>,
        config: RoutineConfig,
        next: Pair<LocalDate, GeneratedSession>?,
        now: LocalDateTime = LocalDateTime.now()
    ): Report? {
        val lifts = stimuli.filter { it.setsDone > 0 && it.muscle != MuscleGroup.CARDIO }
        if (lifts.isEmpty()) return null
        val strength = TrainingFocus.STRENGTH in config.effectiveGoals
        val byMuscle = lifts.groupBy { it.muscle }.map { (muscle, items) ->
            val hours = items.maxOf { hoursFor(it, config.age, strength) }
            GroupNeed(
                muscle = muscle.label,
                hours = hours,
                band = bandFor(hours)
            )
        }.sortedByDescending { it.hours }
        val hours = byMuscle.maxOf { it.hours }
        val readyAt = now.plusHours(hours.toLong())
        val nextAt = next?.first?.atTime(7, 0)
        val nextHours = nextAt?.let { ChronoUnit.HOURS.between(now, it).toInt().coerceAtLeast(1) } ?: (hours + 24)
        val nextMuscles = next?.second?.exercises?.map { it.definition.muscleGroup }?.toSet().orEmpty()
        val trained = lifts.map { it.muscle }.toSet()
        val overlap = nextMuscles.intersect(trained).any { it != MuscleGroup.CORE && it != MuscleGroup.CARDIO }
        val nextTitle = next?.let { (day, session) ->
            val dayName = day.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale("pt", "BR"))
                .replaceFirstChar { it.titlecase(Locale("pt", "BR")) }
            "$dayName · ${session.title}"
        } ?: "Próximo treino da grade"
        return Report(
            hours = hours,
            hoursLabel = formatHours(hours),
            readyLabel = readyAt.format(DateTimeFormatter.ofPattern("EEEE, HH'h'", Locale("pt", "BR")))
                .replaceFirstChar { it.titlecase(Locale("pt", "BR")) },
            nextHours = nextHours,
            nextLabel = nextTitle,
            overlap = overlap,
            verdict = verdict(hours, nextHours, overlap, byMuscle.first().muscle),
            groups = byMuscle
        )
    }

    fun nextSession(config: RoutineConfig, plan: WeeklyPlan, from: LocalDate = LocalDate.now()): Pair<LocalDate, GeneratedSession>? {
        for (add in 1..7) {
            val day = from.plusDays(add.toLong())
            if (day.dayOfWeek in config.trainingDays) {
                val session = plan.sessionsByDay[day.dayOfWeek] ?: continue
                return day to session
            }
        }
        return null
    }

    private fun hoursFor(item: Stimulus, age: Int, strength: Boolean): Int {
        val def = ExerciseCatalog.get(item.exerciseId)
        if (def?.kind == MovementKind.CARDIO) return 16
        val axial = def?.isAxial == true || item.exerciseId in AXIAL
        val compound = def?.isCompound != false
        var hours = when {
            axial -> 56
            compound && item.muscle == MuscleGroup.LEGS -> 48
            compound -> 40
            item.muscle in SMALL -> 28
            else -> 36
        }
        if (item.setsDone >= 4 && compound) hours += 8
        if (strength && (axial || compound)) hours += 8
        hours += when {
            age >= 60 -> 16
            age >= 50 -> 10
            age < 18 -> 6
            else -> 0
        }
        return hours.coerceIn(18, 72)
    }

    private fun bandFor(hours: Int): String = when {
        hours >= 56 -> "48–72 h"
        hours >= 40 -> "36–48 h"
        hours >= 30 -> "24–36 h"
        else -> "18–24 h"
    }

    private fun formatHours(hours: Int): String =
        if (hours >= 48) "${hours / 24} dias" else "$hours h"

    private fun verdict(need: Int, gap: Int, overlap: Boolean, topMuscle: String): String {
        val muscle = topMuscle.lowercase()
        return when {
            gap >= need && !overlap ->
                "A próxima sessão cai depois da janela de $need h. O $muscle de hoje já terá descansado."
            gap >= need && overlap ->
                "O relógio fecha ($gap h até o próximo, $need h pedidas). Mesmo grupo volta — pode ir, carga honesta."
            !overlap ->
                "Amanhã (ou o próximo dia) é outro mapa muscular. Pode treinar; o $muscle de hoje ainda recupera em segundo plano."
            else ->
                "O mesmo grupo volta em $gap h, antes das $need h que hoje pediu. O app não trava. Se for, vai mais leve."
        }
    }

    private val AXIAL = setOf("agachamento", "agachamento_frontal", "levantamento_terra", "stiff", "terra_romeno")
    private val SMALL = setOf(MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.CALVES)
}
