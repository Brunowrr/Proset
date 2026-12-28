package com.proset.app.domain.model

import java.time.DayOfWeek

enum class BodyProfile(val label: String, val description: String) {
    MALE(
        "Homem",
        "Mais ênfase em compostos de empurrar/puxar e progressão de carga."
    ),
    FEMALE(
        "Mulher",
        "Mais volume em glúteo, posterior e membros inferiores, com ajustes de volume."
    )
}

enum class ExperienceLevel(val label: String, val description: String) {
    BEGINNER(
        "Iniciante",
        "Menos de ~1 ano com técnica estável. 4–5 exercícios, 2–3 séries, descanso longo. Sem Rest-Pause. Eu te guiando série a série."
    ),
    INTERMEDIATE(
        "Intermediário",
        "Treina com consistência. Volume clássico: 3–4 séries, 8–12 no composto. Técnica só no isolador. Eu explico na hora."
    ),
    ADVANCED(
        "Avançado",
        "Técnica sólida, sabe autorregular. Mais volume e intensidade. Compostos pesados, Rest-Pause e Drop-set no ponto certo."
    )
}

enum class CardioPreference(val label: String, val description: String, val exerciseId: String) {
    TREADMILL("Esteira", "Se tem esteira. Eu coloco nos dias certos, não em todo treino.", "esteira_inclinada"),
    BIKE("Bike", "Ergométrica. Eu uso se a perna pede cuidado, ou para variar.", "bike_ergometrica"),
    OUTDOOR("Rua", "Caminhada ao ar livre. Costuma cair no fim de semana.", "caminhada"),
    OFF("Sem aeróbico", "Só musculação. Sem esteira, bike ou rua.", "")
}

enum class DayActivity(val label: String, val description: String, val tdeeBump: Float) {
    DESK("Sentado / escritório", "Maioria do dia sentado. O gasto fora da academia é baixo.", 0f),
    STANDING("Em pé / andando", "Trabalho em pé ou bastante deslocamento no dia.", 0.075f),
    PHYSICAL("Trabalho físico", "Obra, entrega, cozinha, carga. Gasto extra todo dia.", 0.15f)
}

enum class SleepBand(val label: String, val description: String) {
    LOW("Menos de 6 h", "Recuperação curta. Menos volume e mais descanso entre séries."),
    FAIR("6 a 7 h", "Dá para treinar. Sem excesso de técnica pesada."),
    GOOD("7 a 8 h", "Recupera bem. Volume clássico."),
    GREAT("Mais de 8 h", "Boa recuperação. Sessão pode ser um pouco maior.")
}

enum class SessionLength(val label: String, val description: String) {
    SHORT("Até 45 min", "Sessão enxuta. Compostos primeiro, poucos exercícios."),
    STANDARD("50 a 70 min", "Sessão clássica de academia."),
    LONG("Mais de 70 min", "Cabe isolador extra se o nível permitir.")
}

enum class TrainPlace(val label: String, val description: String) {
    GYM("Academia", "Barra, máquina e cabo."),
    HOME("Casa", "Halteres, peso do corpo e o que tiver."),
    MIXED("Os dois", "Academia na semana; casa se faltar.")
}

enum class DietStyle(val label: String, val description: String) {
    OMNIVORE("Como de tudo", "Carne, ovo, laticínio e peixe no cardápio."),
    NO_RED_MEAT("Sem carne vermelha", "Frango, peixe e ovo. Sem patinho e moída."),
    NO_DAIRY("Sem leite e queijo", "Sem iogurte, leite e queijo. Ovo e carne no lugar."),
    VEGETARIAN("Vegetariano", "Ovo, laticínio, feijão e tofu. Sem carne nem peixe.")
}

enum class SupplementKind(val label: String, val dose: String, val note: String) {
    WHEY("Whey", "1 scoop no lanche", "Só se a comida não fechar a proteína do dia."),
    CREATINE("Creatina", "3–5 g todo dia", "Com comida. Força e volume de treino."),
    CAFFEINE("Cafeína", "1 café 30–45 min antes", "Se você já toma. Não é obrigatório.")
}

enum class TrainingFocus(val label: String, val description: String) {
    HYPERTROPHY(
        "Hipertrofia / Massa",
        "Volume moderado-alto, 8 a 12 reps, descanso curto e ênfase em tensão muscular."
    ),
    STRENGTH(
        "Força",
        "Cargas altas, 4 a 6 reps, mais séries nos compostos e descanso longo."
    ),
    FAT_LOSS(
        "Perda de gordura",
        "Déficit calórico, mais volume de séries e descanso inteligente para preservar músculo."
    ),
    SPECIFIC_GROUPS(
        "Grupos específicos",
        "Mais volume nos músculos escolhidos (ex.: peito e braços) e manutenção no restante."
    )
}

enum class SplitType(val label: String, val shortLabel: String, val typicalDays: IntRange) {
    FULL_BODY("Corpo todo", "CT", 2..3),
    AB("AB · Superior / Inferior", "AB", 4..4),
    ABC("ABC · Push / Pull / Pernas", "ABC", 3..6),
    ABCD("ABCD · Divisão clássica", "ABCD", 4..4),
    ABCDE("ABCDE · Por grupo", "ABCDE", 5..5),
    PHUL("PHUL · Power + Hipertrofia", "PHUL", 4..4)
}

