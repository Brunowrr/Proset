package com.proset.app.domain.catalog

import com.proset.app.domain.model.ExerciseDemo

object ExerciseDemos {

    fun forId(id: String): ExerciseDemo {
        return clips[id] ?: ExerciseDemo(
            youtubeId = "1oed-UmAxFs",
            startSeconds = 8,
            caption = "Como fazer o movimento"
        )
    }

    fun formCues(id: String, fallback: String = ""): List<String> {
        cues[id]?.let { return it }
        val fromTips = fallback.split(".").map { it.trim().trimEnd('.') }.filter { it.isNotBlank() }.take(3)
        return fromTips.ifEmpty { listOf("Posição estável", "Movimento controlado", "Trava no ponto de contração") }
    }

    private val clips = mapOf(
        "supino_reto" to ExerciseDemo("rT7DgCr-3pg", 10, 40, "Supino reto — trajetória e escápulas"),
        "supino_inclinado" to ExerciseDemo("8iPEnn-ltC8", 8, 38, "Supino inclinado com halteres"),
        "crucifixo" to ExerciseDemo("eozdVDA78K0", 15, 50, "Crucifixo / butterfly — abre e fecha o peito"),
        "crossover" to ExerciseDemo("eozdVDA78K0", 5, 35, "Cross over no cabo"),
        "flexao" to ExerciseDemo("IODxDxX7oi4", 5, 30, "Flexão de braço"),
        "paralelas_peito" to ExerciseDemo("2z8JmcrW-As", 8, 35, "Paralelas com ênfase no peito"),
        "levantamento_terra" to ExerciseDemo("GOuImKC6E4s", 0, null, "Levantamento terra"),
        "terra_romeno" to ExerciseDemo("jEy_czb3RKA", 8, null, "Terra romeno"),
        "barra_fixa" to ExerciseDemo("eGo4IYlbE5g", 8, null, "Barra fixa"),
        "puxada_frente" to ExerciseDemo("CAwf7n6Luuc", 8, null, "Puxada frente"),
        "remada_curvada" to ExerciseDemo("9efgcAjQe7E", 8, null, "Remada curvada"),
        "remada_baixa" to ExerciseDemo("GZbfZ033f74", 8, null, "Remada baixa"),
        "face_pull" to ExerciseDemo("0Po47vvj9g4", 0, null, "Puxada ao rosto"),
        "agachamento" to ExerciseDemo("1oed-UmAxFs", 8, null, "Agachamento"),
        "agachamento_goblet" to ExerciseDemo("1oed-UmAxFs", 8, null, "Agachamento goblet — mesma dobra, peso no peito"),
        "agachamento_frontal" to ExerciseDemo("1oed-UmAxFs", 8, null, "Agachamento frontal"),
        "agachamento_hack" to ExerciseDemo("-lAnEGH2blE", 0, null, "Agachamento no hack"),
        "agachamento_smith" to ExerciseDemo("1oed-UmAxFs", 8, null, "Agachamento no Smith"),
        "agachamento_livre_pc" to ExerciseDemo("1oed-UmAxFs", 8, null, "Agachamento sem carga"),
        "leg_press" to ExerciseDemo("q4W4_VJbKW0", 0, null, "Leg press"),
        "stiff" to ExerciseDemo("jEy_czb3RKA", 8, null, "Stiff / RDL"),
        "stiff_halteres" to ExerciseDemo("jEy_czb3RKA", 8, null, "Stiff com halteres"),
        "afundo" to ExerciseDemo("QOVaHwm-Q6U", 8, null, "Afundo"),
        "afundo_caminhando" to ExerciseDemo("QOVaHwm-Q6U", 8, null, "Afundo caminhando"),
        "agachamento_bulgaro" to ExerciseDemo("QOVaHwm-Q6U", 8, null, "Agachamento búlgaro"),
        "cadeira_extensora" to ExerciseDemo("4ZDm5EbiFI8", 0, null, "Cadeira extensora"),
        "mesa_flexora" to ExerciseDemo("SbSNUXPRkc8", 0, null, "Mesa flexora"),
        "hip_thrust" to ExerciseDemo("SEdqd1n0cvg", 8, null, "Hip thrust"),
        "panturrilha_em_pe" to ExerciseDemo("k8ipHzKeAkQ", 0, null, "Panturrilha em pé"),
        "desenvolvimento_militar" to ExerciseDemo("qEwKCR5JCog", 8, null, "Desenvolvimento militar"),
        "desenvolvimento_halteres" to ExerciseDemo("qEwKCR5JCog", 8, null, "Desenvolvimento com halteres"),
        "elevacao_lateral" to ExerciseDemo("3VcKaXpzqRo", 5, null, "Elevação lateral"),
        "elevacao_frontal" to ExerciseDemo("3VcKaXpzqRo", 5, null, "Elevação frontal"),
        "crucifixo_inverso" to ExerciseDemo("0Po47vvj9g4", 0, null, "Crucifixo inverso"),
        "rosca_direta" to ExerciseDemo("ykJmrZ5v0Oo", 8, null, "Rosca direta"),
        "rosca_martelo" to ExerciseDemo("zC3nLlEvin4", 5, null, "Rosca martelo"),
        "rosca_scott" to ExerciseDemo("ykJmrZ5v0Oo", 8, null, "Rosca Scott"),
        "triceps_pulley" to ExerciseDemo("2-LAMcpzODU", 5, null, "Tríceps pulley"),
        "triceps_testa" to ExerciseDemo("MO_03opCc0g", 8, null, "Tríceps testa"),
        "triceps_frances" to ExerciseDemo("MO_03opCc0g", 8, null, "Tríceps francês"),
        "supino_fechado" to ExerciseDemo("nEF0bv2FW94", 8, null, "Supino pegada fechada"),
        "prancha" to ExerciseDemo("ASdvN_XEl_c", 5, null, "Prancha"),
        "elevacao_pernas" to ExerciseDemo("hdng3Nm1x_E", 8, null, "Elevação de pernas"),
        "dead_bug" to ExerciseDemo("Aoipu_fl3HA", 0, null, "Inseto morto"),
        "abdominal_cabo" to ExerciseDemo("aBd6T01PBqw", 0, null, "Abdominal no cabo"),
        "ab_wheel" to ExerciseDemo("ASdvN_XEl_c", 5, null, "Roda abdominal"),
        "esteira_inclinada" to ExerciseDemo("HxsFneJFM2c", 0, null, "Caminhada inclinada"),
        "bike_ergometrica" to ExerciseDemo("M134EXNHYdA", 0, null, "Bike ergométrica"),
        "caminhada" to ExerciseDemo("HxsFneJFM2c", 0, null, "Caminhada")
    )

