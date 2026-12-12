/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * NABEAT 1.3.0 theme system: four selectable looks plus the original Material light/dark.
 *  - Clay Terang  : 3D claymorphism, soft lavender/periwinkle/peach, no dominant white.
 *  - Clay Gelap   : 3D claymorphism on deep plum/indigo, pastel accent.
 *  - Clay Pastel Imut : colourful girly pastel (pink, lilac, mint, baby blue, butter), rounder.
 *  - Neon Elegan  : dark graphite neumorphism with a neon accent (Biru / Oranye / Merah).
 *
 * Screens read colours from MaterialTheme / [LocalNabeatStyle]; the 3D look comes from
 * [Modifier.clay] (raised / pressed dual soft shadows + inner light gradient) and [Modifier.neonGlow].
 */

package com.sonara.music.ui.theme

import android.graphics.Paint
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class NabeatThemeId(val key: String) {
    MATERIAL("material"),
    CLAY_LIGHT("clay_light"),
    CLAY_DARK("clay_dark"),
    CLAY_PASTEL("clay_pastel"),
    NEON("neon"),
    ;

    companion object {
        val Default = CLAY_LIGHT
        fun fromKey(key: String?): NabeatThemeId = entries.firstOrNull { it.key == key } ?: Default
    }
}

enum class NeonAccent(val key: String, val color: Color) {
    BLUE("blue", Color(0xFF00D1FF)),
    ORANGE("orange", Color(0xFFFF8A00)),
    RED("red", Color(0xFFFF2D55)),
    ;

    companion object {
        fun fromKey(key: String?): NeonAccent = entries.firstOrNull { it.key == key } ?: BLUE
    }
}

/**
 * Everything a screen needs to draw the active NABEAT look. For [NabeatThemeId.MATERIAL]
 * [depth] is false and the modifiers below become plain backgrounds.
 */
data class NabeatStyle(
    val id: NabeatThemeId,
    val isDark: Boolean,
    /** Draw 3D clay/neu shadows. */
    val depth: Boolean,
    /** Neumorphism (Neon Elegan): flatter body, crisper dual shadows, neon glow on accents. */
    val neu: Boolean,
    val shadowLight: Color,
    val shadowDark: Color,
    /** Neon glow colour, transparent when the theme has none. */
    val glow: Color,
    /** Play button / big accent fill (2 stops; same colour twice = solid). */
    val accentGradient: List<Color>,
    val onAccentGradient: Color,
    /** Per-element pill colours (Pastel Imut varies them per nav item / chip). */
    val pillColors: List<Color>,
    val onPill: Color,
    /** Multiplier for corner radii (Pastel Imut is rounder). */
    val cornerScale: Float,
    val regaColors: RegaColors,
    val colorScheme: ColorScheme,
) {
    val hasGlow: Boolean get() = glow.alpha > 0f
    fun pill(index: Int): Color = pillColors[Math.floorMod(index, pillColors.size)]
    val accentBrush: Brush get() = Brush.linearGradient(accentGradient)
}

object NabeatStyles {
    /** Material light/dark: no depth. Colours come from SonaraTheme's Cinematic schemes. */
    val Material = NabeatStyle(
        id = NabeatThemeId.MATERIAL,
        isDark = false,
        depth = false,
        neu = false,
        shadowLight = Color.Transparent,
        shadowDark = Color.Transparent,
        glow = Color.Transparent,
        accentGradient = listOf(RegaLightColors.primaryAccent, RegaLightColors.primaryAccent),
        onAccentGradient = RegaLightColors.onAccent,
        pillColors = listOf(Color(0xFFE7E9FB)),
        onPill = Color(0xFF1F2470),
        cornerScale = 1f,
        regaColors = RegaLightColors,
        colorScheme = CinematicLightColorScheme,
    )

    fun resolve(id: NabeatThemeId, accent: NeonAccent): NabeatStyle? = when (id) {
        NabeatThemeId.MATERIAL -> null
        NabeatThemeId.CLAY_LIGHT -> NabeatPalettes.ClayLight
        NabeatThemeId.CLAY_DARK -> NabeatPalettes.ClayDark
        NabeatThemeId.CLAY_PASTEL -> NabeatPalettes.ClayPastel
        NabeatThemeId.NEON -> when (accent) {
            NeonAccent.BLUE -> NabeatPalettes.NeonBlue
            NeonAccent.ORANGE -> NabeatPalettes.NeonOrange
            NeonAccent.RED -> NabeatPalettes.NeonRed
        }
    }
}

