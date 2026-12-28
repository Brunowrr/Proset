package com.proset.app.domain.nutrition

import com.proset.app.domain.model.DietPlan
import com.proset.app.domain.model.MealPlan
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.ScreeningResult
import com.proset.app.domain.screening.ScreeningEngine
import java.time.LocalTime
import kotlin.math.roundToInt

object DietPlanner {

    const val MENU_VERSION = 2

    fun plan(config: RoutineConfig): DietPlan {
        val screening = ScreeningEngine.evaluate(config)
        val meals = splitMeals(screening, config.mealCount.coerceIn(3, 5), config)
        return DietPlan(screening, meals)
    }

    private fun splitMeals(screening: ScreeningResult, count: Int, config: RoutineConfig): List<MealPlan> {
        val layout = when (count) {
            3 -> listOf(
                Triple(0.35f, "cafe_manha", "Refeição 1 · Café da manhã"),
                Triple(0.40f, "almoco", "Refeição 2 · Almoço"),
                Triple(0.25f, "jantar", "Refeição 3 · Jantar")
            )
            5 -> listOf(
                Triple(0.22f, "cafe_manha", "Refeição 1 · Café da manhã"),
                Triple(0.12f, "lanche_manha", "Refeição 2 · Lanche da manhã"),
                Triple(0.28f, "almoco", "Refeição 3 · Almoço"),
                Triple(0.13f, "lanche_tarde", "Refeição 4 · Lanche da tarde"),
                Triple(0.25f, "jantar", "Refeição 5 · Jantar")
            )
            else -> listOf(
                Triple(0.25f, "cafe_manha", "Refeição 1 · Café da manhã"),
                Triple(0.30f, "almoco", "Refeição 2 · Almoço"),
                Triple(0.20f, "lanche_tarde", "Refeição 3 · Lanche da tarde"),
                Triple(0.25f, "jantar", "Refeição 4 · Jantar")
            )
        }
        return layout.mapIndexed { index, (weight, slot, title) ->
            mealFromShare(screening, index + 1, title, weight, slot, config)
        }
    }

    fun extraMeal(
        screening: ScreeningResult,
        takenTitles: Collection<String>,
        config: RoutineConfig,
        hour: Int = LocalTime.now().hour
    ): MealPlan? {
        val slot = nextFreeSlot(hour, takenTitles) ?: return null
        return mealFromShare(
            screening = screening,
            index = 90 + slot.key.hashCode().and(0xFF),
            title = slot.label,
            weight = 0.16f,
            slotKey = slot.key,
            config = config
        )
    }

    fun hintSlot(hour: Int = LocalTime.now().hour, takenTitles: Collection<String> = emptyList()): ExtraSlot? =
        nextFreeSlot(hour, takenTitles)

    data class ExtraSlot(val key: String, val label: String, val fromHour: Int, val toHour: Int)

    private val slots = listOf(
        ExtraSlot("cafe_manha", "Café da manhã", 5, 10),
        ExtraSlot("lanche_manha", "Lanche da manhã", 10, 12),
        ExtraSlot("almoco", "Almoço", 12, 15),
        ExtraSlot("lanche_tarde", "Lanche da tarde", 15, 18),
        ExtraSlot("jantar", "Jantar", 18, 21),
        ExtraSlot("lanche_noite", "Lanche da noite", 21, 22),
        ExtraSlot("ceia", "Ceia", 22, 29)
    )

    fun slotKeyFromTitle(title: String): String? {
        val t = title.lowercase().trim()
        if (t in setOf("cafe_manha", "lanche_manha", "almoco", "lanche_tarde", "jantar", "lanche_noite", "ceia")) return t
        return when {
            "ceia" in t -> "ceia"
            "noite" in t -> "lanche_noite"
            "lanche da manhã" in t || "lanche da manha" in t -> "lanche_manha"
            "lanche da tarde" in t || "café da tarde" in t || "cafe da tarde" in t -> "lanche_tarde"
            "almoço" in t || "almoco" in t -> "almoco"
            "jantar" in t -> "jantar"
            "tarde" in t -> "lanche_tarde"
            "lanche" in t -> "lanche_tarde"
            "café" in t || "cafe" in t -> "cafe_manha"
            else -> null
        }
    }

    private fun nextFreeSlot(hour: Int, takenTitles: Collection<String>): ExtraSlot? {
        val taken = takenTitles.mapNotNull { slotKeyFromTitle(it) }.toSet()
        val pref = slots.find { hour >= it.fromHour && hour < it.toHour } ?: slots.last()
        val i = slots.indexOf(pref)
        val order = slots.drop(i) + slots.take(i)
        return order.firstOrNull { it.key !in taken }
    }

    private fun mealFromShare(
        screening: ScreeningResult,
        index: Int,
        title: String,
        weight: Float,
        slotKey: String,
        config: RoutineConfig
    ): MealPlan {
        val protein = (screening.proteinG * weight).roundToInt()
        val carbs = (screening.carbsG * weight).roundToInt()
        val fat = (screening.fatG * weight).roundToInt()
        val kcal = protein * 4 + carbs * 4 + fat * 9
        return MealPlan(
            index = index,
            title = title,
            calories = kcal,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            suggestions = suggestionsFor(protein, carbs, fat, slotKey, config.dietStyle, config.usesWhey)
        )
    }

