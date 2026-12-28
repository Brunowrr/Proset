/* Banco interno do staff — musculação, máquina, casa, rua, aeróbico. */
(function (g) {
  function doseLift(compound, axial, small) {
    return {
      HYPERTROPHY: { sets: axial ? 4 : compound ? 3 : 3, reps: axial ? "6-10" : compound ? "8-12" : small ? "12-15" : "10-12", rest: axial ? 150 : compound ? 90 : small ? 50 : 60 },
      STRENGTH: { sets: axial ? 5 : compound ? 4 : 3, reps: axial ? "4-6" : compound ? "5-8" : "8-10", rest: axial ? 180 : compound ? 150 : 90 },
      FAT_LOSS: { sets: compound ? 3 : 2, reps: compound ? "10-12" : "12-15", rest: compound ? 75 : 45 }
    };
  }
  function doseCardio() {
    return {
      HYPERTROPHY: { sets: 1, reps: "10-15 min", rest: 0 },
      STRENGTH: { sets: 1, reps: "—", rest: 0 },
      FAT_LOSS: { sets: 1, reps: "20-30 min", rest: 0 }
    };
  }
  function doseCond() {
    return {
      HYPERTROPHY: { sets: 3, reps: "30-40 s", rest: 45 },
      STRENGTH: { sets: 2, reps: "20-30 s", rest: 60 },
      FAT_LOSS: { sets: 4, reps: "30-40 s", rest: 30 }
    };
  }
  function L(id, name, muscle, eq, pattern, compound, o) {
    o = o || {};
    const kind = o.k || "STRENGTH";
    const small = !compound && ["Ombros", "Bíceps", "Tríceps"].includes(muscle);
    const dose = kind === "CARDIO" ? doseCardio() : kind === "CONDITIONING" ? doseCond() : doseLift(compound, !!o.axial, small);
    if (o.cutReps) dose.FAT_LOSS.reps = o.cutReps;
    if (o.hypReps) dose.HYPERTROPHY.reps = o.hypReps;
    return {
      id, name, muscle, eq, pattern, compound, kind,
      v: o.v || ["GYM"], a: o.a || [], t: o.t || "", s: o.s || "",
      axial: !!o.axial, heavy: !!o.heavy, dose
    };
  }
  const LIB = [
    L("supino_reto", "Supino reto com barra", "Peito", "Barra", "HORIZONTAL_PUSH", true, { heavy: 1, a: ["supino_maquina", "supino_halteres", "flexao"], t: "Escápulas juntas, barra no meio do peito." }),
    L("supino_halteres", "Supino reto com halteres", "Peito", "Halteres", "HORIZONTAL_PUSH", true, { v: ["GYM", "HOME"], a: ["supino_reto", "flexao"], t: "Halteres alinhados ao peito." }),
    L("supino_inclinado", "Supino inclinado com halteres", "Peito", "Halteres", "HORIZONTAL_PUSH", true, { v: ["GYM", "HOME"], a: ["supino_inclinado_barra", "supino_maquina"], t: "Banco 30–45°." }),
    L("supino_inclinado_barra", "Supino inclinado com barra", "Peito", "Barra", "HORIZONTAL_PUSH", true, { a: ["supino_inclinado"], t: "Barra no alto do peito." }),
    L("supino_declinado", "Supino declinado", "Peito", "Barra", "HORIZONTAL_PUSH", true, { a: ["paralelas_peito"], t: "Amplitude controlada." }),
    L("supino_maquina", "Supino na máquina", "Peito", "Máquina", "HORIZONTAL_PUSH", true, { a: ["supino_reto", "pec_deck"], s: "Troca clássica quando o banco está ocupado.", t: "Assento na linha do mamilo." }),
    L("pec_deck", "Pec deck / voador", "Peito", "Máquina", "ISOLATION", false, { a: ["crucifixo", "crossover"], t: "Junte os antebraços e segure 1 s." }),
    L("crucifixo", "Crucifixo no banco", "Peito", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["pec_deck", "crossover"], t: "Cotovelo macio, alongue o peito." }),
    L("crossover", "Cross over no cabo", "Peito", "Cabo", "ISOLATION", false, { a: ["pec_deck", "crucifixo"], t: "Cruze as mãos à frente." }),
    L("flexao", "Flexão de braço", "Peito", "Peso corporal", "HORIZONTAL_PUSH", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["supino_reto", "flexao_inclinada"], t: "Tronco rígido, cotovelos a 45°." }),
    L("flexao_inclinada", "Flexão inclinada", "Peito", "Peso corporal", "HORIZONTAL_PUSH", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["flexao"], t: "Mãos no banco. Mais fácil." }),
    L("paralelas_peito", "Paralelas (peito)", "Peito", "Peso corporal", "HORIZONTAL_PUSH", true, { v: ["GYM", "OUTDOOR"], a: ["supino_declinado", "paralelas_triceps"], t: "Tronco à frente." }),
    L("crucifixo_cabo", "Crucifixo no cabo", "Peito", "Cabo", "ISOLATION", false, { a: ["crossover"], t: "Abra em arco." }),

    L("levantamento_terra", "Levantamento terra", "Costas", "Barra", "HINGE", true, { axial: 1, heavy: 1, a: ["terra_romeno", "stiff"], t: "Barra colada, hip drive." }),
    L("terra_romeno", "Terra romeno", "Costas", "Barra", "HINGE", true, { axial: 1, a: ["stiff", "levantamento_terra"], t: "Quadril para trás." }),
    L("barra_fixa", "Barra fixa (pronada)", "Costas", "Peso corporal", "VERTICAL_PULL", true, { heavy: 1, v: ["GYM", "HOME", "OUTDOOR"], a: ["puxada_frente", "barra_fixa_supinada"], t: "Peito para a barra." }),
    L("barra_fixa_supinada", "Barra fixa supinada", "Costas", "Peso corporal", "VERTICAL_PULL", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["barra_fixa"], t: "Palmas para você." }),
    L("puxada_frente", "Puxada frente", "Costas", "Cabo", "VERTICAL_PULL", true, { a: ["barra_fixa", "puxada_neutra", "pulldown_maquina"], t: "Cotovelo, peito aberto." }),
    L("puxada_neutra", "Puxada pegada neutra", "Costas", "Cabo", "VERTICAL_PULL", true, { a: ["puxada_frente"], t: "Triângulo, cotovelo no bolso." }),
    L("pulldown_maquina", "Puxada na máquina", "Costas", "Máquina", "VERTICAL_PULL", true, { a: ["puxada_frente", "barra_fixa"], t: "Peito no encosto." }),
    L("remada_curvada", "Remada curvada com barra", "Costas", "Barra", "HORIZONTAL_PULL", true, { heavy: 1, a: ["remada_maquina", "remada_baixa", "remada_unilateral"], t: "Puxe ao umbigo." }),
    L("remada_unilateral", "Remada unilateral", "Costas", "Halteres", "HORIZONTAL_PULL", true, { v: ["GYM", "HOME"], a: ["remada_curvada", "remada_baixa"], t: "Cotovelo, não o pescoço." }),
    L("remada_baixa", "Remada baixa no cabo", "Costas", "Cabo", "HORIZONTAL_PULL", true, { a: ["remada_maquina", "remada_curvada"], t: "Escápulas no final." }),
    L("remada_maquina", "Remada na máquina", "Costas", "Máquina", "HORIZONTAL_PULL", true, { a: ["remada_baixa", "remada_curvada"], t: "Peito no apoio. Troca da barra." }),
    L("remada_cavalinho", "Remada cavalinho", "Costas", "Barra", "HORIZONTAL_PULL", true, { a: ["remada_curvada"], t: "Cotovelo raspa o tronco." }),
    L("remada_invertida", "Remada invertida", "Costas", "Peso corporal", "HORIZONTAL_PULL", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["remada_baixa"], t: "Peito na barra." }),
    L("face_pull", "Puxada ao rosto", "Ombros", "Cabo", "ISOLATION", false, { a: ["crucifixo_inverso"], t: "Puxe ao rosto, ombro externo." }),
    L("encolhimento", "Encolhimento de ombros", "Costas", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["encolhimento_barra"], t: "Sobe na vertical." }),
    L("encolhimento_barra", "Encolhimento com barra", "Costas", "Barra", "ISOLATION", false, { a: ["encolhimento"], t: "Sem rolar o ombro." }),

    L("agachamento", "Agachamento livre", "Pernas", "Barra", "SQUAT", true, { axial: 1, heavy: 1, a: ["agachamento_hack", "leg_press", "agachamento_goblet", "agachamento_smith"], t: "Joelho na linha do pé." }),
    L("agachamento_frontal", "Agachamento frontal", "Pernas", "Barra", "SQUAT", true, { axial: 1, a: ["agachamento", "agachamento_goblet"], t: "Cotovelos altos." }),
    L("agachamento_goblet", "Agachamento goblet", "Pernas", "Halteres", "SQUAT", true, { v: ["GYM", "HOME"], a: ["agachamento", "agachamento_livre_pc"], t: "Halter no peito." }),
    L("agachamento_livre_pc", "Agachamento (peso corporal)", "Pernas", "Peso corporal", "SQUAT", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["agachamento_goblet"], t: "Mesma dobra, sem carga." }),
    L("agachamento_hack", "Agachamento no hack", "Pernas", "Máquina", "SQUAT", true, { a: ["leg_press", "agachamento_smith"], s: "Máquina pesada de perna.", t: "Lombar no encosto." }),
    L("agachamento_smith", "Agachamento no Smith", "Pernas", "Smith", "SQUAT", true, { a: ["agachamento", "agachamento_hack"], t: "Pés um pouco à frente." }),
    L("leg_press", "Leg press 45°", "Pernas", "Máquina", "SQUAT", true, { heavy: 1, a: ["agachamento", "agachamento_hack"], t: "Lombar apoiada, não trave." }),
    L("stiff", "Stiff / RDL", "Pernas", "Barra", "HINGE", true, { axial: 1, a: ["terra_romeno", "mesa_flexora", "stiff_halteres"], t: "Quadril para trás." }),
    L("stiff_halteres", "Stiff com halteres", "Pernas", "Halteres", "HINGE", true, { v: ["GYM", "HOME"], a: ["stiff"], t: "Mesmo padrão em casa." }),
    L("afundo", "Afundo", "Pernas", "Halteres", "LUNGE", true, { v: ["GYM", "HOME"], a: ["afundo_caminhando", "agachamento_bulgaro"], t: "Tronco ereto." }),
    L("afundo_caminhando", "Afundo caminhando", "Pernas", "Halteres", "LUNGE", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["afundo"], t: "Passos iguais." }),
    L("agachamento_bulgaro", "Agachamento búlgaro", "Pernas", "Halteres", "LUNGE", true, { v: ["GYM", "HOME"], a: ["afundo"], t: "Pé de trás no banco." }),
    L("cadeira_extensora", "Cadeira extensora", "Pernas", "Máquina", "ISOLATION", false, { a: ["agachamento"], t: "Sem estalar o joelho." }),
    L("mesa_flexora", "Mesa flexora", "Pernas", "Máquina", "ISOLATION", false, { a: ["stiff", "flexora_em_pe"], t: "Posterior no topo." }),
    L("flexora_em_pe", "Flexora em pé", "Pernas", "Máquina", "ISOLATION", false, { a: ["mesa_flexora"], t: "Uma perna. Troca da mesa." }),
    L("hip_thrust", "Hip thrust", "Pernas", "Barra", "HINGE", true, { a: ["elevacao_quadril", "abducao"], s: "Glúteo: composto de quadril.", t: "Calcanhar, glúteo no topo." }),
    L("elevacao_quadril", "Elevação de quadril", "Pernas", "Peso corporal", "HINGE", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["hip_thrust"], t: "Aperta 1 s." }),
    L("abducao", "Cadeira abdutora", "Pernas", "Máquina", "ISOLATION", false, { a: ["hip_thrust"], t: "Abra sem descolar o quadril." }),
    L("aducao", "Cadeira adutora", "Pernas", "Máquina", "ISOLATION", false, { a: ["afundo"], t: "Complemento, não principal." }),
    L("step_up", "Step-up", "Pernas", "Halteres", "LUNGE", true, { v: ["GYM", "HOME", "OUTDOOR"], a: ["afundo"], t: "Empurre o calcanhar de cima." }),
    L("panturrilha_em_pe", "Panturrilha em pé", "Panturrilha", "Máquina", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["panturrilha_sentado"], t: "Alongue e pause." }),
    L("panturrilha_sentado", "Panturrilha sentada", "Panturrilha", "Máquina", "ISOLATION", false, { a: ["panturrilha_em_pe"], t: "Sóleo. Amplitude completa." }),

    L("desenvolvimento_militar", "Desenvolvimento militar", "Ombros", "Barra", "VERTICAL_PUSH", true, { heavy: 1, a: ["desenvolvimento_halteres", "desenvolvimento_maquina"], t: "Core travado." }),
    L("desenvolvimento_halteres", "Desenvolvimento com halteres", "Ombros", "Halteres", "VERTICAL_PUSH", true, { v: ["GYM", "HOME"], a: ["desenvolvimento_militar", "desenvolvimento_maquina"], t: "Cotovelos sob os punhos." }),
    L("desenvolvimento_maquina", "Desenvolvimento na máquina", "Ombros", "Máquina", "VERTICAL_PUSH", true, { a: ["desenvolvimento_halteres"], t: "Punhos na linha da orelha." }),
    L("arnold_press", "Desenvolvimento Arnold", "Ombros", "Halteres", "VERTICAL_PUSH", true, { v: ["GYM", "HOME"], a: ["desenvolvimento_halteres"], t: "Gira na subida. Volume, não 1RM." }),
    L("elevacao_lateral", "Elevação lateral", "Ombros", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["elevacao_lateral_cabo"], t: "Até a linha do ombro." }),
    L("elevacao_lateral_cabo", "Elevação lateral no cabo", "Ombros", "Cabo", "ISOLATION", false, { a: ["elevacao_lateral"], t: "Tensão contínua." }),
    L("elevacao_frontal", "Elevação frontal", "Ombros", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["desenvolvimento_militar"], t: "Até a linha dos ombros." }),
    L("crucifixo_inverso", "Crucifixo inverso", "Ombros", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["face_pull", "crucifixo_inverso_maquina"], t: "Posterior. Sem lombar." }),
    L("crucifixo_inverso_maquina", "Crucifixo inverso na máquina", "Ombros", "Máquina", "ISOLATION", false, { a: ["crucifixo_inverso"], t: "Peito no apoio." }),

    L("rosca_direta", "Rosca direta", "Bíceps", "Barra", "ISOLATION", false, { a: ["rosca_alternada", "rosca_cabo", "rosca_scott"], t: "Cotovelo colado." }),
    L("rosca_alternada", "Rosca alternada", "Bíceps", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["rosca_direta", "rosca_martelo"], t: "Uma de cada vez." }),
    L("rosca_martelo", "Rosca martelo", "Bíceps", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["rosca_direta"], t: "Pegada neutra." }),
    L("rosca_scott", "Rosca Scott", "Bíceps", "Barra", "ISOLATION", false, { a: ["rosca_direta"], t: "Não estenda até doer." }),
    L("rosca_cabo", "Rosca no cabo", "Bíceps", "Cabo", "ISOLATION", false, { a: ["rosca_direta", "rosca_elastico"], t: "Tensão no fim." }),
    L("rosca_inclinada", "Rosca inclinada", "Bíceps", "Halteres", "ISOLATION", false, { a: ["rosca_alternada"], t: "Banco inclinado." }),
    L("rosca_elastico", "Rosca com elástico", "Bíceps", "Elástico", "ISOLATION", false, { v: ["HOME", "GYM", "OUTDOOR"], a: ["rosca_cabo"], t: "Pise na faixa." }),

    L("triceps_pulley", "Tríceps pulley", "Tríceps", "Cabo", "ISOLATION", false, { a: ["triceps_maquina", "triceps_testa", "triceps_elastico"], t: "Cotovelo fixo." }),
    L("triceps_testa", "Tríceps testa", "Tríceps", "Barra", "ISOLATION", false, { a: ["triceps_frances", "triceps_pulley"], t: "Cotovelo para o teto." }),
    L("triceps_frances", "Tríceps francês", "Tríceps", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["triceps_testa"], t: "Úmeros estáveis." }),
    L("triceps_coice", "Tríceps coice", "Tríceps", "Halteres", "ISOLATION", false, { v: ["GYM", "HOME"], a: ["triceps_pulley"], t: "Finalizador leve." }),
    L("triceps_maquina", "Tríceps na máquina", "Tríceps", "Máquina", "ISOLATION", false, { a: ["triceps_pulley"], t: "Troca da polia." }),
    L("supino_fechado", "Supino pegada fechada", "Tríceps", "Barra", "HORIZONTAL_PUSH", true, { a: ["paralelas_triceps", "triceps_pulley"], t: "Cotovelos próximos." }),
    L("paralelas_triceps", "Paralelas (tríceps)", "Tríceps", "Peso corporal", "VERTICAL_PUSH", true, { v: ["GYM", "OUTDOOR"], a: ["supino_fechado", "paralelas_peito"], t: "Tronco mais ereto." }),
    L("triceps_elastico", "Tríceps com elástico", "Tríceps", "Elástico", "ISOLATION", false, { v: ["HOME", "GYM"], a: ["triceps_pulley"], t: "Faixa na porta." }),

    L("prancha", "Prancha", "Core", "Peso corporal", "CORE", false, { v: ["GYM", "HOME", "OUTDOOR"], a: ["prancha_lateral"], t: "Quadril alinhado." }),
    L("prancha_lateral", "Prancha lateral", "Core", "Peso corporal", "CORE", false, { v: ["GYM", "HOME", "OUTDOOR"], a: ["prancha"], t: "Corpo numa linha." }),
    L("elevacao_pernas", "Elevação de pernas na barra", "Core", "Peso corporal", "CORE", false, { v: ["GYM", "OUTDOOR"], a: ["abdominal_solo"], t: "Enrole a pelve." }),
    L("abdominal_cabo", "Abdominal no cabo", "Core", "Cabo", "CORE", false, { a: ["abdominal_solo"], t: "Flexione o tronco." }),
    L("abdominal_solo", "Abdominal no chão", "Core", "Peso corporal", "CORE", false, { v: ["GYM", "HOME", "OUTDOOR"], a: ["prancha", "dead_bug"], t: "Sem puxar o pescoço." }),
    L("dead_bug", "Inseto morto", "Core", "Peso corporal", "CORE", false, { v: ["GYM", "HOME"], a: ["prancha"], t: "Lombar colada." }),
    L("ab_wheel", "Roda abdominal", "Core", "Livre", "CORE", false, { v: ["GYM", "HOME"], a: ["prancha"], t: "Só com core sólido." }),

    L("kettlebell_swing", "Swing com kettlebell", "Pernas", "Kettlebell", "HINGE", true, { k: "CONDITIONING", v: ["GYM", "HOME"], a: ["stiff", "farmer_walk"], s: "Condicionamento de posterior. Não substitui o terra.", t: "É quadril, não agachamento." }),
    L("farmer_walk", "Caminhada do fazendeiro", "Core", "Halteres", "CARRY", true, { k: "CONDITIONING", v: ["GYM", "OUTDOOR"], a: ["encolhimento"], t: "Passos curtos, trapézio baixo." }),
    L("corda_naval", "Corda naval", "Ombros", "Livre", "JUMP", false, { k: "CONDITIONING", a: ["mountain_climber"], t: "Ondas contínuas." }),
    L("jumping_jack", "Polichinelo", "Cardio", "Peso corporal", "JUMP", false, { k: "CONDITIONING", v: ["GYM", "HOME", "OUTDOOR"], a: ["corda"], t: "Aquecimento ou intervalo." }),
    L("mountain_climber", "Escalador", "Core", "Peso corporal", "JUMP", false, { k: "CONDITIONING", v: ["GYM", "HOME", "OUTDOOR"], a: ["prancha"], t: "Quadril baixo." }),
    L("burpee", "Burpee", "Cardio", "Peso corporal", "JUMP", true, { k: "CONDITIONING", v: ["GYM", "HOME", "OUTDOOR"], a: ["mountain_climber"], t: "Poucas reps, bem feitas." }),
    L("corda", "Pular corda", "Cardio", "Livre", "JUMP", false, { k: "CONDITIONING", v: ["GYM", "HOME", "OUTDOOR"], a: ["esteira_corrida"], t: "Pés leves." }),

    L("esteira_inclinada", "Caminhada inclinada na esteira", "Cardio", "Esteira / bike / remo", "GAIT", false, { k: "CARDIO", a: ["bike_ergometrica", "eliptico", "caminhada"], s: "Depois da musculação. 20–30 min no corte.", t: "Inclinação 8–12%, ainda dá para falar." }),
    L("esteira_corrida", "Corrida na esteira", "Cardio", "Esteira / bike / remo", "GAIT", false, { k: "CARDIO", a: ["corrida_rua", "eliptico"], t: "Pace confortável." }),
    L("bike_ergometrica", "Bicicleta ergométrica", "Cardio", "Esteira / bike / remo", "CYCLE", false, { k: "CARDIO", v: ["GYM", "HOME"], a: ["bike_horizontal", "esteira_inclinada", "bike_rua"], t: "Cadência estável." }),
    L("bike_horizontal", "Bike horizontal", "Cardio", "Esteira / bike / remo", "CYCLE", false, { k: "CARDIO", a: ["bike_ergometrica"], t: "Bom se a lombar reclamou." }),
    L("remo_ergometro", "Remo ergômetro", "Cardio", "Esteira / bike / remo", "ROW", false, { k: "CARDIO", a: ["esteira_inclinada"], t: "Pernas, tronco, braços." }),
    L("escada", "Simulador de escada", "Cardio", "Esteira / bike / remo", "GAIT", false, { k: "CARDIO", a: ["eliptico"], t: "Não no dia de legs pesado." }),
    L("eliptico", "Elíptico", "Cardio", "Esteira / bike / remo", "GAIT", false, { k: "CARDIO", a: ["bike_ergometrica", "esteira_inclinada"], t: "Impacto baixo." }),
    L("caminhada", "Caminhada", "Cardio", "Rua / parque", "GAIT", false, { k: "CARDIO", v: ["OUTDOOR", "HOME", "GYM"], a: ["esteira_inclinada", "corrida_rua"], s: "2–4x na semana no corte.", t: "Rua, parque ou esteira zero." }),
    L("corrida_rua", "Corrida na rua", "Cardio", "Rua / parque", "GAIT", false, { k: "CARDIO", v: ["OUTDOOR"], a: ["esteira_corrida", "caminhada"], t: "Pisada leve." }),
    L("sprint_rampa", "Sprint em rampa", "Cardio", "Rua / parque", "GAIT", false, { k: "CARDIO", v: ["OUTDOOR"], a: ["corrida_rua"], hypReps: "8-12 s × 6", cutReps: "8-12 s × 8-10", t: "8–12 s forte, anda de volta." }),
    L("bike_rua", "Bicicleta na rua", "Cardio", "Rua / parque", "CYCLE", false, { k: "CARDIO", v: ["OUTDOOR"], a: ["bike_ergometrica"], t: "Mesma lógica da ergométrica." })
  ];

  g.LIBRARY = LIB;
  g.CATALOG = Object.fromEntries(LIB.map(function (x) { return [x.id, x]; }));
  g.MUSCLE_OF = Object.fromEntries(LIB.map(function (x) { return [x.id, x.muscle]; }));
  g.cat = function (id) {
    return g.CATALOG[id] || { id: id, name: id, muscle: "", compound: false, kind: "STRENGTH", eq: "", a: [], dose: doseLift(true, false, false), t: "", s: "" };
  };
  g.altsOf = function (muscle) {
    return LIB.filter(function (x) { return x.muscle === muscle && x.kind === "STRENGTH"; })
      .sort(function (a, b) { return (b.compound ? 1 : 0) - (a.compound ? 1 : 0); })
      .map(function (x) { return x.id; });
  };
  g.librarySummary = function () {
    const gym = LIB.filter(function (x) { return x.v.indexOf("GYM") >= 0; }).length;
    const home = LIB.filter(function (x) { return x.v.indexOf("HOME") >= 0; }).length;
    const out = LIB.filter(function (x) { return x.v.indexOf("OUTDOOR") >= 0; }).length;
    const cardio = LIB.filter(function (x) { return x.kind === "CARDIO"; }).length;
    const machine = LIB.filter(function (x) { return x.eq === "Máquina" || x.eq.indexOf("Esteira") === 0; }).length;
    return LIB.length + " movimentos · " + gym + " academia · " + home + " casa · " + out + " rua · " + cardio + " aeróbico · " + machine + " máquinas";
  };
  g.GOAL_QTY = {
    HYPERTROPHY: "Massa: ~10–18 séries duras/semana por grupo. Compostos 6–12, isolador 10–15. Aeróbico opcional e curto.",
    STRENGTH: "Força: 8–16 séries, 4–6 reps no principal, descanso longo. Aeróbico não no dia do terra.",
    FAT_LOSS: "Perda: guarda 10–16 séries de músculo + 20–30 min de aeróbico fácil 3–4x, depois da musculação.",
    SPECIFIC_GROUPS: "Ênfase: +4 séries no grupo escolhido. Ponto fraco primeiro."
  };
})(window);