enum class MuscleGroup(val label: String) {
    CHEST("Peito"),
    BACK("Costas"),
    LEGS("Pernas"),
    SHOULDERS("Ombros"),
    BICEPS("Bíceps"),
    TRICEPS("Tríceps"),
    CORE("Abdominal"),
    CALVES("Panturrilha"),
    CARDIO("Cardio")
}

enum class EquipmentKind(val label: String) {
    BARBELL("Barra"),
    DUMBBELL("Halteres"),
    MACHINE("Máquina"),
    CABLE("Cabo"),
    BODYWEIGHT("Peso corporal"),
    KETTLEBELL("Kettlebell"),
    BAND("Elástico"),
    SMITH("Smith"),
    CARDIO_MACHINE("Esteira / bike / remo"),
    OUTDOOR("Rua / parque"),
    OTHER("Livre")
}

enum class Venue(val label: String) {
    GYM("Academia"),
    HOME("Casa"),
    OUTDOOR("Rua")
}

enum class MovementKind(val label: String) {
    STRENGTH("Musculação"),
    CARDIO("Aeróbico"),
    CONDITIONING("Condicionamento")
}

enum class MovementPattern(val label: String) {
    SQUAT("Agachar"),
    HINGE("Quadril"),
    LUNGE("Passada"),
    HORIZONTAL_PUSH("Empurrar na horizontal"),
    VERTICAL_PUSH("Empurrar na vertical"),
    HORIZONTAL_PULL("Puxar na horizontal"),
    VERTICAL_PULL("Puxar na vertical"),
    CARRY("Carregar"),
    CORE("Core"),
    ISOLATION("Isolador"),
    GAIT("Caminhada / corrida"),
    CYCLE("Pedalada"),
    ROW("Remo"),
    JUMP("Pulo")
}

data class GoalDose(
    val sets: Int,
    val reps: String,
    val restSeconds: Int
)

enum class AdvancedTechnique(val label: String, val whatIs: String, val instruction: String) {
    REST_PAUSE(
        "Rest-Pause",
        "Rest-Pause é uma técnica de intensidade. Você faz a série até quase não conseguir mais (falha), solta por 10 a 15 segundos e volta a fazer mais 3 a 5 reps com o mesmo peso. Serve para estimular o músculo sem aumentar a carga.",
        "Vá até a falha, descanse 10–15 s e complete mais 3–5 reps na mesma carga."
    ),
    DROP_SET(
        "Drop-set",
        "Drop-set é reduzir o peso na hora. Você chega na falha, diminui uns 20–30% da carga e continua a série sem descanso longo. Aumenta o volume no final do exercício.",
        "Após a falha, reduza 20–30% da carga e continue até nova falha."
    ),
    BI_SET(
        "Bi-set",
        "Bi-set é fazer dois exercícios em sequência, quase sem pausa. Terminou um, parte para o outro. Economiza tempo e aumenta o pump.",
        "Execute em seguida, sem descanso, o exercício pareado indicado."
    ),
    PEAK_CONTRACTION(
        "Pico de contração",
        "Pico de contração é segurar 1 a 2 segundos no ponto em que o músculo está mais contraído. Ajuda a sentir o músculo trabalhar, principalmente em isoladores.",
        "Segure 1–2 s no ponto de máxima contração a cada repetição."
    )
}

data class BodyCircumferences(
    val bicepsCm: Float? = null,
    val tricepsCm: Float? = null,
    val chestCm: Float? = null,
    val legsCm: Float? = null,
    val glutesCm: Float? = null
) {
    val hasAny: Boolean
        get() = listOf(bicepsCm, tricepsCm, chestCm, legsCm, glutesCm).any { it != null && it > 0f }

    fun encoded(): String = listOf(
        "biceps" to bicepsCm,
        "triceps" to tricepsCm,
        "chest" to chestCm,
        "legs" to legsCm,
        "glutes" to glutesCm
    ).mapNotNull { (key, value) -> value?.takeIf { it > 0f }?.let { "$key:$it" } }
        .joinToString(",")

    companion object {
        fun decode(raw: String?): BodyCircumferences {
            if (raw.isNullOrBlank()) return BodyCircumferences()
            val map = raw.split(",").mapNotNull { part ->
                val bits = part.split(":")
                if (bits.size != 2) null else bits[0] to bits[1].toFloatOrNull()
            }.toMap()
            return BodyCircumferences(
                bicepsCm = map["biceps"],
                tricepsCm = map["triceps"],
                chestCm = map["chest"],
                legsCm = map["legs"],
                glutesCm = map["glutes"]
            )
        }
    }
}

