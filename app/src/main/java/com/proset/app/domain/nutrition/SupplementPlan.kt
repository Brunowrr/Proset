package com.proset.app.domain.nutrition

import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.SupplementKind
import com.proset.app.domain.model.TrainingFocus

data class SupplementTip(
    val title: String,
    val dose: String,
    val note: String,
    val onPlan: Boolean
)

object SupplementPlan {

    fun tips(config: RoutineConfig): List<SupplementTip> {
        val wantsMass = TrainingFocus.HYPERTROPHY in config.effectiveGoals ||
            TrainingFocus.STRENGTH in config.effectiveGoals
        val out = mutableListOf<SupplementTip>()
        if (SupplementKind.CREATINE in config.supplements) {
            out += tip(SupplementKind.CREATINE, onPlan = true)
        } else if (wantsMass) {
            out += SupplementTip(
                title = "Creatina",
                dose = "3–5 g/dia",
                note = "Vale a pena se o treino for de força ou massa. Comida primeiro.",
                onPlan = false
            )
        }
        if (SupplementKind.WHEY in config.supplements) {
            out += tip(SupplementKind.WHEY, onPlan = true)
        }
        if (SupplementKind.CAFFEINE in config.supplements) {
            out += tip(SupplementKind.CAFFEINE, onPlan = true)
        }
        if (out.isEmpty()) {
            out += SupplementTip(
                title = "Comida primeiro",
                dose = "Meta do dia",
                note = "Proteína nas refeições. Creatina só entra se você quiser força/massa.",
                onPlan = false
            )
        }
        return out
    }

    fun weekShop(config: RoutineConfig): Map<String, Int> {
        val week = HashMap<String, Int>()
        if (SupplementKind.CREATINE in config.supplements) week["creatina"] = 35
        if (SupplementKind.WHEY in config.supplements) week["whey"] = 210
        return week
    }

    fun blurb(config: RoutineConfig): String {
        val on = config.supplements
        return when {
            on.isEmpty() -> "Comida fecha a ficha. Extra só se você já usa."
            SupplementKind.CREATINE in on && SupplementKind.WHEY in on ->
                "Creatina todo dia. Whey no lanche se faltar proteína."
            SupplementKind.CREATINE in on -> "Creatina 3–5 g todo dia, com comida."
            SupplementKind.WHEY in on -> "Whey no lanche. Não substitui almoço e jantar."
            else -> "Cafeína só se você já toma, 30–45 min antes."
        }
    }

    private fun tip(kind: SupplementKind, onPlan: Boolean) = SupplementTip(
        title = kind.label,
        dose = kind.dose,
        note = kind.note,
        onPlan = onPlan
    )
}
