package com.proset.app.domain.catalog

import com.proset.app.domain.model.EquipmentKind
import com.proset.app.domain.model.ExerciseDefinition
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MovementPattern
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.Venue

/**
 * Banco interno do staff: musculação, máquina, casa, rua e aeróbico.
 * Não é Room — é conhecimento compilado, offline, para montar a ficha e trocar aparelho.
 */
object ExerciseCatalog {

    val all: List<ExerciseDefinition> = buildLibrary()

    private val byId: Map<String, ExerciseDefinition> = all.associateBy { it.id }

    fun get(id: String): ExerciseDefinition? = byId[id]

    fun require(id: String): ExerciseDefinition =
        byId[id] ?: error("Exercício não encontrado: $id")

    fun byGroup(group: MuscleGroup): List<ExerciseDefinition> =
        all.filter { it.muscleGroup == group || group in it.secondaryMuscles }

    fun byKind(kind: MovementKind): List<ExerciseDefinition> =
        all.filter { it.kind == kind }

    fun extrasFor(group: MuscleGroup, excluding: Set<String>, limit: Int = 2): List<String> =
        all.filter { it.muscleGroup == group && it.id !in excluding && it.kind == MovementKind.STRENGTH }
            .sortedWith(compareByDescending<ExerciseDefinition> { it.isCompound }.thenBy { it.equipmentKind.ordinal })
            .take(limit)
            .map { it.id }

    fun alternatives(id: String, excluding: Set<String> = emptySet()): List<ExerciseDefinition> {
        val src = byId[id] ?: return emptyList()
        val named = src.alternatives.mapNotNull { byId[it] }
        val same = all.filter {
            it.id != id &&
                it.id !in excluding &&
                it.kind == src.kind &&
                it.pattern == src.pattern &&
                (it.muscleGroup == src.muscleGroup || src.muscleGroup in it.secondaryMuscles)
        }
        return (named + same).distinctBy { it.id }.filter { it.id !in excluding && it.id != id }.take(6)
    }

    val count: Int get() = all.size
    val gymCount: Int get() = all.count { Venue.GYM in it.venues }
    val homeCount: Int get() = all.count { Venue.HOME in it.venues }
    val outdoorCount: Int get() = all.count { Venue.OUTDOOR in it.venues }
    val cardioCount: Int get() = all.count { it.kind == MovementKind.CARDIO }
    val machineCount: Int get() = all.count { it.equipmentKind == EquipmentKind.MACHINE || it.equipmentKind == EquipmentKind.CARDIO_MACHINE }

    fun summaryLine(): String =
        "$count movimentos · $gymCount academia · $homeCount casa · $outdoorCount rua · $cardioCount aeróbico · $machineCount máquinas"

