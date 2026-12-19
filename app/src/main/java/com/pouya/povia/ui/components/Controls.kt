package com.pouya.povia.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pouya.povia.data.AssistantState
import com.pouya.povia.ui.theme.PoviaColors

@Composable
fun PoviaCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = PoviaColors.Surface,
        border = BorderStroke(1.dp, PoviaColors.Mint.copy(alpha = 0.12f))
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        color = PoviaColors.Mint,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
fun StatusPill(state: AssistantState) {
    val (label, color) = when (state) {
        AssistantState.READY -> "آماده" to PoviaColors.Mint
        AssistantState.LISTENING -> "در حال شنیدن…" to PoviaColors.Warn
        AssistantState.PROCESSING -> "در حال پردازش…" to PoviaColors.MintDeep
        AssistantState.EXECUTING -> "در حال اجرا…" to PoviaColors.MintDeep
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(label, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun MicButton(state: AssistantState, onClick: () -> Unit) {
    val listening = state == AssistantState.LISTENING
    val transition = rememberInfiniteTransition(label = "mic")
    val pulse by transition.animateFloat(
        1f, if (listening) 1.35f else 1f,
        infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(92.dp)
                .scale(pulse)
                .background(PoviaColors.Mint.copy(alpha = 0.18f), CircleShape)
        )
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        if (listening) listOf(PoviaColors.Warn, Color0) else listOf(PoviaColors.Mint, PoviaColors.MintDeep)
                    )
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (listening) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = "میکروفون",
                tint = PoviaColors.Bg,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

private val Color0 = androidx.compose.ui.graphics.Color(0xFFE08A2E)

@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = PoviaColors.Text, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, color = PoviaColors.TextDim, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PoviaColors.Bg,
                checkedTrackColor = PoviaColors.Mint,
                uncheckedThumbColor = PoviaColors.TextDim,
                uncheckedTrackColor = PoviaColors.SurfaceHigh
            )
        )
    }
}
