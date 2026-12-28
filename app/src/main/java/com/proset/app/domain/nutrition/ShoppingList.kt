package com.proset.app.domain.nutrition

import com.proset.app.domain.model.MealPlan
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class ShopSection(val label: String, val aisle: Int) {
    MEAT("Açougue", 0),
    PRODUCE("Hortifrúti", 1),
    GRAINS("Grãos / cereais", 2),
    DAIRY("Laticínios", 3),
    PANTRY("Mercearia", 4)
}

data class ShopLine(
    val id: String,
    val name: String,
    val section: ShopSection,
    val qty: String,
    val note: String? = null
)

data class ShopAisle(
    val section: ShopSection,
    val lines: List<ShopLine>
)

data class ShopList(
    val days: Int,
    val kcalDay: Int,
    val proteinDay: Int,
    val aisles: List<ShopAisle>
) {
    val itemCount: Int get() = aisles.sumOf { it.lines.size }

    fun asShareText(): String = buildString {
        appendLine("ProSet · lista da semana ($days dias)")
        appendLine("$kcalDay kcal/dia · ${proteinDay}g proteína")
        appendLine()
        aisles.forEach { aisle ->
            appendLine(aisle.section.label.uppercase(Locale("pt", "BR")))
            aisle.lines.forEach { line ->
                val extra = line.note?.let { " · $it" } ?: ""
                appendLine("• ${line.name} — ${line.qty}$extra")
            }
            appendLine()
        }
        append("Sai dos pratos da semana no cardápio. Cru no açougue e nos grãos.")
    }

    fun asPrintHtml(): String = buildString {
        append("<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\"/><title>Lista da semana · ProSet</title>")
        append("<style>body{font-family:sans-serif;padding:24px;color:#111}h1{font-size:22px;margin:6px 0 8px}")
        append("p{color:#555}h2{font-size:12px;letter-spacing:1px;text-transform:uppercase;color:#4d5a12;margin:18px 0 8px}")
        append("li{margin:7px 0;font-size:15px}</style></head><body>")
        append("<p style=\"font-weight:800;letter-spacing:1.6px;color:#4d5a12\">PROSET</p>")
        append("<h1>Lista da semana</h1>")
        append("<p>$days dias · $kcalDay kcal/dia · ${proteinDay}g proteína · $itemCount itens</p>")
        aisles.forEach { aisle ->
            append("<h2>${aisle.section.label}</h2><ul>")
            aisle.lines.forEach { line ->
                val extra = line.note?.let { " · $it" } ?: ""
                append("<li><b>${line.name}</b> — ${line.qty}$extra</li>")
            }
            append("</ul>")
        }
        append("<p>Sai dos pratos da semana no cardápio. Carne e grão em peso cru.</p></body></html>")
    }
}

/**
 * Junta os pratos atuais da semana (o que está no cardápio, já com troca) e empilha por seção.
 */
object ShoppingList {

    fun plateOf(
        meal: MealPlan,
        plates: Map<String, String> = emptyMap(),
        picks: Map<String, Int> = emptyMap()
    ): String {
        plates[meal.title]?.takeIf { it.isNotBlank() }?.let { return it }
        val sug = meal.suggestions
        if (sug.isEmpty()) return ""
        val idx = (picks[meal.title] ?: 0).mod(sug.size)
        return sug[idx]
    }

    fun fromPlan(
        meals: List<MealPlan>,
        days: Int = 7,
        kcalDay: Int = 0,
        proteinDay: Int = 0,
        plates: Map<String, String> = emptyMap(),
        picks: Map<String, Int> = emptyMap(),
        bonus: Map<String, Int> = emptyMap()
    ): ShopList {
        val week = HashMap<String, Int>()
        meals.filter { it.index < 90 }.forEach { meal ->
            val text = plateOf(meal, plates, picks)
            extract(text).forEach { hit ->
                week[hit.id] = (week[hit.id] ?: 0) + hit.grams * days
            }
        }
        bonus.forEach { (id, grams) ->
            week[id] = (week[id] ?: 0) + grams
        }
        val lines = week.mapNotNull { (id, grams) -> toLine(id, grams) }
            .sortedWith(compareBy({ it.section.aisle }, { it.name }))
        val aisles = ShopSection.entries.mapNotNull { section ->
            val group = lines.filter { it.section == section }
            if (group.isEmpty()) null else ShopAisle(section, group)
        }
        return ShopList(days.coerceIn(1, 14), kcalDay, proteinDay, aisles)
    }

    private data class Hit(val id: String, val grams: Int)

    private fun extract(text: String): List<Hit> {
        val hits = mutableListOf<Hit>()
        val seen = mutableSetOf<String>()
        fun add(id: String, grams: Int) {
            if (id in seen || grams <= 0) return
            if (FoodCatalog.get(id) == null) return
            seen += id
            hits += Hit(id, grams)
        }
        FoodSwap.detect(text).forEach { add(it.food.id, it.grams) }
        val n = FoodCatalog.fold(text)
        Regex("""(\d+)\s*bananas?""").find(n)?.let {
            add("banana", it.groupValues[1].toInt() * 80)
        } ?: run {
            if ("banana" in n || "1 fruta" in n || n.contains("fruta")) add("banana", 80)
        }
        if ("feijao" in n) add("feijao_carioca", 80)
        if ("salada" in n) {
            add("alface", 50)
            add("tomate", 80)
        }
        if ("legume" in n) add("brocolis", 150)
        if ("iogurte" in n) add("iogurte", 200)
        if ("queijo" in n) add("queijo_minas", 30)
        if ("leite" in n) add("leite", 200)
        if ("pao" in n) add("pao_integral", if ("2 fatias" in n || "2 fatia" in n) 100 else 50)
        if ("tapioca" in n) add("tapioca", 50)
        if ("pasta de amendoim" in n) add("pasta_amendoim", 15)
        if ("granola" in n) add("granola", 40)
        return hits
    }

