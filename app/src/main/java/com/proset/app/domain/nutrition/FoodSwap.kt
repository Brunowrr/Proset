package com.proset.app.domain.nutrition

import kotlin.math.abs
import kotlin.math.roundToInt

enum class SwapFocus { PROTEIN, CARBS }

data class DetectedFood(
    val food: FoodItem,
    val grams: Int,
    val phrase: String,
    val focus: SwapFocus
)

data class SwapChoice(
    val food: FoodItem,
    val grams: Int,
    val portion: String,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val kcal: Int,
    val note: String
)

/**
 * Equivalência por densidade de macro (TACO local).
 * 150 g de peito → a porção de patinho/ovos/tilápia com a mesma proteína.
 */
object FoodSwap {

    private val proteinBySlot = mapOf(
        "cafe_manha" to listOf("ovo", "iogurte", "whey", "queijo_minas"),
        "lanche_manha" to listOf("iogurte", "whey", "queijo_minas", "ovo"),
        "almoco" to listOf("frango_peito", "carne_magra", "patinho", "tilapia", "carne_moida", "atum", "frango_coxa"),
        "lanche_tarde" to listOf("iogurte", "whey", "queijo_minas", "atum"),
        "jantar" to listOf("tilapia", "carne_magra", "frango_peito", "salmao", "patinho", "atum"),
        "lanche_noite" to listOf("iogurte", "whey", "queijo_minas"),
        "ceia" to listOf("iogurte", "whey", "queijo_minas")
    )
    private val carbBySlot = mapOf(
        "cafe_manha" to listOf("aveia", "pao_integral", "banana"),
        "lanche_manha" to listOf("granola", "pao_integral", "aveia", "banana"),
        "almoco" to listOf("arroz_branco", "batata_doce", "arroz_integral", "macarrao"),
        "lanche_tarde" to listOf("tapioca", "pao_integral", "granola", "banana"),
        "jantar" to listOf("arroz_branco", "batata_doce", "arroz_integral"),
        "lanche_noite" to listOf("tapioca", "aveia", "banana"),
        "ceia" to listOf("aveia", "banana")
    )
    private val proteinOrder = proteinBySlot.getValue("almoco")
    private val carbOrder = carbBySlot.getValue("almoco")

    private val aliases = listOf(
        "peito de frango" to "frango_peito",
        "frango grelhado" to "frango_peito",
        "frango desfiado" to "frango_peito",
        "peito" to "frango_peito",
        "frango" to "frango_peito",
        "patinho" to "patinho",
        "carne magra" to "carne_magra",
        "carne bovina" to "carne_magra",
        "carne moida" to "carne_moida",
        "carne moída" to "carne_moida",
        "tilapia" to "tilapia",
        "peixe" to "tilapia",
        "atum" to "atum",
        "salmao" to "salmao",
        "omelete" to "ovo",
        "ovos" to "ovo",
        "ovo" to "ovo",
        "whey" to "whey",
        "iogurte natural" to "iogurte",
        "iogurte" to "iogurte",
        "queijo branco" to "queijo_minas",
        "queijo minas" to "queijo_minas",
        "queijo" to "queijo_minas",
        "arroz integral" to "arroz_integral",
        "arroz" to "arroz_branco",
        "batata-doce" to "batata_doce",
        "batata doce" to "batata_doce",
        "batata inglesa" to "batata",
        "macarrao" to "macarrao",
        "cuscuz" to "cuscuz",
        "aveia" to "aveia",
        "pao integral" to "pao_integral",
        "tapioca" to "tapioca",
        "granola" to "granola",
        "banana" to "banana",
        "leite" to "leite",
        "tofu" to "tofu"
    )

    fun detect(text: String): List<DetectedFood> {
        val found = mutableListOf<DetectedFood>()
        val used = mutableSetOf<IntRange>()
        fun take(range: IntRange, item: DetectedFood) {
            if (used.any { it.first <= range.last && range.first <= it.last }) return
            used += range
            found += item
        }

        Regex("""(?:omelete\s+de\s+)?(\d+)\s+ovos""", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return@forEach
            val food = FoodCatalog.get("ovo") ?: return@forEach
            take(m.range, DetectedFood(food, n * food.defaultGrams, m.value, SwapFocus.PROTEIN))
        }
        Regex("""whey(?:\s*\(1\s*scoop\))?""", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            val food = FoodCatalog.get("whey") ?: return@forEach
            take(m.range, DetectedFood(food, food.defaultGrams, m.value, SwapFocus.PROTEIN))
        }
        Regex("""([A-Za-zÀ-ÿçÇ][A-Za-zÀ-ÿçÇ\s\-]{0,28}?)\s*\(~?(\d+)\s*g\)""", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            val food = matchName(m.groupValues[1]) ?: return@forEach
            val grams = m.groupValues[2].toIntOrNull() ?: return@forEach
            take(m.range, DetectedFood(food, grams, m.value.trim(), focusOf(food)))
        }
        Regex("""(\d+)\s*g(?:s|ramas?)?\s+de\s+([A-Za-zÀ-ÿçÇ][A-Za-zÀ-ÿçÇ\s\-]{0,28}?)(?=\s*\+|$)""", RegexOption.IGNORE_CASE)
            .findAll(text).forEach { m ->
                val food = matchName(m.groupValues[2].trim()) ?: return@forEach
                val grams = m.groupValues[1].toIntOrNull() ?: return@forEach
                take(m.range, DetectedFood(food, grams, m.value.trim(), focusOf(food)))
            }
        return found.distinctBy { it.food.id to it.focus }
    }

