package com.proset.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proset.app.domain.load.PlateMath
import com.proset.app.domain.load.PlatePlan
import com.proset.app.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun PlateIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xFF141910))
            .border(1.dp, VoltLime.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(VoltLime)
                .border(4.dp, Color(0xFF111111), CircleShape)
        )
    }
}

@Composable
fun PlateCalculatorDialog(
    totalKg: Float,
    defaultBarKg: Float,
    onDismiss: () -> Unit
) {
    var bar by remember(defaultBarKg) { mutableFloatStateOf(if (defaultBarKg >= 17f) 20f else 15f) }
    val plan = remember(totalKg, bar) { PlateMath.solve(totalKg, bar) }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101214))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ANILHAS", color = VoltLime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕") }
                }
                Text(
                    if (totalKg > 0f) "${fmtLoad(totalKg)} kg na barra" else "Digite a carga primeiro",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = bar == 20f, onClick = { bar = 20f }, label = { Text("Barra 20 kg") })
                    FilterChip(selected = bar == 15f, onClick = { bar = 15f }, label = { Text("Barra 15 kg") })
                }
                BarVisual(plan)
                Text(plan.line().ifBlank { plan.message }, style = MaterialTheme.typography.bodyMedium)
                if (plan.plates.isNotEmpty()) {
                    plan.plates.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(plateTint(p.kg))
                            )
                            Text(
                                "${p.eachSide}× ${fmtLoad(p.kg)} kg  ·  cada lado",
                                modifier = Modifier.padding(start = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    "Colar e presilha não entram na conta.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun BarVisual(plan: PlatePlan) {
    val left = plan.plates.flatMap { p -> List(p.eachSide) { p.kg } }
    Row(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0B0C0E))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        PlateStack(left.reversed())
        Box(
            Modifier
                .width(72.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF9E9E9E)),
            contentAlignment = Alignment.Center
        ) {}
        Box(
            Modifier
                .width(36.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFBDBDBD)),
            contentAlignment = Alignment.Center
        ) {
            Text("${plan.barKg.roundToInt()}", color = Color(0xFF111111), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier
                .width(72.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF9E9E9E))
        )
        PlateStack(left)
    }
}

@Composable
private fun PlateStack(plates: List<Float>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        plates.forEach { kg ->
            val h = when {
                kg >= 20f -> 56.dp
                kg >= 10f -> 48.dp
                kg >= 5f -> 40.dp
                kg >= 2.5f -> 32.dp
                else -> 24.dp
            }
            Box(
                Modifier
                    .padding(horizontal = 1.dp)
                    .width(if (kg >= 10f) 10.dp else 7.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(plateTint(kg))
            )
        }
    }
}

private fun plateTint(kg: Float): Color = when {
    kg >= 25f -> Color(0xFFE53935)
    kg >= 20f -> Color(0xFF1E88E5)
    kg >= 15f -> Color(0xFFFDD835)
    kg >= 10f -> Color(0xFF43A047)
    kg >= 5f -> Color(0xFFF5F5F5)
    kg >= 2.5f -> Color(0xFF37474F)
    else -> Color(0xFF90A4AE)
}

private fun fmtLoad(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString()
    else "%.2f".format(java.util.Locale.US, value).trimEnd('0').trimEnd('.')
