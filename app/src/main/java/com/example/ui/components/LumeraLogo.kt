package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CosmicBlue
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicViolet

@Composable
fun LumeraLogo(
    size: Dp = 44.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "lumera_logo")
    val pulse by if (animated) {
        transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_pulse"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.95f) }
    }

    val orbitAngle by if (animated) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_angle"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(28f) }
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) * 0.44f

        // Soft diffused cosmic halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CosmicViolet.copy(alpha = 0.38f * pulse),
                    CosmicBlue.copy(alpha = 0.18f * pulse),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius * 1.45f * pulse
            ),
            radius = radius * 1.45f * pulse,
            center = Offset(cx, cy)
        )

        // Outer orbital ring with blue -> violet -> champagne gold sweep
        rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(CosmicBlue, CosmicViolet, CosmicGold, CosmicBlue),
                    center = Offset(cx, cy)
                ),
                radius = radius * 0.92f,
                center = Offset(cx, cy),
                style = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
            )
            // Tiny glowing orbital star bead
            drawCircle(
                color = CosmicGold,
                radius = w * 0.055f,
                center = Offset(cx + radius * 0.92f, cy)
            )
        }

        // Inner sleek four-point geometric star prism
        val starOuter = radius * 0.72f
        val starInner = radius * 0.22f
        val path = Path().apply {
            moveTo(cx, cy - starOuter)
            quadraticTo(cx + starInner * 0.3f, cy - starInner * 0.3f, cx + starOuter, cy)
            quadraticTo(cx + starInner * 0.3f, cy + starInner * 0.3f, cx, cy + starOuter)
            quadraticTo(cx - starInner * 0.3f, cy + starInner * 0.3f, cx - starOuter, cy)
            quadraticTo(cx - starInner * 0.3f, cy - starInner * 0.3f, cx, cy - starOuter)
            close()
        }

        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(CosmicGold, CosmicViolet, CosmicBlue),
                start = Offset(cx - starOuter, cy - starOuter),
                end = Offset(cx + starOuter, cy + starOuter)
            )
        )

        // Bright specular center core
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = w * 0.065f,
            center = Offset(cx, cy)
        )
    }
}