    fun swaps(
        detected: DetectedFood,
        slotKey: String? = null,
        limit: Int = 6,
        dietStyle: com.proset.app.domain.model.DietStyle = com.proset.app.domain.model.DietStyle.OMNIVORE,
        usesWhey: Boolean = false
    ): List<SwapChoice> {
        val key = DietPlanner.slotKeyFromTitle(slotKey.orEmpty())
        var family = if (detected.focus == SwapFocus.PROTEIN) {
            (proteinBySlot[key] ?: proteinOrder).toMutableList()
        } else {
            (carbBySlot[key] ?: carbOrder).toMutableList()
        }
        val meat = setOf("frango_peito", "frango_coxa", "patinho", "carne_magra", "carne_moida", "tilapia", "atum", "salmao")
        val red = setOf("patinho", "carne_magra", "carne_moida")
        val dairy = setOf("iogurte", "leite", "queijo_minas")
        when (dietStyle) {
            com.proset.app.domain.model.DietStyle.VEGETARIAN -> {
                family.removeAll(meat)
                if (detected.focus == SwapFocus.PROTEIN) family += listOf("ovo", "iogurte", "whey", "tofu")
            }
            com.proset.app.domain.model.DietStyle.NO_RED_MEAT -> family.removeAll(red)
            com.proset.app.domain.model.DietStyle.NO_DAIRY -> family.removeAll(dairy)
            else -> Unit
        }
        if (!usesWhey) family.remove("whey")
        family = family.distinct().toMutableList()
        return family.mapNotNull { id ->
            if (id == detected.food.id) return@mapNotNull null
            val target = FoodCatalog.get(id) ?: return@mapNotNull null
            val grams = equivalentGrams(detected, target) ?: return@mapNotNull null
            val macros = target.macros(grams)
            val source = detected.food.macros(detected.grams)
            SwapChoice(
                food = target,
                grams = grams,
                portion = portionLabel(target, grams),
                proteinG = macros.proteinG,
                carbsG = macros.carbsG,
                fatG = macros.fatG,
                kcal = macros.kcal,
                note = note(detected.focus, source, macros)
            )
        }.take(limit)
    }

    fun apply(text: String, detected: DetectedFood, choice: SwapChoice): String {
        val next = portionLabel(choice.food, choice.grams)
        return text.replaceFirst(detected.phrase, next, ignoreCase = true)
    }

    fun headline(detected: DetectedFood): String {
        val macros = detected.food.macros(detected.grams)
        val qty = portionLabel(detected.food, detected.grams)
        return if (detected.focus == SwapFocus.PROTEIN)
            "A ficha pede $qty (${macros.proteinG}g de proteína)."
        else
            "A ficha pede $qty (${macros.carbsG}g de carbo)."
    }

    private fun equivalentGrams(from: DetectedFood, to: FoodItem): Int? {
        val source = from.food.macros(from.grams)
        if (from.focus == SwapFocus.PROTEIN) {
            if (to.protein < 0.5f) return null
            if (to.id == "ovo") {
                val eggP = to.protein * to.defaultGrams / 100f
                val n = (source.proteinG / eggP).roundToInt().coerceAtLeast(1)
                return n * to.defaultGrams
            }
            val grams = (source.proteinG / to.protein * 100f).roundToInt()
            return roundPortion(grams).coerceIn(20, 600)
        }
        if (to.carbs < 0.5f) return null
        val grams = (source.carbsG / to.carbs * 100f).roundToInt()
        return roundPortion(grams).coerceIn(20, 600)
    }

    private fun portionLabel(food: FoodItem, grams: Int): String {
        if (food.id == "ovo") {
            val n = (grams / food.defaultGrams.toFloat()).roundToInt().coerceAtLeast(1)
            return if (n == 1) "1 ovo" else "$n ovos"
        }
        if (food.id == "whey" && abs(grams - food.defaultGrams) <= 5) return "Whey (1 scoop)"
        return "${grams}g de ${food.name.lowercase()}"
    }

    private fun note(focus: SwapFocus, source: FoodMacros, next: FoodMacros): String {
        val fat = next.fatG - source.fatG
        val kcal = next.kcal - source.kcal
        val fatBit = when {
            abs(fat) < 2 -> null
            fat > 0 -> "+${fat}g gordura"
            else -> "${fat}g gordura"
        }
        val kcalBit = when {
            abs(kcal) < 15 -> null
            kcal > 0 -> "+$kcal kcal"
            else -> "$kcal kcal"
        }
        val same = if (focus == SwapFocus.PROTEIN) "mesma proteína" else "mesmo carbo"
        return listOfNotNull(same, fatBit, kcalBit).joinToString(" · ")
    }

    private fun focusOf(food: FoodItem): SwapFocus =
        if (food.category == "Proteína" || food.category == "Laticínio" || food.id == "ovo" || food.id == "whey")
            SwapFocus.PROTEIN
        else
            SwapFocus.CARBS

    private fun matchName(raw: String): FoodItem? {
        val n = FoodCatalog.fold(raw)
        if (n.length < 3) return null
        val id = aliases.filter { n.contains(it.first) || it.first.contains(n) }
            .maxByOrNull { it.first.length }
            ?.second ?: return null
        return FoodCatalog.get(id)
    }

    private fun roundPortion(grams: Int): Int {
        if (grams < 40) return grams
        return ((grams + 2) / 5) * 5
    }
}