data class RoutineConfig(
    val trainingDays: List<DayOfWeek>,
    val focus: TrainingFocus,
    val bodyProfile: BodyProfile = BodyProfile.MALE,
    val experience: ExperienceLevel = ExperienceLevel.INTERMEDIATE,
    val age: Int = 28,
    val weightKg: Float = 75f,
    val heightCm: Float = 175f,
    val mealCount: Int = 4,
    val goals: Set<TrainingFocus> = emptySet(),
    val avoidedGroups: Set<MuscleGroup> = emptySet(),
    val adaptedGroups: Set<MuscleGroup> = emptySet(),
    val specificGroups: Set<MuscleGroup> = emptySet(),
    val circumferences: BodyCircumferences = BodyCircumferences(),
    val advancedTechniquesEnabled: Boolean = false,
    val autoRestEnabled: Boolean = true,
    val autoFichaSwap: Boolean = true,
    val fichaLockedBlock: Int = 0,
    val splitType: SplitType,
    val cardioPreference: CardioPreference = CardioPreference.TREADMILL,
    val programStartEpochDay: Long = 0L,
    val targetWeightKg: Float = 0f,
    val dayActivity: DayActivity = DayActivity.DESK,
    val sleepBand: SleepBand = SleepBand.GOOD,
    val sessionLength: SessionLength = SessionLength.STANDARD,
    val trainPlace: TrainPlace = TrainPlace.GYM,
    val dietStyle: DietStyle = DietStyle.OMNIVORE,
    val supplements: Set<SupplementKind> = emptySet(),
    val nutritionEnabled: Boolean = true,
    /** Ajuste de calorias pela balança. DataStore. */
    val dietDeltaKcal: Int = 0,
    /** Semanas com treino fechado. Null = relógio do calendário. Não grava no DataStore. */
    val trainedBlockWeeks: Int? = null,
    /** Se já existe sessão fechada neste programa. Null = desconhecido. */
    val fichaHasSessions: Boolean? = null
) {
    val dayCount: Int get() = trainingDays.size
    val effectiveGoals: Set<TrainingFocus>
        get() = goals.ifEmpty { setOf(focus) }
    val goalWeightKg: Float
        get() = if (targetWeightKg >= 40f) targetWeightKg else weightKg
    val usesWhey: Boolean get() = SupplementKind.WHEY in supplements
}

data class ScreeningResult(
    val bmi: Float,
    val bmiClass: String,
    val bmr: Int,
    val tdee: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val weeklySetsPerMuscle: Int,
    val intensityNote: String
)

data class MealPlan(
    val index: Int,
    val title: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val suggestions: List<String>
)

data class DietPlan(
    val screening: ScreeningResult,
    val meals: List<MealPlan>
)

data class ExerciseDemo(
    val youtubeId: String,
    val startSeconds: Int = 0,
    val endSeconds: Int? = null,
    val caption: String = "Como fazer o movimento"
) {
    val thumbnailUrl: String get() = "https://i.ytimg.com/vi/$youtubeId/hqdefault.jpg"
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$youtubeId&t=${startSeconds}s"
    fun embedUrl(origin: String = "https://www.youtube-nocookie.com"): String =
        buildString {
            append("https://www.youtube-nocookie.com/embed/$youtubeId")
            append("?rel=0&modestbranding=1&playsinline=1&enablejsapi=1")
            append("&origin=${java.net.URLEncoder.encode(origin, "UTF-8")}")
            if (startSeconds > 0) append("&start=$startSeconds")
        }
}

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val equipment: String,
    val isCompound: Boolean,
    val executionTips: String,
    val gifFileName: String = "$id.gif",
    val equipmentKind: EquipmentKind = EquipmentKind.OTHER,
    val venues: Set<Venue> = setOf(Venue.GYM),
    val kind: MovementKind = MovementKind.STRENGTH,
    val pattern: MovementPattern = MovementPattern.ISOLATION,
    val alternatives: List<String> = emptyList(),
    val isAxial: Boolean = false,
    val isHeavy: Boolean = false,
    val hypertrophy: GoalDose = GoalDose(3, "8-12", 90),
    val strength: GoalDose = GoalDose(4, "5-8", 150),
    val fatLoss: GoalDose = GoalDose(3, "10-12", 75),
    val staffNote: String = ""
) {
    val assetGifUri: String get() = "file:///android_asset/gifs/$gifFileName"

    fun doseFor(focus: TrainingFocus): GoalDose = when (focus) {
        TrainingFocus.STRENGTH -> strength
        TrainingFocus.FAT_LOSS -> fatLoss
        TrainingFocus.SPECIFIC_GROUPS -> hypertrophy
        TrainingFocus.HYPERTROPHY -> hypertrophy
    }
}

data class SessionBlueprint(
    val letter: Char,
    val title: String,
    val subtitle: String,
    val focusMuscles: List<MuscleGroup>,
    val exerciseIds: List<String>
)

data class PlannedExercise(
    val definition: ExerciseDefinition,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val technique: AdvancedTechnique? = null,
    val pairedExerciseId: String? = null,
    val notes: String = ""
)

data class GeneratedSession(
    val letter: Char,
    val title: String,
    val subtitle: String,
    val exercises: List<PlannedExercise>
)

data class WeeklyPlan(
    val splitType: SplitType,
    val sessionsByDay: Map<DayOfWeek, GeneratedSession>
)
