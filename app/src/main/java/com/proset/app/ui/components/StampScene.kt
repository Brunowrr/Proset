package com.proset.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proset.app.ui.theme.VoltLime
import kotlinx.coroutines.launch

@Composable
fun StampScene(title: String, sub: String) {
    val wash = remember { Animatable(0.38f) }
    val ring = remember { Animatable(0.35f) }
    val ringAlpha = remember { Animatable(0.85f) }
    val markScale = remember { Animatable(1.7f) }
    val markRot = remember { Animatable(-14f) }
    val copyY = remember { Animatable(48f) }
    val copyA = remember { Animatable(0f) }
    LaunchedEffect(title) {
        wash.animateTo(0f, tween(550))
    }
    LaunchedEffect(title) {
        ring.animateTo(1.85f, tween(900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(title) {
        ringAlpha.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(title) {
        launch { markScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f)) }
        launch { markRot.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 480f)) }
    }
    LaunchedEffect(title) {
        launch { copyY.animateTo(0f, tween(480, delayMillis = 160, easing = FastOutSlowInEasing)) }
        launch { copyA.animateTo(1f, tween(480, delayMillis = 160, easing = FastOutSlowInEasing)) }
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(VoltLime.copy(alpha = wash.value)))
        Box(
            Modifier
                .size(168.dp)
                .scale(ring.value)
                .border(3.dp, VoltLime.copy(alpha = ringAlpha.value), CircleShape)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(108.dp)
                    .graphicsLayer {
                        scaleX = markScale.value
                        scaleY = markScale.value
                        rotationZ = markRot.value
                    }
                    .clip(CircleShape)
                    .background(VoltLime),
                contentAlignment = Alignment.Center
            ) {
                Text("✓", color = Color(0xFF111111), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(top = 22.dp)
                    .graphicsLayer {
                        translationY = copyY.value
                        alpha = copyA.value
                    }
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(sub, color = VoltLime, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
