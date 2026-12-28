package com.proset.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.proset.app.R
import com.proset.app.ui.theme.VoltLime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun WaterCard(
    ml: Int,
    goalMl: Int,
    glassMl: Int,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = goalMl > 0 && ml >= goalMl
    val filled = if (goalMl <= 0) 0 else ((ml / goalMl.toFloat()).coerceIn(0f, 1f) * 10).roundToInt()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (done) "ÁGUA · FECHADA" else "ÁGUA",
                    color = VoltLime,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    "$ml / $goalMl ml",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(10) { i ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (i < filled) VoltLime else MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
                Text(
                    if (done) "Meta do dia fechada." else "Um copo no widget ou aqui. Meta pelo seu peso.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                "+ $glassMl",
                color = Color(0xFF111111),
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(VoltLime)
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

private data class WaterBurst(val id: Int, val ml: Int)

@Composable
fun WaterAddButton(
    done: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    glassMl: Int = 250
) {
    val scope = rememberCoroutineScope()
    val punch = remember { Animatable(1f) }
    var seq by remember { mutableIntStateOf(0) }
    var bursts by remember { mutableStateOf(listOf<WaterBurst>()) }

    Box(
        modifier
            .zIndex(2f)
            .size(36.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                onAdd()
                val id = seq + 1
                seq = id
                bursts = bursts + WaterBurst(id, glassMl)
                scope.launch {
                    punch.snapTo(1f)
                    punch.animateTo(1.22f, tween(90))
                    punch.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = punch.value
                    scaleY = punch.value
                }
                .clip(CircleShape)
                .background(if (done) VoltLime else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bottle),
                contentDescription = "Somar um copo de água",
                tint = if (done) Color(0xFF111111) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        bursts.forEach { burst ->
            key(burst.id) {
                WaterSipRing()
                WaterSipPop(
                    ml = burst.ml,
                    onFinished = { bursts = bursts.filter { it.id != burst.id } }
                )
            }
        }
    }
}

@Composable
private fun WaterSipRing() {
    val scale = remember { Animatable(0.72f) }
    val alpha = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1.55f, tween(400, easing = FastOutSlowInEasing)) }
        alpha.animateTo(0f, tween(400, easing = FastOutSlowInEasing))
    }
    Box(
        Modifier
            .requiredSize(48.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
            .border(2.dp, VoltLime, CircleShape)
    )
}

@Composable
private fun WaterSipPop(ml: Int, onFinished: () -> Unit) {
    val y = remember { Animatable(-10f) }
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { a.animateTo(1f, tween(90)) }
        launch { y.animateTo(-36f, tween(720, easing = FastOutSlowInEasing)) }
        delay(180)
        a.animateTo(0f, tween(540, easing = FastOutSlowInEasing))
        onFinished()
    }
    Text(
        "+$ml ml",
        color = VoltLime,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 11.sp,
        maxLines = 1,
        modifier = Modifier
            .wrapContentWidth(unbounded = true)
            .offset(y = y.value.dp)
            .graphicsLayer { alpha = a.value }
    )
}