    private val cues = mapOf(
        "supino_reto" to listOf("Escápulas juntas, pés no chão", "Barra desce no meio do peito", "Empurra sem abrir o cotovelo"),
        "supino_inclinado" to listOf("Banco 30–45°", "Halteres descem alinhados ao peito", "Sobe sem bater no topo"),
        "crucifixo" to listOf("Cotovelo macio, não trava", "Abre até sentir o peito", "Fecha abraçando o peso"),
        "crossover" to listOf("Cruze as mãos à frente", "Cotovelo macio", "Segura 1 s no pico"),
        "flexao" to listOf("Tronco rígido", "Cotovelos a ~45° do corpo", "Peito perto do chão"),
        "levantamento_terra" to listOf("Barra colada na perna", "Empurra o chão, quadril fecha", "Não arredonda a lombar"),
        "barra_fixa" to listOf("Ombro para baixo", "Peito na direção da barra", "Desce sem balançar"),
        "puxada_frente" to listOf("Peito alto, ombro baixo", "Puxa a barra à clavícula", "Controla a subida"),
        "remada_curvada" to listOf("Quadril atrás, coluna neutra", "Puxa o cotovelo pro quadril", "Peito aberto, não encolhe o pescoço"),
        "remada_baixa" to listOf("Peito aberto", "Puxa o cabo ao umbigo", "Segura 1 s nas costas"),
        "agachamento" to listOf("Pés na largura do ombro", "Quadril atrás, joelho na linha do pé", "Sobe empurrando o chão"),
        "agachamento_goblet" to listOf("Halter ou kettlebell colado no peito", "Cotovelos para baixo, peito alto", "Agacha entre os joelhos e sobe empurrando o chão"),
        "agachamento_frontal" to listOf("Cotovelos altos, barra na clavícula", "Joelho na linha do pé", "Sobe sem perder o tronco"),
        "agachamento_hack" to listOf("Lombar no encosto", "Desce controlado", "Não trava o joelho no topo"),
        "agachamento_smith" to listOf("Pés um pouco à frente", "Quadril atrás", "Sobe empurrando o chão"),
        "agachamento_livre_pc" to listOf("Mesma dobra do agachamento, sem carga", "Joelho na linha do pé", "Peito alto"),
        "agachamento_bulgaro" to listOf("Pé de trás no banco", "Tronco alto", "Empurra o calcanhar da frente"),
        "leg_press" to listOf("Lombar colada no encosto", "Desce até 90° no joelho", "Não trava a perna no topo"),
        "stiff" to listOf("Joelho macio, barra colada", "Quadril vai para trás", "Sente o posterior e fecha o quadril"),
        "afundo" to listOf("Passo longo, tronco alto", "Joelho de trás vai ao chão", "Empurra o calcanhar da frente"),
        "hip_thrust" to listOf("Ombro no banco, queixo baixo", "Empurra o quadril até a linha do ombro", "Aperta o glúteo no topo"),
        "desenvolvimento_militar" to listOf("Core firme", "Barra sobe na linha da orelha", "Não arqueia a lombar"),
        "desenvolvimento_halteres" to listOf("Core firme", "Halteres sobem na linha da orelha", "Não arqueia a lombar"),
        "elevacao_lateral" to listOf("Cotovelo à frente do tronco", "Sobe até a linha do ombro", "Desce controlado"),
        "rosca_direta" to listOf("Cotovelo colado no tronco", "Sobe sem balançar", "Desce até quase esticar"),
        "rosca_martelo" to listOf("Polegar para cima", "Cotovelo parado", "Sobe até a altura do ombro"),
        "triceps_pulley" to listOf("Cotovelo colado", "Só o antebraço se move", "Estica sem bater o peso"),
        "triceps_testa" to listOf("Cotovelo apontando o teto", "Desce a barra à testa", "Estica sem abrir o cotovelo")
    )
}
