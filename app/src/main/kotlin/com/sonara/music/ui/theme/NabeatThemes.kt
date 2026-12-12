/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * NABEAT 1.3.0/1.4.0 theme system: four selectable looks plus the original Material light/dark.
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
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
    RED("red", Color(0xFFFF5A76)),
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
 * Claymorphism / neumorphism surface (NABEAT 1.4.0 — rebuilt so the 3D look is unmistakable).
 *
 * Clay (raised): big soft drop shadow down-right tinted from the theme + faint top-left
 * highlight, body with a top-light→bottom-dark gradient, then INNER shadows: a light rim
 * along the top-left edge and a dark rim along the bottom-right edge → puffy pillow.
 * Neumorphism (Neon Elegan, raised): two crisp outer shadows (light top-left, dark
 * bottom-right) on a body the same colour as the background.
 * Pressed (both): no drop shadow, inner shadows inverted → debossed well.
 *
 * Inner shadows use the classic "ring outside the clip" trick: clip to the shape, draw a
 * big rect-minus-shape ring with a shadow layer; only the shadow bleeds inside.
 * Shadow paints are opaque so the shadow takes the shadow colour's own alpha
 * (a translucent paint would scale the shadow down to nothing — the 1.3.0 neon bug).
 *
 * setShadowLayer is hardware accelerated on API 28+; API 26/27 get the flat body + gradient.
 * Leave >= 12dp of free space around a clay surface so the shadow is not clipped.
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
    val fill = color ?: if (brush != null) ns.accentGradient.first() else ns.regaColors.surfaceContainerHigh
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        val native = path.asAndroidPath()
        val e = elevation.toPx().coerceAtLeast(2.dp.toPx())
        val big = e * 12f + size.maxDimension
        val ring = android.graphics.Path().apply {
            fillType = android.graphics.Path.FillType.EVEN_ODD
            addRect(-big, -big, size.width + big, size.height + big, android.graphics.Path.Direction.CW)
            addPath(native)
        }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val bodyFill = if (pressed) lerpColor(fill, Color.Black, if (ns.isDark) 0.18f else 0.07f) else fill
        val bodyBrush = brush ?: if (ns.neu) {
            Brush.linearGradient(
                listOf(lerpColor(bodyFill, Color.White, 0.035f), lerpColor(bodyFill, Color.Black, 0.06f)),
                start = Offset.Zero, end = Offset(size.width, size.height),
            )
        } else {
            Brush.verticalGradient(
                listOf(lerpColor(bodyFill, Color.White, if (ns.isDark) 0.08f else 0.08f), bodyFill, lerpColor(bodyFill, Color.Black, if (ns.isDark) 0.10f else 0.07f)),
            )
        }
        // Inner rim colours derived from the element's own fill (never pure white).
        val rimLight = if (ns.neu) ns.shadowLight.copy(alpha = 0.55f)
            else lerpColor(fill, Color.White, if (ns.isDark) 0.22f else 0.42f).copy(alpha = if (ns.isDark) 0.65f else 0.9f)
        val rimDark = if (ns.neu) ns.shadowDark.copy(alpha = 0.9f)
            else lerpColor(fill, ns.shadowDark.copy(alpha = 1f), 0.55f).copy(alpha = if (ns.isDark) 0.75f else 0.55f)
        val fillArgb = bodyFill.copy(alpha = 1f).toArgb()

        fun android.graphics.Canvas.outer(blur: Float, dx: Float, dy: Float, c: Color) {
            if (c.alpha <= 0f) return
            shadowPaint.color = fillArgb
            shadowPaint.setShadowLayer(blur.coerceAtLeast(1f), dx, dy, c.toArgb())
            drawPath(native, shadowPaint)
        }
        fun android.graphics.Canvas.inner(blur: Float, dx: Float, dy: Float, c: Color) {
            if (c.alpha <= 0f) return
            save()
            clipPath(native)
            shadowPaint.color = android.graphics.Color.BLACK
            shadowPaint.setShadowLayer(blur.coerceAtLeast(1f), dx, dy, c.toArgb())
            drawPath(ring, shadowPaint)
            restore()
        }

        onDrawBehind {
            if (!ns.depth) {
                if (brush != null) drawPath(path, brush) else drawPath(path, fill)
                return@onDrawBehind
            }
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                if (!pressed) {
                    if (glow && ns.hasGlow) {
                        nc.outer(e * 3.4f, 0f, 0f, ns.glow)
                        nc.outer(e * 1.6f, 0f, 0f, ns.glow)
                    }
                    if (ns.neu) {
                        nc.outer(e * 2.2f, -e * 1.0f, -e * 1.0f, ns.shadowLight)
                        nc.outer(e * 2.4f, e * 1.1f, e * 1.1f, ns.shadowDark)
                    } else {
                        nc.outer(e * 1.8f, -e * 0.7f, -e * 0.7f, ns.shadowLight)
                        nc.outer(e * 3.0f, e * 0.9f, e * 1.5f, ns.shadowDark)
                        // Tight contact shadow so the edge reads even on small chips.
                        nc.outer(e * 0.9f, e * 0.25f, e * 0.45f, ns.shadowDark.copy(alpha = ns.shadowDark.alpha * 0.6f))
                    }
                    shadowPaint.clearShadowLayer()
                }
            }
            drawPath(path, bodyBrush)
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                if (pressed) {
                    nc.inner(e * 1.6f, e * 0.8f, e * 0.8f, rimDark)
                    nc.inner(e * 1.4f, -e * 0.6f, -e * 0.6f, rimLight)
                } else if (ns.neu) {
                    nc.inner(e * 0.9f, e * 0.4f, e * 0.4f, rimLight.copy(alpha = 0.7f))
                    nc.inner(e * 1.0f, -e * 0.4f, -e * 0.4f, ns.shadowDark.copy(alpha = 0.45f))
                } else {
                    nc.inner(e * 1.3f, e * 0.55f, e * 0.75f, rimLight)
                    nc.inner(e * 1.6f, -e * 0.55f, -e * 0.8f, rimDark)
                }
                shadowPaint.clearShadowLayer()
            }
        }
    }
}

/** NABEAT 1.4.0: small round raised 3D button background for header/top-bar icons (no-op on Material). */
fun Modifier.nabeatRaisedIcon(): Modifier = composed {
    if (LocalNabeatStyle.current.depth) this.padding(4.dp).clay(CircleShape, elevation = 4.dp) else this
}

/** Neon halo (Neon Elegan only); no-op on other themes. Draw BEFORE the element body. */
fun Modifier.neonGlow(shape: Shape, radius: Dp = 14.dp, color: Color? = null): Modifier = composed {
    val style = LocalNabeatStyle.current
    if (!style.hasGlow) return@composed this
    val glowColor = color ?: style.glow
    drawWithCache {
        val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        val native = path.asAndroidPath()
        // Opaque paint: the shadow then uses the glow colour's own alpha. The opaque body is
        // covered by the element drawn on top of it.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = glowColor.copy(alpha = 1f).toArgb() }
        val r = radius.toPx()
        onDrawBehind {
            drawIntoCanvas { canvas ->
                paint.setShadowLayer(r * 1.8f, 0f, 0f, glowColor.copy(alpha = (glowColor.alpha * 1.2f).coerceAtMost(0.85f)).toArgb())
                canvas.nativeCanvas.drawPath(native, paint)
                paint.setShadowLayer(r * 0.8f, 0f, 0f, glowColor.toArgb())
                canvas.nativeCanvas.drawPath(native, paint)
            }
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha,
)
