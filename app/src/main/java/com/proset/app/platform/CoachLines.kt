package com.proset.app.platform

/**
 * Frase que o staff fala quando o descanso acaba.
 * Pensada para ouvir no fone, sem olhar a tela.
 */
object CoachLines {

    fun nextWork(
        exerciseName: String,
        setIndex: Int,
        setCount: Int,
        reps: String,
        loadKg: String?,
        timed: Boolean,
        startingExercise: Boolean
    ): String {
        val name = exerciseName.trim().ifBlank { "próximo movimento" }
        val load = speakLoad(loadKg)
        val repsBit = speakReps(reps, timed)
        val body = listOfNotNull(repsBit, load?.let { "com $it" }).joinToString(" ").ifBlank { null }
        return if (startingExercise || setIndex <= 1) {
            val volume = when {
                timed -> body
                setCount > 1 && body != null -> "$setCount séries de $body"
                setCount > 1 -> "$setCount séries"
                else -> body
            }
            listOfNotNull("Próximo: $name.", volume?.replaceFirstChar { it.uppercase() }).joinToString(" ")
        } else {
            val series = if (timed) name else "Série $setIndex de $setCount. $name."
            listOfNotNull(series, body?.replaceFirstChar { it.uppercase() }).joinToString(" ")
        }.replace("  ", " ").trim()
    }

    fun sample(): String =
        "Próximo: supino reto. 4 séries de 10 repetições com 30 quilos."

    private fun speakReps(raw: String, timed: Boolean): String? {
        val t = raw.trim()
        if (t.isEmpty() || t == "—") return null
        val ranged = t.replace("–", "-").replace("—", "-")
        val spoken = ranged.replace(Regex("\\s*-\\s*"), " a ")
        return when {
            timed || spoken.contains("min", ignoreCase = true) || spoken.contains("seg", ignoreCase = true) ->
                spoken.replace(Regex("minutos?", RegexOption.IGNORE_CASE), "minutos")
                    .replace(Regex("\\bmin\\b", RegexOption.IGNORE_CASE), "minutos")
                    .replace(Regex("\\s*(?:s\\b|seg)\\b", RegexOption.IGNORE_CASE), " segundos")
            spoken.contains("rep", ignoreCase = true) -> spoken
            else -> "$spoken repetições"
        }
    }

    private fun speakLoad(raw: String?): String? {
        val n = raw?.replace(",", ".")?.toFloatOrNull() ?: return null
        if (n <= 0f) return null
        val num = if (n % 1f == 0f) n.toInt().toString()
        else "%.1f".format(java.util.Locale.US, n).replace(".", " vírgula ")
        return "$num quilos"
    }
}
