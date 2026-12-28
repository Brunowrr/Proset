package com.proset.app.domain.nutrition

import java.text.Normalizer
import kotlin.math.roundToInt

/**
 * Tabela local no estilo TACO (valores por 100 g, arredondados).
 * Sem API, sem nuvem — busca e soma no aparelho.
 */
data class FoodItem(
    val id: String,
    val name: String,
    val category: String,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val defaultGrams: Int = 100
) {
    val kcalPer100: Int get() = (protein * 4 + carbs * 4 + fat * 9).roundToInt()

    fun macros(grams: Int): FoodMacros {
        val g = grams.coerceAtLeast(1) / 100f
        val p = (protein * g).roundToInt()
        val c = (carbs * g).roundToInt()
        val f = (fat * g).roundToInt()
        return FoodMacros(p, c, f, p * 4 + c * 4 + f * 9)
    }
}

data class FoodMacros(val proteinG: Int, val carbsG: Int, val fatG: Int, val kcal: Int)

data class FoodLine(
    val food: FoodItem,
    val grams: Int
) {
    val macros: FoodMacros get() = food.macros(grams)
}

object FoodCatalog {

    val all: List<FoodItem> = listOf(
        f("arroz_branco", "Arroz branco cozido", "Cereal", 2.5f, 28f, 0.2f),
        f("arroz_integral", "Arroz integral cozido", "Cereal", 2.6f, 26f, 1f),
        f("feijao_carioca", "Feijão carioca cozido", "Leguminosa", 4.8f, 14f, 0.5f),
        f("feijao_preto", "Feijão preto cozido", "Leguminosa", 4.5f, 14f, 0.5f),
        f("lentilha", "Lentilha cozida", "Leguminosa", 9f, 17f, 0.4f),
        f("grao_bico", "Grão-de-bico cozido", "Leguminosa", 8.4f, 27f, 2.6f),
        f("macarrao", "Macarrão cozido", "Cereal", 5f, 25f, 0.9f),
        f("cuscuz", "Cuscuz de milho", "Cereal", 2.2f, 25f, 0.4f),
        f("aveia", "Aveia em flocos", "Cereal", 14f, 66f, 7f, 40),
        f("pao_frances", "Pão francês", "Cereal", 8f, 58f, 3.1f, 50),
        f("pao_integral", "Pão integral", "Cereal", 9f, 49f, 3.5f, 50),
        f("tapioca", "Tapioca (goma)", "Cereal", 0.2f, 88f, 0.2f, 50),
        f("batata_doce", "Batata-doce cozida", "Tubérculo", 1.3f, 20f, 0.1f),
        f("batata", "Batata inglesa cozida", "Tubérculo", 2f, 18f, 0.1f),
        f("mandioca", "Mandioca cozida", "Tubérculo", 0.6f, 30f, 0.3f),
        f("frango_peito", "Peito de frango grelhado", "Proteína", 32f, 0f, 3.6f, 120),
        f("frango_coxa", "Coxa de frango assada", "Proteína", 24f, 0f, 10f, 120),
        f("patinho", "Patinho grelhado", "Proteína", 36f, 0f, 8f, 120),
        f("carne_magra", "Carne bovina magra", "Proteína", 32f, 0f, 6f, 120),
        f("carne_moida", "Carne moída refogada", "Proteína", 26f, 0f, 10f, 100),
        f("ovo", "Ovo de galinha cozido", "Proteína", 13f, 1.1f, 8.9f, 50),
        f("omelete", "Omelete (ovo)", "Proteína", 14f, 1.2f, 12f, 100),
        f("tilapia", "Tilápia grelhada", "Proteína", 26f, 0f, 2.5f, 130),
        f("atum", "Atum em água", "Proteína", 26f, 0f, 1f, 80),
        f("salmao", "Salmão grelhado", "Proteína", 20f, 0f, 12f, 120),
        f("whey", "Whey protein", "Proteína", 80f, 8f, 3f, 30),
        f("tofu", "Tofu", "Proteína", 8f, 2f, 4.8f, 100),
        f("iogurte", "Iogurte natural", "Laticínio", 4.2f, 6f, 3.3f, 170),
        f("leite", "Leite integral", "Laticínio", 3.3f, 4.9f, 3f, 200),
        f("queijo_minas", "Queijo minas", "Laticínio", 17f, 3.2f, 20f, 30),
        f("mussarela", "Queijo mussarela", "Laticínio", 22f, 2.4f, 22f, 30),
        f("requeijao", "Requeijão", "Laticínio", 9f, 3.4f, 16f, 30),
        f("banana", "Banana prata", "Fruta", 1.3f, 23f, 0.1f, 80),
        f("maca", "Maçã", "Fruta", 0.3f, 14f, 0.2f, 130),
        f("laranja", "Laranja", "Fruta", 1f, 12f, 0.2f, 130),
        f("mamao", "Mamão", "Fruta", 0.5f, 10f, 0.1f, 150),
        f("morango", "Morango", "Fruta", 0.8f, 6.8f, 0.3f, 100),
        f("abacate", "Abacate", "Fruta", 1.8f, 6f, 15f, 50),
        f("acai", "Açaí (polpa)", "Fruta", 0.8f, 12f, 3.9f, 100),
        f("brocolis", "Brócolis cozido", "Legume", 2.8f, 4f, 0.4f),
        f("alface", "Alface", "Legume", 1.3f, 2.2f, 0.2f, 50),
        f("tomate", "Tomate", "Legume", 0.9f, 3.9f, 0.2f),
        f("cenoura", "Cenoura crua", "Legume", 1.2f, 7.7f, 0.2f),
        f("azeite", "Azeite de oliva", "Gordura", 0f, 0f, 100f, 10),
        f("manteiga", "Manteiga", "Gordura", 0.5f, 0.1f, 81f, 10),
        f("pasta_amendoim", "Pasta de amendoim", "Gordura", 25f, 20f, 50f, 15),
        f("amendoim", "Amendoim torrado", "Gordura", 27f, 16f, 49f, 20),
        f("castanha", "Castanha de caju", "Gordura", 18f, 30f, 44f, 20),
        f("granola", "Granola", "Cereal", 10f, 64f, 12f, 40),
        f("mel", "Mel", "Doce", 0.3f, 82f, 0f, 15),
        f("pao_queijo", "Pão de queijo", "Salgado", 6f, 34f, 16f, 40),
        f("creatina", "Creatina monohidratada", "Suplemento", 0f, 0f, 0f, 5)
    )

    fun search(query: String, limit: Int = 8): List<FoodItem> {
        val q = fold(query).trim()
        if (q.length < 2) return emptyList()
        return all.filter { fold(it.name).contains(q) || fold(it.category).contains(q) }.take(limit)
    }

    fun get(id: String): FoodItem? = all.find { it.id == id }

    fun fold(raw: String): String =
        Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "")

    private fun f(
        id: String,
        name: String,
        category: String,
        p: Float,
        c: Float,
        g: Float,
        grams: Int = 100
    ) = FoodItem(id, name, category, p, c, g, grams)
}