    fun suggestionsFor(
        protein: Int,
        carbs: Int,
        @Suppress("UNUSED_PARAMETER") fat: Int,
        slotKey: String,
        style: com.proset.app.domain.model.DietStyle = com.proset.app.domain.model.DietStyle.OMNIVORE,
        hasWhey: Boolean = true
    ): List<String> {
        val chicken = (protein / 0.31f).roundToInt().coerceAtLeast(80)
        val rice = (carbs * 0.55f / 0.28f).roundToInt().coerceIn(80, 180)
        val egg = (protein / 13).coerceAtLeast(2)
        val oats = (carbs * 0.65f / 0.60f).roundToInt().coerceIn(40, 80)
        val tofu = (protein / 0.08f).roundToInt().coerceAtLeast(120)
        val dairy = style != com.proset.app.domain.model.DietStyle.NO_DAIRY
        val veg = style == com.proset.app.domain.model.DietStyle.VEGETARIAN
        val red = style == com.proset.app.domain.model.DietStyle.OMNIVORE
        val wheySnack = if (hasWhey) "Whey (1 scoop) + 1 banana" else if (dairy) "Iogurte natural (200g) + 1 banana" else "$egg ovos + 1 banana"
        return when (slotKey) {
            "cafe_manha" -> listOf(
                "$egg ovos mexidos + ${oats}g de aveia + 1 banana",
                if (dairy) "Iogurte natural (200g) + ${oats}g de aveia + pasta de amendoim"
                else "Pão integral + pasta de amendoim + 1 banana",
                if (dairy) "Pão integral + queijo branco + 1 fruta" else "$egg ovos + pão integral + 1 fruta",
                if (hasWhey && dairy) "Vitamina de leite + ${oats}g de aveia + whey"
                else if (hasWhey) "Whey (1 scoop) + ${oats}g de aveia + 1 banana"
                else "${oats}g de aveia + 1 banana + pasta de amendoim"
            )
            "lanche_manha" -> listOf(
                if (dairy) "Iogurte natural (200g) + granola (40g) + 1 banana" else "${oats}g de aveia + 1 banana + pasta de amendoim",
                wheySnack,
                if (dairy) "Pão integral + queijo branco + 1 fruta" else "Pão integral + pasta de amendoim + 1 fruta",
                if (dairy) "${oats}g de aveia + leite (200ml) + 1 fruta" else "${oats}g de aveia + 1 banana"
            )
            "almoco" -> when {
                veg -> listOf(
                    "${tofu}g de tofu + ${rice}g de arroz + feijão + salada",
                    "Omelete de $egg ovos + ${rice}g de arroz + feijão",
                    "${rice}g de arroz + lentilha + legumes",
                    "${rice}g de arroz + grão-de-bico + salada"
                )
                red -> listOf(
                    "${chicken}g de frango grelhado + ${rice}g de arroz + feijão + salada",
                    "${chicken}g de carne magra + batata-doce (~${rice}g) + legumes",
                    "Tilápia (${chicken}g) + ${rice}g de arroz + salada",
                    "${chicken}g de carne moída + ${rice}g de macarrão + salada"
                )
                else -> listOf(
                    "${chicken}g de frango grelhado + ${rice}g de arroz + feijão + salada",
                    "Tilápia (${chicken}g) + ${rice}g de arroz + salada",
                    "Salmão (${chicken}g) + batata-doce (~${rice}g) + legumes",
                    "${chicken}g de frango grelhado + ${rice}g de macarrão + salada"
                )
            }
            "lanche_tarde" -> listOf(
                if (dairy) "Tapioca (50g) com queijo branco + 1 banana" else "Tapioca (50g) + $egg ovos + 1 banana",
                if (hasWhey) "Whey (1 scoop) + 1 banana + pasta de amendoim" else wheySnack + " + pasta de amendoim",
                if (dairy) "Iogurte natural (200g) + granola (40g) + 1 fruta" else "${oats}g de aveia + 1 banana",
                if (dairy) "Pão integral (2 fatias) + queijo branco + 1 fruta" else "Pão integral (2 fatias) + pasta de amendoim + 1 fruta"
            )
            "jantar" -> when {
                veg -> listOf(
                    "Omelete de $egg ovos + legumes + ${rice}g de arroz",
                    "${tofu}g de tofu + salada + ${rice}g de arroz",
                    "${rice}g de arroz + feijão + ovo + legumes",
                    "${rice}g de arroz + lentilha + legumes"
                )
                red -> listOf(
                    "Tilápia (${chicken}g) + ${rice}g de arroz + salada",
                    "${chicken}g de carne magra + legumes + ${rice}g de arroz",
                    "${chicken}g de frango grelhado + legumes + batata-doce (~${rice}g)",
                    "Salmão (${chicken}g) + salada + ${rice}g de arroz"
                )
                else -> listOf(
                    "Tilápia (${chicken}g) + ${rice}g de arroz + salada",
                    "${chicken}g de frango grelhado + legumes + ${rice}g de arroz",
                    "Salmão (${chicken}g) + salada + batata-doce (~${rice}g)",
                    "${chicken}g de frango grelhado + legumes + ${rice}g de arroz"
                )
            }
            "lanche_noite" -> listOf(
                if (dairy) "Iogurte natural (200g) + 1 banana" else wheySnack,
                if (hasWhey && dairy) "Whey (1 scoop) + leite (200ml)" else if (hasWhey) "Whey (1 scoop) + 1 banana" else "${oats}g de aveia + 1 banana",
                if (dairy) "Tapioca (50g) com queijo branco" else "Tapioca (50g) + 1 banana",
                if (dairy) "Queijo branco (30g) + 1 fruta" else "$egg ovos + 1 fruta"
            )
            else -> listOf(
                if (dairy) "Iogurte natural (200g) + 1 fruta" else wheySnack,
                if (hasWhey) "Whey (1 scoop) + 1 banana" else "${oats}g de aveia + 1 banana",
                if (dairy) "${oats}g de aveia + leite (200ml)" else "${oats}g de aveia + 1 banana",
                if (dairy) "Queijo branco (30g) + 1 fruta" else "$egg ovos + 1 fruta"
            )
        }
    }
}