val LocalNabeatStyle = staticCompositionLocalOf { NabeatStyles.Material }

object NabeatStyleTokens {
    @Composable
    @ReadOnlyComposable
    fun current(): NabeatStyle = LocalNabeatStyle.current

    /** Rounded shape scaled by the theme's corner multiplier. */
    @Composable
    @ReadOnlyComposable
    fun rounded(radius: Dp): RoundedCornerShape = RoundedCornerShape(radius * LocalNabeatStyle.current.cornerScale)
}

/**
 * Claymorphism / neumorphism surface.
 *
 * Raised: soft dark shadow bottom-right + light highlight top-left, then the body [color],
 * then an inner top-left→bottom-right light gradient that gives the puffy clay feel.
 * Pressed: no outer shadow, body slightly darker with inverted inner gradient (debossed).
 * With a non-depth theme (Material) this is just a background in [shape].
 *
 * Shadows use Paint.setShadowLayer, hardware accelerated on API 28+; on API 26/27 they are
 * silently skipped (flat surface). Use on cards, buttons, bars, sheets — not on every row of
 * a long list.
 */
fun Modifier.clay(
    shape: Shape,
    color: Color? = null,
    elevation: Dp = 6.dp,
    pressed: Boolean = false,
    glow: Boolean = false,
    brush: Brush? = null,
): Modifier = composed {
    val ns = LocalNabeatStyle.current
    val fill = color ?: ns.regaColors.surfaceContainerHigh
    drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        if (!ns.depth) {
            if (brush != null) drawPath(path, brush) else drawPath(path, fill)
            return@drawBehind
        }
        val e = elevation.toPx()
        val bodyColor = if (pressed) lerpColor(fill, ns.shadowDark.copy(alpha = 1f), 0.08f) else fill
        if (!pressed && e > 0f) {
            drawIntoCanvas { canvas ->
                val native = path.asAndroidPath()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = bodyColor.toArgb()
                    this.style = Paint.Style.FILL
                }
                if (glow && ns.hasGlow) {
                    paint.setShadowLayer(e * 2.2f, 0f, 0f, ns.glow.toArgb())
                    canvas.nativeCanvas.drawPath(native, paint)
                }
                val blur = if (ns.neu) e * 1.6f else e * 2.0f
                val off = if (ns.neu) e * 0.9f else e * 0.75f
                paint.setShadowLayer(blur, off, off, ns.shadowDark.toArgb())
                canvas.nativeCanvas.drawPath(native, paint)
                paint.setShadowLayer(blur, -off, -off, ns.shadowLight.toArgb())
                canvas.nativeCanvas.drawPath(native, paint)
                paint.clearShadowLayer()
            }
        }
        if (brush != null) drawPath(path, brush) else drawPath(path, bodyColor)
        // Inner light: puffy (raised) or debossed (pressed).
        val hi = ns.shadowLight.copy(alpha = if (ns.neu) 0.10f else if (ns.isDark) 0.16f else 0.55f)
        val lo = ns.shadowDark.copy(alpha = if (ns.isDark) 0.35f else 0.22f)
        val inner = if (pressed) {
            Brush.linearGradient(listOf(lo, Color.Transparent, hi), start = Offset.Zero, end = Offset(size.width, size.height))
        } else {
            Brush.linearGradient(listOf(hi, Color.Transparent, lo.copy(alpha = lo.alpha * 0.6f)), start = Offset.Zero, end = Offset(size.width, size.height))
        }
        clipPath(path) { drawRect(inner) }
    }
}

/** Soft neon halo (Neon Elegan only); no-op on other themes. */
fun Modifier.neonGlow(shape: Shape, radius: Dp = 14.dp, color: Color? = null): Modifier = composed {
    val style = LocalNabeatStyle.current
    if (!style.hasGlow) return@composed this
    val glowColor = color ?: style.glow
    drawBehind {
        val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = android.graphics.Color.TRANSPARENT
                setShadowLayer(radius.toPx(), 0f, 0f, glowColor.toArgb())
            }
            // A barely visible body is needed for the shadow layer to render.
            paint.color = glowColor.copy(alpha = 0.02f).toArgb()
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha,
)
