/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Renders the real NABEAT 3D components (Modifier.clay / neonGlow, nav bar, chips, play button,
 * transport buttons) for every theme on the JVM with Robolectric NATIVE graphics and writes one
 * PNG per theme into `build/outputs/theme-previews/`. CI uploads them to the `theme-previews`
 * prerelease so the look can be checked before shipping.
 *
 *   ./gradlew :app:testFossDebugUnitTest --tests "*NabeatThemePreviewTest*"
 */

package com.sonara.music

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sonara.music.ui.component.AppNavigationBar
import com.sonara.music.ui.component.ChipsRow
import com.sonara.music.ui.component.glass.LocalLiquidGlassEnabled
import com.sonara.music.ui.component.glass.RegaIconButton
import com.sonara.music.ui.player.NabeatPlayButton
import com.sonara.music.ui.screens.Screens
import com.sonara.music.ui.theme.LocalNabeatStyle
import com.sonara.music.ui.theme.NabeatStyle
import com.sonara.music.ui.theme.NabeatStyles
import com.sonara.music.ui.theme.NabeatThemeId
import com.sonara.music.ui.theme.NeonAccent
import com.sonara.music.ui.theme.SonaraTheme
import com.sonara.music.ui.theme.clay
import com.sonara.music.ui.theme.neonGlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1000dp-xxhdpi")
class NabeatThemePreviewTest {
    @get:Rule
    val compose = createComposeRule()

    private val outputDir = File("build/outputs/theme-previews")