    private fun buildLibrary(): List<ExerciseDefinition> = listOf(
        // —— Peito
        lift("supino_reto", "Supino reto com barra", MuscleGroup.CHEST, EquipmentKind.BARBELL, MovementPattern.HORIZONTAL_PUSH,
            "Escápulas retraídas, pés firmes, barra na linha do mamilo.",
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS), heavy = true,
            alts = listOf("supino_maquina", "supino_halteres", "flexao")),
        lift("supino_halteres", "Supino reto com halteres", MuscleGroup.CHEST, EquipmentKind.DUMBBELL, MovementPattern.HORIZONTAL_PUSH,
            "Halteres descem alinhados ao peito; não bata no topo.",
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
            venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("supino_reto", "flexao")),
        lift("supino_inclinado", "Supino inclinado com halteres", MuscleGroup.CHEST, EquipmentKind.DUMBBELL, MovementPattern.HORIZONTAL_PUSH,
            "Banco 30–45°. Evite abrir demais os cotovelos.",
            secondary = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
            venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("supino_inclinado_barra", "supino_maquina")),
        lift("supino_inclinado_barra", "Supino inclinado com barra", MuscleGroup.CHEST, EquipmentKind.BARBELL, MovementPattern.HORIZONTAL_PUSH,
            "Peito alto, barra desce no alto do peito.",
            secondary = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS), alts = listOf("supino_inclinado")),
        lift("supino_declinado", "Supino declinado", MuscleGroup.CHEST, EquipmentKind.BARBELL, MovementPattern.HORIZONTAL_PUSH,
            "Segure bem os apoios; amplitude controlada.",
            secondary = listOf(MuscleGroup.TRICEPS), alts = listOf("paralelas_peito")),
        lift("supino_maquina", "Supino na máquina", MuscleGroup.CHEST, EquipmentKind.MACHINE, MovementPattern.HORIZONTAL_PUSH,
            "Assento na linha do mamilo. Empurre sem encostar as paletas.",
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
            alts = listOf("supino_reto", "pec_deck"), staff = "Troca clássica quando o banco está ocupado."),
        lift("pec_deck", "Pec deck / voador", MuscleGroup.CHEST, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Cotovelo macio, junte os antebraços à frente e segure 1 s.",
            compound = false, alts = listOf("crucifixo", "crossover")),
        lift("crucifixo", "Crucifixo no banco", MuscleGroup.CHEST, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Leve flexão de cotovelo, alongue o peitoral.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("pec_deck", "crossover")),
        lift("crossover", "Cross over no cabo", MuscleGroup.CHEST, EquipmentKind.CABLE, MovementPattern.ISOLATION,
            "Cruze as mãos à frente e segure 1 s no pico.",
            compound = false, alts = listOf("pec_deck", "crucifixo")),
        lift("flexao", "Flexão de braço", MuscleGroup.CHEST, EquipmentKind.BODYWEIGHT, MovementPattern.HORIZONTAL_PUSH,
            "Tronco rígido, cotovelos a ~45° do corpo.",
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.CORE),
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("supino_reto", "flexao_inclinada")),
        lift("flexao_inclinada", "Flexão inclinada (mãos altas)", MuscleGroup.CHEST, EquipmentKind.BODYWEIGHT, MovementPattern.HORIZONTAL_PUSH,
            "Mãos no banco. Mais fácil — serve de volume extra ou iniciante.",
            secondary = listOf(MuscleGroup.TRICEPS), compound = true,
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("flexao")),
        lift("paralelas_peito", "Paralelas (ênfase peito)", MuscleGroup.CHEST, EquipmentKind.BODYWEIGHT, MovementPattern.HORIZONTAL_PUSH,
            "Incline o tronco e desça até os ombros na linha dos cotovelos.",
            secondary = listOf(MuscleGroup.TRICEPS),
            venues = setOf(Venue.GYM, Venue.OUTDOOR), alts = listOf("supino_declinado", "paralelas_triceps")),
        lift("crucifixo_cabo", "Crucifixo no cabo (polia baixa)", MuscleGroup.CHEST, EquipmentKind.CABLE, MovementPattern.ISOLATION,
            "Abra em arco, peito esticado, sem encolher ombro.",
            compound = false, alts = listOf("crossover")),

        // —— Costas
        lift("levantamento_terra", "Levantamento terra", MuscleGroup.BACK, EquipmentKind.BARBELL, MovementPattern.HINGE,
            "Coluna neutra, barra nas canelas, hip drive no topo.",
            secondary = listOf(MuscleGroup.LEGS, MuscleGroup.CORE), axial = true, heavy = true,
            alts = listOf("terra_romeno", "stiff")),
        lift("terra_romeno", "Terra romeno", MuscleGroup.BACK, EquipmentKind.BARBELL, MovementPattern.HINGE,
            "Joelho macio, barra colada, quadril para trás.",
            secondary = listOf(MuscleGroup.LEGS), axial = true, alts = listOf("stiff", "levantamento_terra")),
        lift("barra_fixa", "Barra fixa (pronada)", MuscleGroup.BACK, EquipmentKind.BODYWEIGHT, MovementPattern.VERTICAL_PULL,
            "Peito para a barra, sem balanço excessivo.",
            secondary = listOf(MuscleGroup.BICEPS), heavy = true,
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("puxada_frente", "barra_fixa_supinada")),
        lift("barra_fixa_supinada", "Barra fixa supinada", MuscleGroup.BACK, EquipmentKind.BODYWEIGHT, MovementPattern.VERTICAL_PULL,
            "Palmas para você. Mais bíceps, mesma regra: peito na barra.",
            secondary = listOf(MuscleGroup.BICEPS),
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("barra_fixa", "rosca_direta")),
        lift("puxada_frente", "Puxada frente", MuscleGroup.BACK, EquipmentKind.CABLE, MovementPattern.VERTICAL_PULL,
            "Puxe com os cotovelos, peito aberto, ombro baixo.",
            secondary = listOf(MuscleGroup.BICEPS), alts = listOf("barra_fixa", "puxada_neutra", "pulldown_maquina")),
        lift("puxada_neutra", "Puxada pegada neutra", MuscleGroup.BACK, EquipmentKind.CABLE, MovementPattern.VERTICAL_PULL,
            "Pegada no triângulo. Cotovelo para o bolso.",
            secondary = listOf(MuscleGroup.BICEPS), alts = listOf("puxada_frente")),
        lift("pulldown_maquina", "Puxada na máquina articulada", MuscleGroup.BACK, EquipmentKind.MACHINE, MovementPattern.VERTICAL_PULL,
            "Peito no encosto. Troca da barra fixa se o aparelho estiver livre.",
            secondary = listOf(MuscleGroup.BICEPS), alts = listOf("puxada_frente", "barra_fixa")),
        lift("remada_curvada", "Remada curvada com barra", MuscleGroup.BACK, EquipmentKind.BARBELL, MovementPattern.HORIZONTAL_PULL,
            "Quadril fletido, puxe a barra ao umbigo.",
            secondary = listOf(MuscleGroup.BICEPS), heavy = true,
            alts = listOf("remada_maquina", "remada_baixa", "remada_unilateral")),
        lift("remada_unilateral", "Remada unilateral com halter", MuscleGroup.BACK, EquipmentKind.DUMBBELL, MovementPattern.HORIZONTAL_PULL,
            "Mão e joelho no banco. Puxe o cotovelo, não o pescoço.",
            secondary = listOf(MuscleGroup.BICEPS), venues = setOf(Venue.GYM, Venue.HOME),
            alts = listOf("remada_curvada", "remada_baixa")),
        lift("remada_baixa", "Remada baixa no cabo", MuscleGroup.BACK, EquipmentKind.CABLE, MovementPattern.HORIZONTAL_PULL,
            "Peito aberto, retraia as escápulas no final.",
            secondary = listOf(MuscleGroup.BICEPS), alts = listOf("remada_maquina", "remada_curvada")),
        lift("remada_maquina", "Remada na máquina", MuscleGroup.BACK, EquipmentKind.MACHINE, MovementPattern.HORIZONTAL_PULL,
            "Peito no apoio. Troca quando a barra está ocupada.",
            secondary = listOf(MuscleGroup.BICEPS), alts = listOf("remada_baixa", "remada_curvada")),
        lift("remada_cavalinho", "Remada cavalinho / T-bar", MuscleGroup.BACK, EquipmentKind.BARBELL, MovementPattern.HORIZONTAL_PULL,
            "Peito aberto, cotovelo raspa o tronco.",
            secondary = listOf(MuscleGroup.BICEPS), alts = listOf("remada_curvada")),
        lift("remada_invertida", "Remada invertida", MuscleGroup.BACK, EquipmentKind.BODYWEIGHT, MovementPattern.HORIZONTAL_PULL,
            "Corpo rígido, puxe o peito à barra. Casa ou parque.",
            secondary = listOf(MuscleGroup.BICEPS),
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("remada_baixa")),
        lift("face_pull", "Puxada ao rosto", MuscleGroup.SHOULDERS, EquipmentKind.CABLE, MovementPattern.ISOLATION,
            "Puxe ao rosto com rotação externa. Saúde de ombro.",
            compound = false, secondary = listOf(MuscleGroup.BACK), alts = listOf("crucifixo_inverso")),
        lift("encolhimento", "Encolhimento de ombros", MuscleGroup.BACK, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Suba os ombros na vertical, sem girar.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("encolhimento_barra")),
        lift("encolhimento_barra", "Encolhimento com barra", MuscleGroup.BACK, EquipmentKind.BARBELL, MovementPattern.ISOLATION,
            "Barra na frente. Sobe e desce sem rolar o ombro.",
            compound = false, alts = listOf("encolhimento")),

        // —— Pernas / glúteo
        lift("agachamento", "Agachamento livre", MuscleGroup.LEGS, EquipmentKind.BARBELL, MovementPattern.SQUAT,
            "Joelhos no caminho dos pés, profundidade controlada.",
            secondary = listOf(MuscleGroup.CORE), axial = true, heavy = true,
            alts = listOf("agachamento_hack", "leg_press", "agachamento_goblet", "agachamento_smith")),
        lift("agachamento_frontal", "Agachamento frontal", MuscleGroup.LEGS, EquipmentKind.BARBELL, MovementPattern.SQUAT,
            "Cotovelos altos, tronco mais ereto. Quadríceps fala mais alto.",
            secondary = listOf(MuscleGroup.CORE), axial = true, alts = listOf("agachamento", "agachamento_goblet")),
        lift("agachamento_goblet", "Agachamento goblet", MuscleGroup.LEGS, EquipmentKind.DUMBBELL, MovementPattern.SQUAT,
            "Halter no peito. Serve em casa e para aquecer o livre.",
            secondary = listOf(MuscleGroup.CORE), venues = setOf(Venue.GYM, Venue.HOME),
            alts = listOf("agachamento", "agachamento_livre_pc")),
        lift("agachamento_livre_pc", "Agachamento (peso corporal)", MuscleGroup.LEGS, EquipmentKind.BODYWEIGHT, MovementPattern.SQUAT,
            "Mesma dobra de quadril, sem carga. Volume em viagem.",
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("agachamento_goblet")),
        lift("agachamento_hack", "Agachamento no hack", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.SQUAT,
            "Lombar no encosto. Troca do livre quando o rack está cheio.",
            alts = listOf("leg_press", "agachamento_smith"), staff = "Máquina pesada de perna — 3–4 séries bastam."),
        lift("agachamento_smith", "Agachamento no Smith", MuscleGroup.LEGS, EquipmentKind.SMITH, MovementPattern.SQUAT,
            "Pés um pouco à frente. Não transforme em bom dia.",
            alts = listOf("agachamento", "agachamento_hack")),
        lift("leg_press", "Leg press 45°", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.SQUAT,
            "Não trave os joelhos; lombar apoiada.",
            heavy = true, alts = listOf("agachamento", "agachamento_hack")),
        lift("stiff", "Stiff / RDL", MuscleGroup.LEGS, EquipmentKind.BARBELL, MovementPattern.HINGE,
            "Empurre o quadril para trás, joelhos semi-flexionados.",
            secondary = listOf(MuscleGroup.BACK), axial = true,
            alts = listOf("terra_romeno", "mesa_flexora", "stiff_halteres")),
        lift("stiff_halteres", "Stiff com halteres", MuscleGroup.LEGS, EquipmentKind.DUMBBELL, MovementPattern.HINGE,
            "Mesmo padrão do stiff. Cabe em casa.",
            secondary = listOf(MuscleGroup.BACK), venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("stiff")),
        lift("afundo", "Afundo", MuscleGroup.LEGS, EquipmentKind.DUMBBELL, MovementPattern.LUNGE,
            "Passo médio, joelho da frente alinhado, tronco ereto.",
            venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("afundo_caminhando", "agachamento_bulgaro")),
        lift("afundo_caminhando", "Afundo caminhando", MuscleGroup.LEGS, EquipmentKind.DUMBBELL, MovementPattern.LUNGE,
            "Passos iguais. Corredor da academia ou quintal.",
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("afundo")),
        lift("agachamento_bulgaro", "Agachamento búlgaro", MuscleGroup.LEGS, EquipmentKind.DUMBBELL, MovementPattern.LUNGE,
            "Pé de trás no banco. Tronco leve à frente.",
            venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("afundo")),
        lift("cadeira_extensora", "Cadeira extensora", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Extensão sem estalar o joelho; controle a descida.",
            compound = false, alts = listOf("agachamento")),
        lift("mesa_flexora", "Mesa flexora", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Quadril estável; contraia o posterior no topo.",
            compound = false, alts = listOf("stiff", "flexora_em_pe")),
        lift("flexora_em_pe", "Flexora em pé", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Uma perna. Útil se a mesa estiver ocupada.",
            compound = false, alts = listOf("mesa_flexora")),
        lift("hip_thrust", "Hip thrust", MuscleGroup.LEGS, EquipmentKind.BARBELL, MovementPattern.HINGE,
            "Queixo baixo, empurre com os calcanhares, glúteo no topo.",
            alts = listOf("elevacao_quadril", "abducao"), staff = "Glúteo: composto de quadril. Mulher e ponto fraco de posterior."),
        lift("elevacao_quadril", "Elevação de quadril (peso corporal)", MuscleGroup.LEGS, EquipmentKind.BODYWEIGHT, MovementPattern.HINGE,
            "Ombros no chão. Aperta o glúteo 1 s.",
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("hip_thrust")),
        lift("abducao", "Cadeira abdutora", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Abra contra a carga sem descolar o quadril.",
            compound = false, alts = listOf("hip_thrust")),
        lift("aducao", "Cadeira adutora", MuscleGroup.LEGS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Feche as pernas controlado. Complemento, não principal.",
            compound = false, alts = listOf("afundo")),
        lift("step_up", "Step-up / subida no banco", MuscleGroup.LEGS, EquipmentKind.DUMBBELL, MovementPattern.LUNGE,
            "Empurre o calcanhar de cima. Banco ou degrau da rua.",
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("afundo")),
        lift("panturrilha_em_pe", "Panturrilha em pé", MuscleGroup.CALVES, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Amplitude completa: alongue embaixo, pause 1 s em cima.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("panturrilha_sentado")),
        lift("panturrilha_sentado", "Panturrilha sentada", MuscleGroup.CALVES, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Sóleo. Mesma regra de amplitude.",
            compound = false, alts = listOf("panturrilha_em_pe")),

        // —— Ombros
        lift("desenvolvimento_militar", "Desenvolvimento militar", MuscleGroup.SHOULDERS, EquipmentKind.BARBELL, MovementPattern.VERTICAL_PUSH,
            "Core travado; não jogue a lombar para frente.",
            secondary = listOf(MuscleGroup.TRICEPS), heavy = true,
            alts = listOf("desenvolvimento_halteres", "desenvolvimento_maquina")),
        lift("desenvolvimento_halteres", "Desenvolvimento com halteres", MuscleGroup.SHOULDERS, EquipmentKind.DUMBBELL, MovementPattern.VERTICAL_PUSH,
            "Trajetória à frente da cabeça, cotovelos sob os punhos.",
            secondary = listOf(MuscleGroup.TRICEPS), venues = setOf(Venue.GYM, Venue.HOME),
            alts = listOf("desenvolvimento_militar", "desenvolvimento_maquina")),
        lift("desenvolvimento_maquina", "Desenvolvimento na máquina", MuscleGroup.SHOULDERS, EquipmentKind.MACHINE, MovementPattern.VERTICAL_PUSH,
            "Assento para os punhos saírem na linha da orelha.",
            secondary = listOf(MuscleGroup.TRICEPS), alts = listOf("desenvolvimento_halteres")),
        lift("arnold_press", "Desenvolvimento Arnold", MuscleGroup.SHOULDERS, EquipmentKind.DUMBBELL, MovementPattern.VERTICAL_PUSH,
            "Gira da frente para o lado na subida. Volume, não 1RM.",
            secondary = listOf(MuscleGroup.TRICEPS), venues = setOf(Venue.GYM, Venue.HOME),
            alts = listOf("desenvolvimento_halteres")),
        lift("elevacao_lateral", "Elevação lateral", MuscleGroup.SHOULDERS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Mindinho levemente para cima, sem encolher os ombros.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("elevacao_lateral_cabo")),
        lift("elevacao_lateral_cabo", "Elevação lateral no cabo", MuscleGroup.SHOULDERS, EquipmentKind.CABLE, MovementPattern.ISOLATION,
            "Tensão contínua. Troca do halter.",
            compound = false, alts = listOf("elevacao_lateral")),
        lift("elevacao_frontal", "Elevação frontal", MuscleGroup.SHOULDERS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Até a linha dos ombros, desça controlado.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("desenvolvimento_militar")),
        lift("crucifixo_inverso", "Crucifixo inverso", MuscleGroup.SHOULDERS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Deltoide posterior. Evite usar a lombar.",
            compound = false, secondary = listOf(MuscleGroup.BACK),
            venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("face_pull", "crucifixo_inverso_maquina")),
        lift("crucifixo_inverso_maquina", "Crucifixo inverso na máquina", MuscleGroup.SHOULDERS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Peito no apoio, abra os braços.",
            compound = false, secondary = listOf(MuscleGroup.BACK), alts = listOf("crucifixo_inverso")),

        // —— Bíceps
        lift("rosca_direta", "Rosca direta", MuscleGroup.BICEPS, EquipmentKind.BARBELL, MovementPattern.ISOLATION,
            "Cotovelos junto ao tronco; não balance.",
            compound = false, alts = listOf("rosca_alternada", "rosca_cabo", "rosca_scott")),
        lift("rosca_alternada", "Rosca alternada", MuscleGroup.BICEPS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Uma de cada vez. Casa e academia.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("rosca_direta", "rosca_martelo")),
        lift("rosca_martelo", "Rosca martelo", MuscleGroup.BICEPS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Pegada neutra. Antebraço e braquial.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("rosca_direta")),
        lift("rosca_scott", "Rosca Scott", MuscleGroup.BICEPS, EquipmentKind.BARBELL, MovementPattern.ISOLATION,
            "Não estenda até doer o cotovelo.",
            compound = false, alts = listOf("rosca_direta")),
        lift("rosca_cabo", "Rosca no cabo", MuscleGroup.BICEPS, EquipmentKind.CABLE, MovementPattern.ISOLATION,
            "Tensão no fim. Isolador de pump.",
            compound = false, alts = listOf("rosca_direta", "rosca_elastico")),
        lift("rosca_inclinada", "Rosca inclinada", MuscleGroup.BICEPS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Banco inclinado, alonga a cabeça longa.",
            compound = false, alts = listOf("rosca_alternada")),
        lift("rosca_elastico", "Rosca com elástico", MuscleGroup.BICEPS, EquipmentKind.BAND, MovementPattern.ISOLATION,
            "Pise na faixa. Volume em casa.",
            compound = false, venues = setOf(Venue.HOME, Venue.GYM, Venue.OUTDOOR), alts = listOf("rosca_cabo")),

        // —— Tríceps
        lift("triceps_pulley", "Tríceps pulley", MuscleGroup.TRICEPS, EquipmentKind.CABLE, MovementPattern.ISOLATION,
            "Cotovelos fixos; estenda até o final.",
            compound = false, alts = listOf("triceps_maquina", "triceps_testa", "triceps_elastico")),
        lift("triceps_testa", "Tríceps testa", MuscleGroup.TRICEPS, EquipmentKind.BARBELL, MovementPattern.ISOLATION,
            "Cotovelos para cima, amplitude confortável.",
            compound = false, alts = listOf("triceps_frances", "triceps_pulley")),
        lift("triceps_frances", "Tríceps francês", MuscleGroup.TRICEPS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Úmeros estáveis. Halter ou cabo.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("triceps_testa")),
        lift("triceps_coice", "Tríceps coice", MuscleGroup.TRICEPS, EquipmentKind.DUMBBELL, MovementPattern.ISOLATION,
            "Cotovelo travado no alto. Leve, de finalizador.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("triceps_pulley")),
        lift("triceps_maquina", "Tríceps na máquina", MuscleGroup.TRICEPS, EquipmentKind.MACHINE, MovementPattern.ISOLATION,
            "Troca do pulley se a polia estiver cheia.",
            compound = false, alts = listOf("triceps_pulley")),
        lift("supino_fechado", "Supino pegada fechada", MuscleGroup.TRICEPS, EquipmentKind.BARBELL, MovementPattern.HORIZONTAL_PUSH,
            "Pegada um pouco dentro dos ombros; cotovelos próximos.",
            secondary = listOf(MuscleGroup.CHEST), alts = listOf("paralelas_triceps", "triceps_pulley")),
        lift("paralelas_triceps", "Paralelas (ênfase tríceps)", MuscleGroup.TRICEPS, EquipmentKind.BODYWEIGHT, MovementPattern.VERTICAL_PUSH,
            "Tronco mais ereto que a versão de peito.",
            secondary = listOf(MuscleGroup.CHEST),
            venues = setOf(Venue.GYM, Venue.OUTDOOR), alts = listOf("supino_fechado", "paralelas_peito")),
        lift("triceps_elastico", "Tríceps com elástico", MuscleGroup.TRICEPS, EquipmentKind.BAND, MovementPattern.ISOLATION,
            "Faixa no alto (porta). Casa.",
            compound = false, venues = setOf(Venue.HOME, Venue.GYM), alts = listOf("triceps_pulley")),

        // —— Core
        lift("prancha", "Prancha", MuscleGroup.CORE, EquipmentKind.BODYWEIGHT, MovementPattern.CORE,
            "Quadril alinhado, glúteo ativo. Segure o tempo da série.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("prancha_lateral")),
        lift("prancha_lateral", "Prancha lateral", MuscleGroup.CORE, EquipmentKind.BODYWEIGHT, MovementPattern.CORE,
            "Corpo numa linha. Troca de lado a cada série.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("prancha")),
        lift("elevacao_pernas", "Elevação de pernas na barra", MuscleGroup.CORE, EquipmentKind.BODYWEIGHT, MovementPattern.CORE,
            "Enrole a pelve, não só as pernas.",
            compound = false, venues = setOf(Venue.GYM, Venue.OUTDOOR), alts = listOf("abdominal_solo")),
        lift("abdominal_cabo", "Abdominal no cabo", MuscleGroup.CORE, EquipmentKind.CABLE, MovementPattern.CORE,
            "Flexione o tronco, não puxe só com os braços.",
            compound = false, alts = listOf("abdominal_solo")),
        lift("abdominal_solo", "Abdominal no chão", MuscleGroup.CORE, EquipmentKind.BODYWEIGHT, MovementPattern.CORE,
            "Lombar no chão. Sem puxar o pescoço.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("prancha", "dead_bug")),
        lift("dead_bug", "Inseto morto", MuscleGroup.CORE, EquipmentKind.BODYWEIGHT, MovementPattern.CORE,
            "Lombar colada. Braço e perna opostos.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("prancha")),
        lift("ab_wheel", "Roda abdominal", MuscleGroup.CORE, EquipmentKind.OTHER, MovementPattern.CORE,
            "Quadril travado. Só se o core já estiver sólido.",
            compound = false, venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("prancha")),

        // —— Kettlebell / carregamento
        lift("kettlebell_swing", "Swing com kettlebell", MuscleGroup.LEGS, EquipmentKind.KETTLEBELL, MovementPattern.HINGE,
            "É quadril, não é agachamento. Explosão no fecho.",
            secondary = listOf(MuscleGroup.BACK, MuscleGroup.CORE),
            venues = setOf(Venue.GYM, Venue.HOME), kind = MovementKind.CONDITIONING,
            alts = listOf("stiff", "farmer_walk"), staff = "Condicionamento de posterior. Não substitui o terra pesado."),
        lift("farmer_walk", "Caminhada do fazendeiro", MuscleGroup.CORE, EquipmentKind.DUMBBELL, MovementPattern.CARRY,
            "Trapézio baixo, passos curtos. Corredor ou estacionamento.",
            secondary = listOf(MuscleGroup.SHOULDERS),
            venues = setOf(Venue.GYM, Venue.OUTDOOR), kind = MovementKind.CONDITIONING,
            alts = listOf("encolhimento")),

        // —— Condicionamento curto
        lift("corda_naval", "Corda naval / battle rope", MuscleGroup.SHOULDERS, EquipmentKind.OTHER, MovementPattern.JUMP,
            "Ondas contínuas. Intervalo curto.",
            compound = false, kind = MovementKind.CONDITIONING,
            alts = listOf("mountain_climber")),
        lift("jumping_jack", "Polichinelo", MuscleGroup.CARDIO, EquipmentKind.BODYWEIGHT, MovementPattern.JUMP,
            "Aquecimento ou intervalo. Qualquer chão.",
            compound = false, kind = MovementKind.CONDITIONING,
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("corda")),
        lift("mountain_climber", "Escalador", MuscleGroup.CORE, EquipmentKind.BODYWEIGHT, MovementPattern.JUMP,
            "Quadril baixo. Condicionamento, não série de hipertrofia.",
            compound = false, kind = MovementKind.CONDITIONING,
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("prancha")),
        lift("burpee", "Burpee", MuscleGroup.CARDIO, EquipmentKind.BODYWEIGHT, MovementPattern.JUMP,
            "Só em corte avançado. Naturais: poucas reps, bem feitas.",
            compound = true, kind = MovementKind.CONDITIONING,
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("mountain_climber")),
        lift("corda", "Pular corda", MuscleGroup.CARDIO, EquipmentKind.OTHER, MovementPattern.JUMP,
            "Pés leves. 3–5 min de aquecimento ou 8–12 de intervalo.",
            compound = false, kind = MovementKind.CONDITIONING,
            venues = setOf(Venue.GYM, Venue.HOME, Venue.OUTDOOR), alts = listOf("esteira_corrida")),

        // —— Aeróbico academia
        cardio("esteira_inclinada", "Caminhada inclinada na esteira", EquipmentKind.CARDIO_MACHINE, MovementPattern.GAIT,
            "Inclinação 8–12%, passo que ainda dá para falar. LISS de perda.",
            venues = setOf(Venue.GYM), alts = listOf("bike_ergometrica", "eliptico", "caminhada"),
            staff = "Depois da musculação, não antes do agachamento. 20–30 min no corte."),
        cardio("esteira_corrida", "Corrida na esteira", EquipmentKind.CARDIO_MACHINE, MovementPattern.GAIT,
            "Pace confortável. Não soma no dia de perna pesada.",
            venues = setOf(Venue.GYM), alts = listOf("corrida_rua", "eliptico")),
        cardio("bike_ergometrica", "Bicicleta ergométrica", EquipmentKind.CARDIO_MACHINE, MovementPattern.CYCLE,
            "Cadência estável. Joelho feliz, troca da esteira.",
            venues = setOf(Venue.GYM, Venue.HOME), alts = listOf("bike_horizontal", "esteira_inclinada", "bike_rua")),
        cardio("bike_horizontal", "Bike horizontal", EquipmentKind.CARDIO_MACHINE, MovementPattern.CYCLE,
            "Encosto. Bom se a lombar reclamou do terra.",
            venues = setOf(Venue.GYM), alts = listOf("bike_ergometrica")),
        cardio("remo_ergometro", "Remo ergômetro", EquipmentKind.CARDIO_MACHINE, MovementPattern.ROW,
            "Pernas, tronco, braços — nessa ordem. Corpo todo.",
            venues = setOf(Venue.GYM), alts = listOf("esteira_inclinada")),
        cardio("escada", "Simulador de escada", EquipmentKind.CARDIO_MACHINE, MovementPattern.GAIT,
            "Postura alta. Dura nas pernas — não no dia de legs pesado.",
            venues = setOf(Venue.GYM), alts = listOf("eliptico")),
        cardio("eliptico", "Elíptico", EquipmentKind.CARDIO_MACHINE, MovementPattern.GAIT,
            "Impacto baixo. Volume de corte sem bater joelho.",
            venues = setOf(Venue.GYM), alts = listOf("bike_ergometrica", "esteira_inclinada")),

        // —— Aeróbico rua / casa
        cardio("caminhada", "Caminhada", EquipmentKind.OUTDOOR, MovementPattern.GAIT,
            "Rua, parque, esteira zero. O aeróbico que todo mundo recupera.",
            venues = setOf(Venue.OUTDOOR, Venue.HOME, Venue.GYM), alts = listOf("esteira_inclinada", "corrida_rua"),
            staff = "2–4x na semana no corte. Não precisa ser corrida."),
        cardio("corrida_rua", "Corrida na rua", EquipmentKind.OUTDOOR, MovementPattern.GAIT,
            "Pisada leve. Distância que você termina falando em frases.",
            venues = setOf(Venue.OUTDOOR), alts = listOf("esteira_corrida", "caminhada")),
        cardio("sprint_rampa", "Sprint em rampa / ladeira", EquipmentKind.OUTDOOR, MovementPattern.GAIT,
            "8–12 s forte, anda de volta. HIIT de rua, avançado.",
            venues = setOf(Venue.OUTDOOR), alts = listOf("corrida_rua"),
            hyp = "8-12 s × 6", str = "—", cut = "8-12 s × 8-10"),
        cardio("bike_rua", "Bicicleta na rua", EquipmentKind.OUTDOOR, MovementPattern.CYCLE,
            "Passeio ou treino. Mesma lógica da ergométrica.",
            venues = setOf(Venue.OUTDOOR), alts = listOf("bike_ergometrica"))
    )

    private fun lift(
        id: String,
        name: String,
        muscle: MuscleGroup,
        equipment: EquipmentKind,
        pattern: MovementPattern,
        tips: String,
        compound: Boolean = true,
        secondary: List<MuscleGroup> = emptyList(),
        venues: Set<Venue> = setOf(Venue.GYM),
        alts: List<String> = emptyList(),
        axial: Boolean = false,
        heavy: Boolean = false,
        kind: MovementKind = MovementKind.STRENGTH,
        staff: String = ""
    ): ExerciseDefinition {
        val group = muscle
        val small = !compound && group in setOf(MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS)
        val (hyp, str, cut) = GoalPlaybook.template(kind, compound, axial, small)
        return ExerciseDefinition(
            id = id,
            name = name,
            muscleGroup = group,
            secondaryMuscles = secondary,
            equipment = equipment.label,
            isCompound = compound,
            executionTips = tips,
            equipmentKind = equipment,
            venues = venues,
            kind = kind,
            pattern = pattern,
            alternatives = alts,
            isAxial = axial,
            isHeavy = heavy,
            hypertrophy = hyp,
            strength = str,
            fatLoss = cut,
            staffNote = staff
        )
    }

    private fun cardio(
        id: String,
        name: String,
        equipment: EquipmentKind,
        pattern: MovementPattern,
        tips: String,
        venues: Set<Venue>,
        alts: List<String>,
        staff: String = "",
        hyp: String? = null,
        str: String? = null,
        cut: String? = null
    ): ExerciseDefinition {
        val (h, s, c) = GoalPlaybook.template(MovementKind.CARDIO, compound = false, axial = false, smallIsolation = false)
        return ExerciseDefinition(
            id = id,
            name = name,
            muscleGroup = MuscleGroup.CARDIO,
            equipment = equipment.label,
            isCompound = false,
            executionTips = tips,
            equipmentKind = equipment,
            venues = venues,
            kind = MovementKind.CARDIO,
            pattern = pattern,
            alternatives = alts,
            hypertrophy = hyp?.let { h.copy(reps = it) } ?: h,
            strength = str?.let { s.copy(reps = it) } ?: s,
            fatLoss = cut?.let { c.copy(reps = it) } ?: c,
            staffNote = staff
        )
    }
}
