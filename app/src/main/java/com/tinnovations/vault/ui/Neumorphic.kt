package com.tinnovations.vault.ui

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tinnovations.vault.ui.theme.VaultColors

/**
 * Neumorphism — every "card" in Vault is the same colour as its parent and is
 * defined by two soft shadows. A fixed top-left light source means:
 *
 *  • Raised: a dark shadow falls outside the shape on the bottom-right, and a
 *    light highlight outside on the top-left.
 *  • Recessed: the surface is pushed in, so the top-left inner edge sits in
 *    shadow (dark) and the bottom-right inner edge catches light. These inset
 *    shadows are drawn *on top of* the fill (clipped inside the shape) — the
 *    earlier version drew them behind the fill, which hid them.
 *
 * Mirrors the look of iOS `NeuOut` / `NeuRecessed`.
 */
enum class NeuStyle { Raised, Recessed }

/**
 * Raised drop shadows only (no fill/clip) — layer this *under* a gradient
 * background so gold/green tiles still cast the neumorphic shadow, the way
 * iOS composes a `goldGradient` fill with `.neuOut(...)`.
 */
fun Modifier.neuRaisedShadow(
    cornerRadius: Dp = 14.dp,
    elevation: Dp = 5.dp,
): Modifier = this.drawBehind {
    val r = cornerRadius.toPx()
    val e = elevation.toPx()
    val blur = e * 1.6f
    drawDropShadow(VaultColors.BgDark, e, e, blur, r)
    drawDropShadow(VaultColors.BgLight, -e * 0.9f, -e * 0.9f, blur, r)
}

fun Modifier.neumorphic(
    style: NeuStyle,
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 5.dp,
    background: Color = VaultColors.Bg,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return when (style) {
        NeuStyle.Raised -> this
            .drawBehind {
                val r = cornerRadius.toPx()
                val e = elevation.toPx()
                val blur = e * 1.6f
                drawDropShadow(VaultColors.BgDark, e, e, blur, r)
                drawDropShadow(VaultColors.BgLight, -e * 0.9f, -e * 0.9f, blur, r)
            }
            .clip(shape)
            .background(background, shape)

        NeuStyle.Recessed -> this
            .drawBehind {
                val r = cornerRadius.toPx()
                val e = elevation.toPx()
                val blur = e * 1.4f
                // Fill first (rounded so corners stay clean)…
                drawRoundRect(color = background, cornerRadius = CornerRadius(r, r))
                // …then the inset glows, each self-clipped to the rounded shape.
                drawInsetEdge(VaultColors.BgDark, -e, -e, blur, r)   // dark: top-left
                drawInsetEdge(VaultColors.BgLight, e, e, blur, r)    // light: bottom-right
            }
            .clip(shape)
    }
}

private fun DrawScope.drawDropShadow(
    color: Color,
    dx: Float,
    dy: Float,
    blur: Float,
    cornerPx: Float,
) {
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            this.color = color.toArgb()
            maskFilter = if (blur > 0f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
        }
        save()
        translate(dx, dy)
        drawRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, paint)
        restore()
    }
}

private fun DrawScope.drawInsetEdge(
    color: Color,
    dx: Float,
    dy: Float,
    blur: Float,
    cornerPx: Float,
) {
    drawContext.canvas.nativeCanvas.apply {
        save()
        // Clip to the rounded shape so the glow falls only inside it.
        val path = android.graphics.Path().apply {
            addRoundRect(
                0f, 0f, size.width, size.height,
                cornerPx, cornerPx,
                android.graphics.Path.Direction.CW,
            )
        }
        clipPath(path)
        val paint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = blur * 2f
            this.color = color.toArgb()
            maskFilter = if (blur > 0f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
        }
        val expand = paint.strokeWidth / 2f
        translate(dx, dy)
        drawRoundRect(
            -expand, -expand,
            size.width + expand, size.height + expand,
            cornerPx, cornerPx,
            paint,
        )
        restore()
    }
}
