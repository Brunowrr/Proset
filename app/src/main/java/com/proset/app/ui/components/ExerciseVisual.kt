package com.proset.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.aspectRatio
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.proset.app.domain.model.ExerciseDemo
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.ui.theme.ArmsTint
import com.proset.app.ui.theme.BackTint
import com.proset.app.ui.theme.ChestTint
import com.proset.app.ui.theme.CoreTint
import com.proset.app.ui.theme.LegsTint
import com.proset.app.ui.theme.RestBlue
import com.proset.app.ui.theme.ShouldersTint
import com.proset.app.ui.theme.VoltLime

@Composable
fun ExerciseDemoPlayer(
    muscleGroup: MuscleGroup,
    exerciseName: String,
    formCues: List<String> = emptyList(),
    demo: ExerciseDemo? = null,
    stillUri: String? = null,
    modifier: Modifier = Modifier
) {
    var open by remember(exerciseName) { mutableStateOf(false) }
    var playing by remember(exerciseName) { mutableStateOf(false) }
    val photo = stillUri?.takeIf { it.isNotBlank() } ?: demo?.thumbnailUrl
    val context = LocalContext.current
    Row(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF141910))
            .clickable { open = true; playing = false }
            .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(VoltLime),
            contentAlignment = Alignment.Center
        ) {
            Text("?", color = Color(0xFF111111), style = MaterialTheme.typography.titleMedium)
        }
        Text("Como fazer", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 10.dp))
    }
    if (open) {
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.86f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 18.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("COMO FAZER", color = VoltLime, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { open = false; playing = false }) { Text("✕") }
                    }
                    Text(exerciseName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
                    if (formCues.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text("Pontos", color = VoltLime, style = MaterialTheme.typography.labelMedium)
                                formCues.take(3).forEach { cue ->
                                    Text("• $cue", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
                                }
                            }
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0B0C0E))
                            .clickable(enabled = !playing && demo != null) { playing = true }
                    ) {
                        if (playing && demo != null) {
                            DemoClip(demo)
                        } else {
                            DemoStill(exerciseName, photo)
                            Box(
                                Modifier
                                    .align(Alignment.Center)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(VoltLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("▶", color = Color(0xFF111111), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    if (demo != null) {
                        TextButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(demo.watchUrl)))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Abrir no YouTube", color = VoltLime)
                        }
                    }
                    Text(
                        if (playing) "Fecha no X e volta à série."
                        else "Toque no ▶ para o clipe.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DemoClip(demo: ExerciseDemo) {
    val src = demo.embedUrl() + "&autoplay=1&mute=1"
    val html = """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
        <meta name="referrer" content="strict-origin-when-cross-origin">
        <style>html,body{margin:0;height:100%;background:#000;overflow:hidden}iframe{border:0;width:100%;height:100%;position:absolute;inset:0}</style>
        </head><body>
        <iframe src="$src" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen" allowfullscreen referrerpolicy="strict-origin-when-cross-origin"></iframe>
        </body></html>
    """.trimIndent()
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.userAgentString = settings.userAgentString.replace("; wv", "")
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                loadDataWithBaseURL(
                    "https://www.youtube-nocookie.com",
                    html,
                    "text/html",
                    "utf-8",
                    null
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun DemoStill(
    exerciseName: String,
    stillUri: String?
) {
    YoutubePhoto(stillUri, exerciseName)
}

@Composable
private fun YoutubePhoto(uri: String?, contentDescription: String?, modifier: Modifier = Modifier.fillMaxSize()) {
    val context = LocalContext.current
    var src by remember(uri) { mutableStateOf(uri) }
    if (src.isNullOrBlank()) {
        PhotoFrame(modifier)
        return
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(src)
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = { PhotoFrame(Modifier.fillMaxSize()) },
        error = {
            val retried = src.orEmpty().contains("mqdefault")
            val next = src?.replace("hqdefault", "mqdefault")
            if (!retried && next != null && next != src) {
                LaunchedEffect(next) { src = next }
            }
            PhotoFrame(Modifier.fillMaxSize())
        },
        fallback = { PhotoFrame(Modifier.fillMaxSize()) }
    )
}

@Composable
private fun PhotoFrame(modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xFF0B0C0E)))
}

@Composable
private fun LoopingFilm(
    muscleGroup: MuscleGroup,
    tint: Color
) {
    val pulse = rememberInfiniteTransition(label = "demo-film")
    val dip by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dip"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF101214)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().offset(y = dip.dp),
            contentAlignment = Alignment.Center
        ) {
            MusclePlaceholder(muscleGroup, tint, Modifier.size(64.dp))
        }
    }
}

@Composable
fun ExerciseVisual(
    gifUri: String,
    muscleGroup: MuscleGroup,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    thumbnailUrl: String? = null
) {
    val photo = thumbnailUrl ?: gifUri.takeIf { it.startsWith("file:///android_asset/") }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B0C0E)),
        contentAlignment = Alignment.Center
    ) {
        YoutubePhoto(photo, contentDescription)
    }
}

@Composable
private fun MusclePlaceholder(group: MuscleGroup, tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = when (group) {
            MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS -> Icons.Rounded.FitnessCenter
            MuscleGroup.BACK, MuscleGroup.BICEPS -> Icons.Outlined.AccessibilityNew
            MuscleGroup.LEGS, MuscleGroup.CALVES -> Icons.Outlined.FitnessCenter
            MuscleGroup.CORE -> Icons.Outlined.SelfImprovement
            MuscleGroup.CARDIO -> Icons.Outlined.DirectionsRun
        },
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

fun MuscleGroup.tint(): Color = when (this) {
    MuscleGroup.CHEST -> ChestTint
    MuscleGroup.BACK -> BackTint
    MuscleGroup.LEGS, MuscleGroup.CALVES -> LegsTint
    MuscleGroup.SHOULDERS -> ShouldersTint
    MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> ArmsTint
    MuscleGroup.CORE -> CoreTint
    MuscleGroup.CARDIO -> RestBlue
}
