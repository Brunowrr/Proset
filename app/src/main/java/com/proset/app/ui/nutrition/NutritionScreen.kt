package com.proset.app.ui.nutrition

import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proset.app.domain.model.MealPlan
import com.proset.app.domain.nutrition.DietAdapt
import com.proset.app.domain.nutrition.FoodSwap
import com.proset.app.domain.nutrition.ShoppingList
import com.proset.app.domain.nutrition.ShopList
import com.proset.app.ui.theme.VoltLime
import com.proset.app.ui.components.StampScene
import com.proset.app.ui.components.WaterCard

@Composable
fun NutritionRoute(viewModel: NutritionViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    NutritionScreen(
        ui = ui,
        onMeals = viewModel::setMealCount,
        onEat = viewModel::eat,
        onExtra = viewModel::addExtra,
        onDismissExtra = viewModel::dismissExtra,
        onWater = viewModel::addWater,
        onCyclePlate = viewModel::cyclePlate,
        onSwapPlate = viewModel::swapPlate,
        onLogWeight = { kg, waist -> viewModel.logWeight(kg, waist) },
        onAckDiet = viewModel::ackDietSwap,
        onSnoozeDiet = viewModel::snoozeDietAsk,
        onToggleShop = viewModel::toggleShop
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    ui: NutritionUi?,
    onMeals: (Int) -> Unit = {},
    onEat: (MealPlan, String) -> Unit = { _, _ -> },
    onExtra: () -> Unit = {},
    onDismissExtra: (String) -> Unit = {},
    onWater: () -> Unit = {},
    onCyclePlate: (MealPlan) -> Unit = {},
    onSwapPlate: (String, String) -> Unit = { _, _ -> },
    onLogWeight: (String, String) -> Unit = { _, _ -> },
    onAckDiet: () -> Unit = {},
    onSnoozeDiet: () -> Unit = {},
    onToggleShop: (String) -> Unit = {}
) {
    if (ui == null) {
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator(color = VoltLime)
            Spacer(Modifier.height(16.dp))
            Text("Montando seu plano alimentar…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val diet = ui.diet
    var tip by remember { mutableStateOf<String?>(null) }
    var shopOpen by remember { mutableStateOf(false) }
    val tips = mapOf(
        "imc" to "IMC: peso ÷ altura². Mostra se o peso combina com a estatura.",
        "tmb" to "TMB: calorias que o corpo gasta parado, só para viver.",
        "tdee" to "TDEE: TMB + treinos. É o gasto do dia e a base da dieta.",
        "meta" to if (ui.overGoal)
            "Você bateu a meta e comeu mais. Superávit — comum quando está ganhando massa."
        else
            "O que falta no dia. Dois toques na refeição: some daqui e entra no Painel. Um pouco mais abre um extra. Extra fica gravado até você marcar ou fechar no X.",
        "p" to "Proteína: músculo e saciedade. Espalhe nas refeições.",
        "c" to "Carboidrato: energia do treino. Fica maior no almoço.",
        "g" to "Gordura: hormônio e absorção. Não zere.",
        "vol" to diet.intensityNote
    )
    val eatenFrac = if (diet.calories <= 0) 0f else (ui.eatenKcal / diet.calories.toFloat()).coerceIn(0f, 1f)
    val extraNote = when {
        ui.extraCount <= 0 -> ""
        else -> " · +${ui.extraCount} extra"
    }
    val weightUp = ui.dietAdvice?.kind == DietAdapt.Kind.ASK || ui.dietAdvice?.kind == DietAdapt.Kind.SWAPPED
    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Nutrição", style = MaterialTheme.typography.labelLarge, color = VoltLime)
        Text("O que falta hoje", style = MaterialTheme.typography.displaySmall)
        Text(
            "${ui.plannedDone} de ${diet.meals.size} do plano$extraNote · dois toques: some daqui e vai ao Painel",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (weightUp) {
            DietAdaptCard(ui.dietAdvice, ui.weightKg, ui.heightCm, ui.waistCm, onLogWeight, onAckDiet, onSnoozeDiet)
        }
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(132.dp)) {
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 9.dp,
                        strokeCap = StrokeCap.Round
                    )
                    CircularProgressIndicator(
                        progress = { eatenFrac },
                        modifier = Modifier.fillMaxSize(),
                        color = VoltLime,
                        strokeWidth = 9.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        if (ui.overGoal) "+${ui.surplusKcal}"
                        else if (ui.kcalDone) "✓"
                        else "${ui.remainingKcal.coerceAtLeast(0)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (ui.overGoal) "kcal acima da meta · superávit · meta ${diet.calories}"
                        else if (ui.kcalDone) "Meta de calorias fechada · ${diet.calories} kcal"
                        else "kcal restantes · meta ${diet.calories}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HelpMark(selected = tip == "meta") { tip = if (tip == "meta") null else "meta" }
                }
                if (tip == "meta") TipBox(tips["meta"].orEmpty())
                Spacer(Modifier.height(10.dp))
                MacroRemain(macroRemainLabel("Proteína", ui.remainingP), diet.proteinG, ui.eatenP, tip == "p") {
                    tip = if (tip == "p") null else "p"
                }
                if (tip == "p") TipBox(tips["p"].orEmpty())
                MacroRemain(macroRemainLabel("Carboidrato", ui.remainingC), diet.carbsG, ui.eatenC, tip == "c") {
                    tip = if (tip == "c") null else "c"
                }
                if (tip == "c") TipBox(tips["c"].orEmpty())
                MacroRemain(macroRemainLabel("Gordura", ui.remainingF), diet.fatG, ui.eatenF, tip == "g") {
                    tip = if (tip == "g") null else "g"
                }
                if (tip == "g") TipBox(tips["g"].orEmpty())
            }
        }
        if (ui.pending.isEmpty()) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("Dia alimentar fechado", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (ui.overGoal)
                            "Plano feito e você ainda comeu ${ui.surplusKcal} kcal a mais. Superávit registrado no Painel."
                        else
                            "As refeições do plano já foram para o Painel. Ainda com fome? Um pouco mais embaixo.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Text("Próxima refeição", color = VoltLime, style = MaterialTheme.typography.titleMedium)
            var armedTitle by remember { mutableStateOf<String?>(null) }
            ui.pending.forEachIndexed { idx, meal ->
                val extra = meal.title in ui.extraTitles
                MealCard(
                    meal = meal,
                    food = ShoppingList.plateOf(meal, ui.mealPlates, ui.mealPicks),
                    next = idx == 0 && !extra,
                    extra = extra,
                    dietStyle = ui.dietStyle,
                    usesWhey = ui.usesWhey,
                    armed = armedTitle == meal.title,
                    onArm = { armedTitle = meal.title },
                    onEat = { food ->
                        armedTitle = null
                        onEat(meal, food)
                    },
                    onCyclePlate = { onCyclePlate(meal) },
                    onSwapPlate = { line -> onSwapPlate(meal.title, line) },
                    onDismiss = if (extra) ({
                        armedTitle = null
                        onDismissExtra(meal.title)
                    }) else null
                )
            }
        }
        if (ui.extraHint != null) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onExtra)
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("＋ Um pouco mais", color = VoltLime, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Gera ${ui.extraHint} agora, no padrão das refeições de cima",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                "Já tem café, lanches, almoço, jantar e ceia hoje.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (ui.doneLabels.isNotEmpty()) {
            Text("Já feito hoje", color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ui.doneLabels.forEach { label ->
                    Text(
                        "✓ $label",
                        color = VoltLime,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(VoltLime.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Text("CADASTRO E LISTA", color = VoltLime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        if (!weightUp) {
            DietAdaptCard(ui.dietAdvice, ui.weightKg, ui.heightCm, ui.waistCm, onLogWeight, onAckDiet, onSnoozeDiet)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 4, 5).forEach { count ->
                FilterChip(
                    selected = diet.meals.size == count,
                    onClick = { onMeals(count) },
                    label = { Text("$count refeições") }
                )
            }
        }
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().clickable { shopOpen = true }
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("LISTA DE COMPRAS", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                Text("Lista da semana", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "7 dias no mercado, no que está no cardápio agora. Trocar prato ou alimento atualiza a lista.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (ui.supplementTips.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SUPLEMENTAÇÃO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                    Text("O que fecha o treino", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ui.supplementTips.forEach { tip ->
                        Text(tip.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${tip.dose} · ${tip.note}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        WaterCard(
            ml = ui.waterMl,
            goalMl = ui.waterGoalMl,
            glassMl = ui.waterGlassMl,
            onAdd = onWater
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricChip("IMC", "${diet.bmi}", "imc", tip, { tip = if (tip == "imc") null else "imc" }, Modifier.weight(1f))
            MetricChip("TMB", "${diet.bmr}", "tmb", tip, { tip = if (tip == "tmb") null else "tmb" }, Modifier.weight(1f))
            MetricChip("TDEE", "${diet.tdee}", "tdee", tip, { tip = if (tip == "tdee") null else "tdee" }, Modifier.weight(1f))
        }
        if (tip in listOf("imc", "tmb", "tdee")) {
            TipBox(tips[tip].orEmpty())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(diet.intensityNote, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            HelpMark(selected = tip == "vol") { tip = if (tip == "vol") null else "vol" }
        }
        if (tip == "vol") TipBox(tips["vol"].orEmpty())
    }
    if (shopOpen) {
        ShoppingListSheet(
            list = remember(diet.meals, diet.calories, diet.proteinG, ui.mealPlates, ui.mealPicks) {
                ShoppingList.fromPlan(
                    meals = diet.meals,
                    days = 7,
                    kcalDay = diet.calories,
                    proteinDay = diet.proteinG,
                    plates = ui.mealPlates,
                    picks = ui.mealPicks,
                    bonus = ui.shopBonus
                )
            },
            got = ui.shopGot,
            onToggle = onToggleShop,
            onClose = { shopOpen = false }
        )
    }
    if (ui.stampTitle != null) {
        StampScene(ui.stampTitle, ui.stampSub.orEmpty())
    }
    }
}

private fun macroRemainLabel(name: String, remaining: Int): String =
    if (remaining >= 0) "$name ${remaining}g" else "$name +${-remaining}g acima"

@Composable
private fun ShoppingListSheet(
    list: ShopList,
    got: Set<String>,
    onToggle: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("LISTA", color = VoltLime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("✕") }
            }
            Text("Lista da semana", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                "${list.days} dias · ${list.kcalDay} kcal · ${list.proteinDay}g proteína · ${list.itemCount} itens",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                list.aisles.forEach { aisle ->
                    Text(
                        aisle.section.label.uppercase(),
                        color = VoltLime,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                    )
                    aisle.lines.forEach { line ->
                        val checked = line.id in got
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggle(line.id) })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    line.name,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (checked) TextDecoration.LineThrough else null
                                )
                                Text(
                                    listOfNotNull(line.qty, line.note).joinToString(" · "),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                Text(
                    "Sai dos pratos da semana no cardápio. Carne e grão em peso cru. Trocar prato ou alimento atualiza a lista.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { printShopList(context, list.asPrintHtml()) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Imprimir") }
                Button(
                    onClick = { sendShopWhatsApp(context, list.asShareText()) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("WhatsApp") }
            }
    }
}

@Composable
private fun MacroRemain(text: String, total: Int, eaten: Int, open: Boolean, onTip: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            HelpMark(selected = open, onClick = onTip)
        }
        LinearProgressIndicator(
            progress = { if (total <= 0) 0f else (eaten / total.toFloat()).coerceIn(0f, 1.15f).coerceAtMost(1f) },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(CircleShape),
            color = VoltLime,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    tipId: String,
    openTip: String?,
    onTip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                HelpMark(selected = openTip == tipId, onClick = onTip)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, color = VoltLime)
        }
    }
}

@Composable
private fun HelpMark(selected: Boolean = false, onClick: () -> Unit) {
    Text(
        "?",
        color = VoltLime,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .padding(start = 6.dp)
            .size(20.dp)
            .clip(CircleShape)
            .background(if (selected) VoltLime.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(top = 1.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun DietAdaptCard(
    advice: DietAdapt.Advice?,
    weightKg: Float,
    heightCm: Float,
    waistCm: Float?,
    onLog: (String, String) -> Unit,
    onAck: () -> Unit,
    onSnooze: () -> Unit
) {
    val tenths = kotlin.math.round(weightKg * 10f).toInt()
    val shown = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${kotlin.math.abs(tenths % 10)}"
    val heightLab = heightCm.toInt().coerceAtLeast(1).toString()
    val waistShown = waistCm?.let { cm ->
        val t = kotlin.math.round(cm * 10f).toInt()
        if (t % 10 == 0) "${t / 10}" else "${t / 10},${kotlin.math.abs(t % 10)}"
    }.orEmpty()
    val ask = advice?.kind == DietAdapt.Kind.ASK
    val swapped = advice?.kind == DietAdapt.Kind.SWAPPED
    var editing by remember { mutableStateOf(ask) }
    var draft by remember(shown) { mutableStateOf(shown) }
    var waistDraft by remember(waistShown) { mutableStateOf(waistShown) }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("COMIDA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            if (advice != null && advice.show) {
                Text(advice.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(advice.body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("Do cadastro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Calorias e proteína já usam peso e altura. Cintura entra na semana da balança.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                if (waistShown.isNotBlank()) "$shown kg · $heightLab cm · cintura $waistShown cm"
                else "$shown kg · $heightLab cm",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            if (ask || editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Peso (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
                OutlinedTextField(
                    value = waistDraft,
                    onValueChange = { waistDraft = it },
                    label = { Text("Cintura (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onLog(draft.ifBlank { shown }, waistDraft)
                        editing = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirmar peso e cintura")
                }
            } else if (!swapped) {
                TextButton(onClick = { draft = shown; waistDraft = waistShown; editing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Mudou o peso")
                }
            }
            if (swapped) {
                Button(
                    onClick = onAck,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Entendi")
                }
            } else if (ask) {
                TextButton(onClick = onSnooze, modifier = Modifier.fillMaxWidth()) { Text("Agora não") }
            }
            if (editing && !ask && !swapped) {
                TextButton(onClick = { editing = false; draft = shown; waistDraft = waistShown }, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancelar")
                }
            }
        }
    }
}

@Composable
private fun TipBox(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(10.dp)
    )
}

@Composable
private fun MealCard(
    meal: MealPlan,
    food: String,
    next: Boolean,
    extra: Boolean,
    dietStyle: com.proset.app.domain.model.DietStyle,
    usesWhey: Boolean,
    armed: Boolean,
    onArm: () -> Unit,
    onEat: (String) -> Unit,
    onCyclePlate: () -> Unit,
    onSwapPlate: (String) -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    var swapOpen by remember { mutableStateOf(false) }
    val short = meal.title.substringAfter("·", meal.title).trim()
    val swapped = food !in meal.suggestions
    val plateHits = if (swapped) com.proset.app.domain.nutrition.FoodSwap.detect(food) else emptyList()
    val plateP = if (plateHits.size >= 2) plateHits.sumOf { it.food.macros(it.grams).proteinG } else meal.proteinG
    val plateC = if (plateHits.size >= 2) plateHits.sumOf { it.food.macros(it.grams).carbsG } else meal.carbsG
    val plateF = if (plateHits.size >= 2) plateHits.sumOf { it.food.macros(it.grams).fatG } else meal.fatG
    val plateKcal = if (plateHits.size >= 2) plateP * 4 + plateC * 4 + plateF * 9 else meal.calories
    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (armed || next) VoltLime.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (armed) onEat(food) else onArm()
            }
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (armed) VoltLime else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (armed) {
                    Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            extra -> "EXTRA"
                            next -> "PRÓXIMA"
                            else -> "DEPOIS"
                        },
                        color = VoltLime,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (onDismiss != null) {
                        TextButton(onClick = onDismiss) { Text("✕") }
                    }
                }
                Text(short, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${plateP}g P · ${plateC}g C · ${plateF}g G · ${plateKcal} kcal",
                    color = VoltLime,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(food, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onCyclePlate) {
                        Text("↻ Trocar prato")
                    }
                    if (FoodSwap.detect(food).isNotEmpty()) {
                        TextButton(onClick = { swapOpen = true }) {
                            Text("Não tenho isso")
                        }
                    }
                }
                if (swapOpen) {
                    FoodSwapDialog(
                        suggestion = food,
                        slotKey = meal.title,
                        dietStyle = dietStyle,
                        usesWhey = usesWhey,
                        onPick = { line ->
                            onSwapPlate(line)
                            swapOpen = false
                        },
                        onDismiss = { swapOpen = false }
                    )
                }
                Text(
                    if (armed) "Toque de novo · envia ao Painel e some daqui"
                    else if (extra) "Rascunho. X fecha. Só entra no dia se você marcar."
                    else "Dois toques nesta refeição quando comer.",
                    color = VoltLime,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun sendShopWhatsApp(context: android.content.Context, text: String) {
    val uri = Uri.parse("https://wa.me/?text=" + Uri.encode(text))
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
}

private fun printShopList(context: android.content.Context, html: String) {
    val webView = WebView(context)
    ShopPrintHold.view = webView
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val printer = context.getSystemService(android.content.Context.PRINT_SERVICE) as? PrintManager
                ?: return
            printer.print(
                "Lista ProSet",
                view.createPrintDocumentAdapter("Lista ProSet"),
                PrintAttributes.Builder().build()
            )
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
}

private object ShopPrintHold {
    var view: WebView? = null
}
