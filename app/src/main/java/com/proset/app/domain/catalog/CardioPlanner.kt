package com.proset.app.domain.catalog

import com.proset.app.domain.model.CardioPreference
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.TrainingFocus
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * Decide **quando** e **qual** aeróbico entra. Preferência do usuário é o que ele tem
 * (esteira, bike, rua) — não um “todo dia a mesma coisa”.
 */
object CardioPlanner {

    enum class Style(val label: String, val exerciseId: String, val blurb: String) {
        TREADMILL(
            "Esteira",
            "esteira_inclinada",
            "Inclinação. Caminhada que sobe, não corrida."
        ),
        BIKE(
            "Bike",
            "bike_ergometrica",
            "Perna gira, joelho agradece. Sem impacto."
        ),
        WALK(
            "Rua",
            "caminhada",
            "Ar livre. Recuperação que não compete com a carga."
        );

        companion object {
            fun fromExerciseId(id: String): Style = when (id) {
                "bike_ergometrica", "bike_horizontal", "bike_rua" -> BIKE
                "caminhada", "corrida_rua" -> WALK
                else -> TREADMILL
            }
        }
    }

    enum class Slot { FINISHER, WEEKEND }

    data class Assignment(
        val day: DayOfWeek,
        val slot: Slot,
        val style: Style,
        val reps: String,
        val note: String
    )

    data class SessionHint(
        val day: DayOfWeek,
        val firstLiftId: String?,
        val muscles: List<MuscleGroup>
    )

    fun plan(config: RoutineConfig, hints: List<SessionHint>): List<Assignment> {
        if (config.cardioPreference == CardioPreference.OFF || hints.isEmpty()) return emptyList()
        val fat = TrainingFocus.FAT_LOSS in config.effectiveGoals
        val strength = TrainingFocus.STRENGTH in config.effectiveGoals
        val liftDays = hints.map { it.day }.toSet()
        val weekend = weekendDay(liftDays)
        val target = when {
            fat -> 3
            strength -> 1
            else -> if (config.dayCount >= 5) 2 else 2
        }.coerceAtMost(4)
        val useWeekend = weekend != null && (strength || fat || config.dayCount >= 3)
        val finisherBudget = (target - if (useWeekend) 1 else 0).coerceAtLeast(if (useWeekend) 0 else 1)
        val scored = hints.map { it to score(it) }.sortedWith(
            compareByDescending<Pair<SessionHint, Int>> { it.second }.thenBy { it.first.day.value }
        )
        val finishDays = scored.filter { it.second > 0 }.take(finisherBudget).map { it.first.day }.toSet()
        val gymStyle = gymStyle(config)
        val weekendStyle = weekendStyle(config)
        val out = mutableListOf<Assignment>()
        hints.forEach { hint ->
            if (hint.day !in finishDays) return@forEach
            val (reps, note) = finisherDose(fat, strength)
            out += Assignment(hint.day, Slot.FINISHER, gymStyle, reps, note)
        }
        if (useWeekend && weekend != null) {
            val (reps, note) = weekendDose(fat, strength)
            out += Assignment(weekend, Slot.WEEKEND, weekendStyle, reps, note)
        }
        return out.sortedBy { it.day.value }
    }

    fun weekLine(plan: com.proset.app.domain.model.WeeklyPlan): String {
        val loc = Locale("pt", "BR")
        return plan.sessionsByDay.entries.sortedBy { it.key.value }.mapNotNull { (day, session) ->
            val cardio = session.exercises.find {
                it.definition.kind == com.proset.app.domain.model.MovementKind.CARDIO
            } ?: return@mapNotNull null
            val style = Style.fromExerciseId(cardio.definition.id)
            val name = day.getDisplayName(TextStyle.SHORT, loc).replaceFirstChar { it.titlecase(loc) }
            "$name ${style.label.lowercase()} ${cardio.reps}"
        }.joinToString(" · ")
    }

    fun weekLine(assignments: List<Assignment>): String {
        if (assignments.isEmpty()) return ""
        val loc = Locale("pt", "BR")
        return assignments.joinToString(" · ") { a ->
            val day = a.day.getDisplayName(TextStyle.SHORT, loc).replaceFirstChar { it.titlecase(loc) }
            "$day ${a.style.label.lowercase()} ${a.reps}"
        }
    }

    fun blurb(config: RoutineConfig): String {
        if (config.cardioPreference == CardioPreference.OFF) return " Sem aeróbico na ficha."
        val fat = TrainingFocus.FAT_LOSS in config.effectiveGoals
        val strength = TrainingFocus.STRENGTH in config.effectiveGoals
        return when {
            fat -> " Aeróbico nos dias leves e um bloco no fim de semana. Sem colar esteira em todo treino."
            strength -> " Força: aeróbico no fim de semana, longe do agachamento e do terra."
            else -> " Hipertrofia: 8–12 min depois de um treino de superiores, mais um fácil no sábado ou domingo."
        }
    }

    private fun weekendDay(liftDays: Set<DayOfWeek>): DayOfWeek? = when {
        DayOfWeek.SATURDAY !in liftDays -> DayOfWeek.SATURDAY
        DayOfWeek.SUNDAY !in liftDays -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun score(hint: SessionHint): Int {
        val heavy = hint.firstLiftId?.let { GoalPlaybook.isHeavyAxial(it) } == true
        val muscles = hint.muscles.filter { it != MuscleGroup.CORE && it != MuscleGroup.CARDIO }
        val legs = muscles.isNotEmpty() && muscles.all { it == MuscleGroup.LEGS }
        val hasUpper = muscles.any {
            it == MuscleGroup.CHEST || it == MuscleGroup.BACK || it == MuscleGroup.SHOULDERS ||
                it == MuscleGroup.BICEPS || it == MuscleGroup.TRICEPS
        }
        val hasLegs = MuscleGroup.LEGS in muscles
        return when {
            heavy && hasLegs && !hasUpper -> -100
            heavy -> -40
            legs -> -80
            hasUpper && !hasLegs -> 6
            hasUpper && hasLegs -> 1
            else -> 2
        }
    }

    private fun gymStyle(config: RoutineConfig): Style {
        val legsCare = MuscleGroup.LEGS in config.adaptedGroups
        return when {
            legsCare -> Style.BIKE
            config.cardioPreference == CardioPreference.BIKE -> Style.BIKE
            config.cardioPreference == CardioPreference.OUTDOOR -> Style.WALK
            else -> Style.TREADMILL
        }
    }

    private fun weekendStyle(config: RoutineConfig): Style {
        if (MuscleGroup.LEGS in config.adaptedGroups) return Style.BIKE
        return Style.WALK
    }

    private fun finisherDose(fat: Boolean, strength: Boolean): Pair<String, String> = when {
        fat -> "15-20 min" to "Depois da musculação, fácil. Dá para conversar. Não é o dia de perna."
        strength -> "8-10 min" to "Só para fechar. Sem competir com o composto pesado."
        else -> "8-12 min" to "Caminhada curta no fim. Saúde e recuperação, não HIIT."
    }

    private fun weekendDose(fat: Boolean, strength: Boolean): Pair<String, String> = when {
        fat -> "25-35 min" to "Bloco do fim de semana. Ritmo fácil, ar livre se der. Aqui rende mais do que colar 30 min em todo treino."
        strength -> "15-20 min" to "Folga da barra. Aeróbico leve longe do agachamento e do terra."
        else -> "20-25 min" to "Fim de semana: recuperação. Sem carga, sem HIIT."
    }
}
