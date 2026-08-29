package com.tinnovations.vault.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

/**
 * Decorative vault graphic — body, inset panel, four bolts, a status light, and
 * a rotating combination dial with tick marks + pointer. Floats gently when
 * idle and shakes when the alarm trips. 1:1 with iOS `VaultIcon`.
 */
@Composable
fun VaultIcon(
    size: Dp = 72.dp,
    opening: Boolean = false,
    alarm: Boolean = false,
) {
    val idle = !opening && !alarm
    val transition = rememberInfiniteTransition(label = "vault")

    val dialAnim by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "dial",
    )
    val floatAnim by transition.animateFloat(
        initialValue = 0f, targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float",
    )
    val shakeAnim by transition.animateFloat(
        initialValue = -5f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(100, easing = LinearEasing), RepeatMode.Reverse),
        label = "shake",
    )
    val dialAngle = if (idle) dialAnim else 0f
    val floatY = if (idle) floatAnim else 0f
    val shakeX = if (alarm) shakeAnim else 0f

    val bodyGrad = Brush.verticalGradient(listOf(Color(0xFFF5ECD6), Color(0xFFCDC3A8)))
    val statusColor = when {
        opening -> VaultColors.Green
        alarm -> VaultColors.Red
        else -> VaultColors.TextSoft
    }

    Box(
        modifier = Modifier.size(size).offset(x = shakeX.dp, y = floatY.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Body
        Box(
            Modifier
                .neuRaisedShadow(cornerRadius = size * 0.14f, elevation = size * 0.08f)
                .size(width = size * 0.84f, height = size * 0.80f)
                .clip(RoundedCornerShape(size * 0.14f))
                .background(bodyGrad),
        )
        // Inner recessed panel
        Box(
            Modifier
                .size(width = size * 0.64f, height = size * 0.62f)
                .neumorphic(NeuStyle.Recessed, cornerRadius = size * 0.10f, elevation = size * 0.04f),
        )
        // Bolts
        val boltOffset = size * 0.34f
        listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (sx, sy) ->
            Box(
                Modifier
                    .offset(x = boltOffset * sx, y = boltOffset * sy)
                    .size(size * 0.07f)
                    .clip(CircleShape)
                    .background(VaultColors.Bg)
                    .border(0.8.dp, VaultColors.BgDark, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(size * 0.02f).clip(CircleShape).background(VaultColors.TextMuted.copy(alpha = 0.6f)))
            }
        }
        // Status indicator
        Box(
            Modifier
                .offset(x = size * 0.28f, y = -size * 0.32f)
                .size(size * 0.05f)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = if (opening || alarm) 1f else 0.5f)),
        )
        // Dial
        Box(
            modifier = Modifier.offset(y = size * 0.05f).size(size * 0.40f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .neuRaisedShadow(cornerRadius = size * 0.40f, elevation = size * 0.03f)
                    .size(size * 0.40f)
                    .clip(CircleShape)
                    .background(Brushes.gold()),
            )
            Canvas(Modifier.size(size * 0.40f)) {
                val w = this.size.width
                val cx = w / 2f
                val cy = w / 2f
                val ink = VaultColors.AccentInk
                // Tick marks (every 6th longer).
                for (i in 0 until 24) {
                    rotate(degrees = i * 15f, pivot = Offset(cx, cy)) {
                        val len = if (i % 6 == 0) w * 0.15f else w * 0.075f
                        val tickR = w * 0.45f
                        drawLine(
                            color = ink.copy(alpha = 0.7f),
                            start = Offset(cx, cy - tickR + len),
                            end = Offset(cx, cy - tickR),
                            strokeWidth = w * 0.015f,
                        )
                    }
                }
                // Pointer
                rotate(degrees = dialAngle, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = ink,
                        start = Offset(cx, cy - w * 0.15f - w * 0.16f),
                        end = Offset(cx, cy - w * 0.15f + w * 0.16f),
                        strokeWidth = w * 0.05f,
                    )
                }
                // Center caps
                drawCircle(color = ink, radius = w * 0.075f, center = Offset(cx, cy))
                drawCircle(color = VaultColors.Accent, radius = w * 0.0375f, center = Offset(cx, cy))
            }
        }
    }
}
