package com.pouya.povia.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pouya.povia.ui.theme.PoviaColors

/** POVIA's own logo: glowing orb, rotating ring and a bold P. Faster rotation while active. */
@Composable
fun PoviaLogo(modifier: Modifier = Modifier, size: Dp = 190.dp, active: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "logo")
    val rotation by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(if (active) 2600 else 14000, easing = LinearEasing)),
        label = "rotation"
    )
    val pulse by transition.animateFloat(
        0.94f, 1.05f,
        infiniteRepeatable(
            tween(if (active) 900 else 2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val c = center
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(PoviaColors.Mint.copy(alpha = 0.38f), Color.Transparent),
                    center = c, radius = r
                ),
                radius = r * pulse, center = c
            )
            rotate(rotation, pivot = c) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            PoviaColors.Mint, Color.Transparent, PoviaColors.MintDeep,
                            Color.Transparent, PoviaColors.Mint
                        ),
                        center = c
                    ),
                    radius = r * 0.78f, center = c,
                    style = Stroke(width = r * 0.05f, cap = StrokeCap.Round)
                )
            }
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF17614A), Color(0xFF07201A)),
                    startY = c.y - r * 0.66f, endY = c.y + r * 0.66f
                ),
                radius = r * 0.66f, center = c
            )
            drawCircle(
                color = PoviaColors.Mint.copy(alpha = 0.55f),
                radius = r * 0.66f, center = c, style = Stroke(width = r * 0.015f)
            )
        }
        Text(
            "P",
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.Black,
            color = PoviaColors.Mint
        )
    }
}