    private fun render(name: String, style: NabeatStyle) {
        compose.setContent {
            SonaraTheme(darkTheme = style.isDark, nabeat = style) {
                CompositionLocalProvider(LocalLiquidGlassEnabled provides false) {
                    Box(
                        Modifier
                            .width(400.dp)
                            .background(MaterialTheme.colorScheme.background)
                            .testTag("theme-root"),
                    ) {
                        PreviewScreen(name)
                    }
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onNodeWithTag("theme-root").captureToImage().asAndroidBitmap()
        outputDir.mkdirs()
        val file = File(outputDir, "$name.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("THEME_PREVIEW ${file.absolutePath} ${file.length()} bytes")
    }

    @Composable
    private fun PreviewScreen(title: String) {
        val look = LocalNabeatStyle.current
        val cs = MaterialTheme.colorScheme
        Column(Modifier.fillMaxWidth()) {
            // Home header: wordmark + raised round buttons.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, color = cs.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                listOf(R.drawable.history, R.drawable.search).forEach { icon ->
                    Box(
                        Modifier.padding(start = 12.dp).size(42.dp).clay(CircleShape, elevation = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) { Icon(painterResource(icon), null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                }
            }
            // Search bar (debossed field).
            Box(
                Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().height(48.dp)
                    .clay(RoundedCornerShape(24.dp * look.cornerScale), elevation = 5.dp, pressed = true)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart,
            ) { Text("Cari lagu, artis…", color = cs.onSurfaceVariant, fontSize = 14.sp) }
            // Chips (real ChipsRow → NabeatClayChip).
            ChipsRow(
                chips = listOf(0 to "Semua", 1 to "Santai", 2 to "Semangat", 3 to "Fokus", 4 to "Romantis"),
                currentValue = 0,
                onValueUpdate = {},
            )
            // Home cards.
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                listOf("Chill mix", "Top hits").forEachIndexed { i, label ->
                    val fill = if (look.id == NabeatThemeId.CLAY_PASTEL) look.pill(i + 2) else cs.surfaceContainerHigh
                    Column(
                        Modifier.weight(1f).height(150.dp).clay(RoundedCornerShape(22.dp * look.cornerScale), color = fill, elevation = 8.dp).padding(14.dp),
                    ) {
                        Box(
                            Modifier.size(64.dp).clay(RoundedCornerShape(16.dp * look.cornerScale), color = look.pill(i), elevation = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) { Icon(painterResource(R.drawable.music_note), null, tint = look.onPill, modifier = Modifier.size(28.dp)) }
                        Spacer(Modifier.weight(1f))
                        Text(label, color = if (look.id == NabeatThemeId.CLAY_PASTEL) look.onPill else cs.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("24 lagu", color = if (look.id == NabeatThemeId.CLAY_PASTEL) look.onPill else cs.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
            // Settings group card.
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth()
                    .clay(RoundedCornerShape(18.dp * look.cornerScale), color = cs.surfaceContainerHigh, elevation = 7.dp)
                    .padding(16.dp),
            ) {
                Text("Pengaturan", color = cs.onSurface, fontWeight = FontWeight.SemiBold)
                Text("Tema · Lirik · Pemutaran", color = cs.onSurfaceVariant, fontSize = 12.sp)
            }
            // Player: artwork frame, progress groove, transport.
            Box(
                Modifier.padding(horizontal = 60.dp, vertical = 14.dp).fillMaxWidth().height(170.dp)
                    .clay(RoundedCornerShape(24.dp * look.cornerScale), color = look.pill(1), elevation = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.music_note), null, tint = look.onPill, modifier = Modifier.size(56.dp)) }
            Box(
                Modifier.padding(horizontal = 28.dp, vertical = 10.dp).fillMaxWidth().height(10.dp)
                    .clay(CircleShape, color = cs.surfaceContainer, elevation = 3.dp, pressed = true),
            ) {
                Box(
                    Modifier.fillMaxWidth(0.45f).height(10.dp)
                        .neonGlow(CircleShape, radius = 8.dp)
                        .clip(CircleShape).background(cs.primary),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlButton(R.drawable.shuffle_on, 42, active = true)
                ControlButton(R.drawable.skip_previous, 56, active = false)
                NabeatPlayButton(isPlaying = true, onClick = {}, size = 76.dp)
                ControlButton(R.drawable.skip_next, 56, active = false)
                ControlButton(R.drawable.repeat, 42, active = false)
            }
            // Mini player.
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().height(64.dp)
                    .clay(RoundedCornerShape(16.dp * look.cornerScale), color = cs.surfaceContainerHigh, elevation = 8.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clay(RoundedCornerShape(10.dp), color = look.pill(0), elevation = 3.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Lagu Kesayangan", color = cs.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Penyanyi Favorit", color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
                Icon(painterResource(R.drawable.pause), null, tint = cs.onSurface, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            AppNavigationBar(
                navigationItems = listOf(Screens.Home, Screens.Search, Screens.Library),
                currentRoute = Screens.Home.route,
                onItemClick = { _, _ -> },
            )
        }
    }

    @Composable
    private fun ControlButton(icon: Int, size: Int, active: Boolean) {
        val look = LocalNabeatStyle.current
        val cs = MaterialTheme.colorScheme
        RegaIconButton(
            onClick = {},
            modifier = if (look.depth && active) Modifier.clay(CircleShape, color = cs.surfaceContainerHigh, elevation = 5.dp, pressed = true) else Modifier,
            size = size.dp,
            shape = CircleShape,
            containerColor = if (look.depth && !active) cs.surfaceContainerHigh else androidx.compose.ui.graphics.Color.Transparent,
            borderColor = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = if (active) cs.primary else cs.onSurface,
        ) { Icon(painterResource(icon), null, modifier = Modifier.size((size * 0.45f).dp)) }
    }

    private fun style(id: NabeatThemeId, accent: NeonAccent = NeonAccent.BLUE): NabeatStyle =
        requireNotNull(NabeatStyles.resolve(id, accent))

    @Test fun clayLight() = render("1_clay_terang", style(NabeatThemeId.CLAY_LIGHT))

    @Test fun clayDark() = render("2_clay_gelap", style(NabeatThemeId.CLAY_DARK))

    @Test fun clayPastel() = render("3_clay_pastel_imut", style(NabeatThemeId.CLAY_PASTEL))

    @Test fun neonBlue() = render("4_neon_biru", style(NabeatThemeId.NEON, NeonAccent.BLUE))

    @Test fun neonOrange() = render("5_neon_oranye", style(NabeatThemeId.NEON, NeonAccent.ORANGE))

    @Test fun neonRed() = render("6_neon_merah", style(NabeatThemeId.NEON, NeonAccent.RED))
}
