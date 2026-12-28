package com.proset.app.ui.nutrition

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import com.proset.app.domain.model.DietStyle
import com.proset.app.domain.nutrition.FoodSwap
import com.proset.app.domain.nutrition.SwapChoice
import com.proset.app.domain.nutrition.SwapFocus
import com.proset.app.ui.theme.VoltLime

@Composable
fun FoodSwapDialog(
    suggestion: String,
    slotKey: String? = null,
    dietStyle: DietStyle = DietStyle.OMNIVORE,
    usesWhey: Boolean = false,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val detected = FoodSwap.detect(suggestion)
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SUBSTITUIR", color = VoltLime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕") }
                }
                Text(
                    "Só alimentos deste horário da dieta. Mesmas gramas de proteína (ou de carbo).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                if (detected.isEmpty()) {
                    Text(
                        "Neste prato eu não achei uma porção em gramas para converter. Troca a ideia de refeição no card.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    detected.forEach { item ->
                        val choices = FoodSwap.swaps(item, slotKey, dietStyle = dietStyle, usesWhey = usesWhey)
                        if (choices.isEmpty()) return@forEach
                        Text(FoodSwap.headline(item), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (item.focus == SwapFocus.PROTEIN) "Proteína" else "Carboidrato",
                            color = VoltLime,
                            style = MaterialTheme.typography.labelLarge
                        )
                        choices.forEach { choice ->
                            SwapRow(choice) {
                                onPick(FoodSwap.apply(suggestion, item, choice))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwapRow(choice: SwapChoice, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(choice.portion.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
            Text(
                "${choice.proteinG}g P · ${choice.carbsG}g C · ${choice.fatG}g G · ${choice.kcal} kcal",
                color = VoltLime,
                style = MaterialTheme.typography.labelLarge
            )
            Text(choice.note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}
