package com.proset.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.NotInterested
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.model.CardioPreference
import com.proset.app.ui.theme.Ink
import com.proset.app.ui.theme.VoltLime

fun cardioIcon(style: CardioPlanner.Style): ImageVector = when (style) {
    CardioPlanner.Style.TREADMILL -> Icons.Outlined.TrendingUp
    CardioPlanner.Style.BIKE -> Icons.Outlined.DirectionsBike
    CardioPlanner.Style.WALK -> Icons.Outlined.DirectionsWalk
}

fun cardioIcon(pref: CardioPreference): ImageVector = when (pref) {
    CardioPreference.TREADMILL -> Icons.Outlined.TrendingUp
    CardioPreference.BIKE -> Icons.Outlined.DirectionsBike
    CardioPreference.OUTDOOR -> Icons.Outlined.DirectionsWalk
    CardioPreference.OFF -> Icons.Outlined.NotInterested
}

@Composable
fun LimeGlyph(
    icon: ImageVector,
    contentDescription: String,
    small: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .size(if (small) 32.dp else 44.dp)
            .clip(RoundedCornerShape(if (small) 10.dp else 14.dp))
            .background(VoltLime),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Ink,
            modifier = Modifier.size(if (small) 18.dp else 22.dp)
        )
    }
}

fun sessionIcon(title: String, letter: Char = 'A'): ImageVector {
    val t = title.lowercase()
    return when {
        "lower" in t || "legs" in t || "perna" in t -> Icons.Outlined.AccessibilityNew
        "pull" in t || "costas" in t -> Icons.Outlined.SwapVert
        "full" in t -> Icons.Outlined.AccessibilityNew
        else -> Icons.Outlined.FitnessCenter
    }
}

@Composable
fun CardioGlyph(
    style: CardioPlanner.Style,
    on: Boolean = true,
    small: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (on) {
        LimeGlyph(cardioIcon(style), style.label, small, modifier)
        return
    }
    Box(
        modifier
            .size(if (small) 32.dp else 44.dp)
            .clip(RoundedCornerShape(if (small) 10.dp else 14.dp))
            .background(androidx.compose.ui.graphics.Color(0xFF141910)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = cardioIcon(style),
            contentDescription = style.label,
            tint = VoltLime,
            modifier = Modifier.size(if (small) 18.dp else 22.dp)
        )
    }
}

@Composable
fun CardioTile(
    style: CardioPlanner.Style,
    reps: String,
    note: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VoltLime.copy(alpha = 0.10f))
            .border(1.dp, VoltLime.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CardioGlyph(style)
        Column(Modifier.weight(1f)) {
            Text("AERÓBICO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Text(style.label, style = MaterialTheme.typography.titleLarge)
            Text(reps, color = VoltLime, style = MaterialTheme.typography.titleSmall)
            if (note.isNotBlank()) {
                Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