    private fun toLine(id: String, cookedWeek: Int): ShopLine? {
        val food = FoodCatalog.get(id) ?: return null
        val section = sectionOf(id, food.category)
        val (qty, note) = quantity(id, food, cookedWeek) ?: return null
        return ShopLine(
            id = id,
            name = shopName(id, food.name),
            section = section,
            qty = qty,
            note = note
        )
    }

    private fun sectionOf(id: String, category: String): ShopSection = when {
        id in setOf("ovo") -> ShopSection.PRODUCE
        id in setOf("whey", "azeite", "manteiga", "pasta_amendoim", "amendoim", "castanha", "mel", "creatina", "tofu") -> ShopSection.PANTRY
        category == "Proteína" -> ShopSection.MEAT
        category == "Fruta" || category == "Legume" || category == "Tubérculo" -> ShopSection.PRODUCE
        category == "Cereal" || category == "Leguminosa" -> ShopSection.GRAINS
        category == "Laticínio" -> ShopSection.DAIRY
        else -> ShopSection.PANTRY
    }

    private fun shopName(id: String, catalog: String): String = when (id) {
        "frango_peito" -> "Peito de frango"
        "frango_coxa" -> "Coxa de frango"
        "patinho" -> "Patinho"
        "carne_magra" -> "Carne bovina magra"
        "carne_moida" -> "Carne moída"
        "tilapia" -> "Tilápia"
        "salmao" -> "Salmão"
        "atum" -> "Atum"
        "arroz_branco" -> "Arroz branco"
        "arroz_integral" -> "Arroz integral"
        "feijao_carioca" -> "Feijão carioca"
        "feijao_preto" -> "Feijão preto"
        "macarrao" -> "Macarrão"
        "batata_doce" -> "Batata-doce"
        "ovo" -> "Ovos"
        "banana" -> "Banana"
        "pao_integral" -> "Pão integral"
        "queijo_minas" -> "Queijo minas"
        "iogurte" -> "Iogurte natural"
        "leite" -> "Leite"
        "whey" -> "Whey protein"
        "tapioca" -> "Goma de tapioca"
        "pasta_amendoim" -> "Pasta de amendoim"
        "alface" -> "Alface"
        "tomate" -> "Tomate"
        "brocolis" -> "Brócolis"
        "aveia" -> "Aveia em flocos"
        "granola" -> "Granola"
        "creatina" -> "Creatina"
        "tofu" -> "Tofu"
        else -> catalog.replace(" cozido", "").replace(" grelhado", "").replace(" assada", "")
    }

    private fun quantity(id: String, food: FoodItem, cookedWeek: Int): Pair<String, String?>? {
        val dry = when (id) {
            "arroz_branco", "arroz_integral" -> roundShop((cookedWeek * 0.35f).roundToInt()) to "peso cru"
            "feijao_carioca", "feijao_preto", "lentilha", "grao_bico" -> roundShop((cookedWeek * 0.40f).roundToInt()) to "peso cru"
            "macarrao", "cuscuz" -> roundShop((cookedWeek * 0.45f).roundToInt()) to "peso cru"
            "frango_peito", "frango_coxa", "patinho", "carne_magra", "carne_moida",
            "tilapia", "salmao", "atum" -> roundShop((cookedWeek / 0.72f).roundToInt()) to "cru"
            else -> null
        }
        if (dry != null) return formatMass(dry.first) to dry.second
        return when (id) {
            "ovo" -> units(cookedWeek, food.defaultGrams, "ovos") to null
            "banana", "maca", "laranja", "mamao" -> units(cookedWeek, food.defaultGrams, "un") to null
            "pao_integral", "pao_frances" -> units(cookedWeek, food.defaultGrams, "un") to null
            "whey" -> {
                val scoops = max(1, (cookedWeek / 30f).roundToInt())
                formatMass(cookedWeek) to "$scoops scoops"
            }
            "creatina" -> formatMass(roundShop(cookedWeek)) to "3–5 g/dia"
            "leite", "azeite" -> formatVolume(cookedWeek) to null
            else -> formatMass(roundShop(cookedWeek)) to null
        }
    }

    private fun units(grams: Int, each: Int, label: String): String {
        val n = max(1, (grams / each.toFloat()).roundToInt())
        return "$n $label"
    }

    private fun formatMass(grams: Int): String {
        val g = grams.coerceAtLeast(1)
        return if (g >= 1000) {
            String.format(Locale("pt", "BR"), "%.1f kg", g / 1000f)
        } else {
            "$g g"
        }
    }

    private fun formatVolume(ml: Int): String {
        val v = ml.coerceAtLeast(1)
        return if (v >= 1000) {
            String.format(Locale("pt", "BR"), "%.1f L", v / 1000f)
        } else {
            "$v ml"
        }
    }

    private fun roundShop(grams: Int): Int {
        val g = grams.coerceAtLeast(1)
        return when {
            g < 80 -> ((g + 4) / 5) * 5
            g < 500 -> ((g + 12) / 25) * 25
            else -> ((g + 25) / 50) * 50
        }
    }
}
