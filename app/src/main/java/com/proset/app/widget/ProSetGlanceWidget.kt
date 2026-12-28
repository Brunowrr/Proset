package com.proset.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.LocalContext
import androidx.glance.unit.ColorProvider
import com.proset.app.MainActivity
import com.proset.app.ProSetApplication
import kotlin.math.roundToInt

class ProSetGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetBridge.load(context)
        provideContent {
            WidgetCard(snap)
        }
    }
}

class ProSetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProSetGlanceWidget()
}

class AddWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? ProSetApplication ?: return
        app.container.preferences.addWaterGlass()
        ProSetGlanceWidget().updateAll(context)
    }
}

@Composable
private fun WidgetCard(snap: WidgetSnapshot) {
    val ink = ColorProvider(Color(0xFF070708))
    val lime = ColorProvider(Color(0xFFC8F542))
    val mist = ColorProvider(Color(0xFFF3F4EF))
    val muted = ColorProvider(Color(0xFF8D9288))
    val slate = ColorProvider(Color(0xFF1C2026))
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ink)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity(Intent(LocalContext.current, MainActivity::class.java)))
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("PROSET", style = TextStyle(color = lime, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(lime)
                    .cornerRadius(18.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clickable(actionRunCallback<AddWaterAction>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "+ um copo",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF111111)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        Spacer(GlanceModifier.height(10.dp))
        Text(snap.workoutTitle, style = TextStyle(color = mist, fontSize = 16.sp, fontWeight = FontWeight.Bold))
        Text(
            snap.workoutStatus,
            style = TextStyle(
                color = if (snap.completed) lime else muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(GlanceModifier.height(12.dp))
        Meter("Água", "${snap.waterMl} / ${snap.waterGoalMl} ml", snap.waterPct, lime, muted, slate)
        if (snap.nutritionOn) {
            Spacer(GlanceModifier.height(8.dp))
            Meter(
                "Calorias",
                if (snap.kcalGoal <= 0) "${snap.eatenKcal} kcal" else "${snap.eatenKcal} / ${snap.kcalGoal} kcal",
                snap.kcalPct,
                lime,
                muted,
                slate
            )
        }
    }
}

@Composable
private fun Meter(
    label: String,
    value: String,
    pct: Float,
    lime: ColorProvider,
    muted: ColorProvider,
    slate: ColorProvider
) {
    val filled = (pct * 10).roundToInt().coerceIn(0, 10)
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = TextStyle(color = muted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Text(value, style = TextStyle(color = lime, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.height(5.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            repeat(10) { i ->
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(8.dp)
                        .cornerRadius(4.dp)
                        .background(if (i < filled) lime else slate)
                ) {}
                if (i < 9) Spacer(GlanceModifier.width(3.dp))
            }
        }
    }
}
