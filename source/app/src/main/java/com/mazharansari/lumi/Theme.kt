package com.mazharansari.lumi

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

/** Single place to rename the app (also res/values/strings.xml app_name). */
object Brand {
    const val NAME = "Axion"
    const val USER = ""
    const val EMAIL = ""
}

/** The one accent colour; reads the Customize token so it changes live everywhere. */
val Coral: Color get() = Tok.accent
/** Readable colour ON an accent fill. */
val OnCoral: Color get() = if (Coral.luminance() > 0.5f) Color(0xFF111113) else Color.White

@Immutable
data class Pal(
    val dark: Boolean,
    val bg: Color, val card: Color, val card2: Color,
    val text: Color, val muted: Color, val line: Color, val bubble: Color,
    /** colour drawn on top of a text-coloured fill (active tab pill, send button) */
    val onText: Color,
    val danger: Color, val green: Color,
    val accent: Color = Coral,
    /** Customize override for the message box; null = derived below. */
    val composerOverride: Color? = null,
) {
    val composer: Color get() = composerOverride ?: if (dark) lerp(card, Color.White, 0.10f) else Color.White
    val composerLine: Color get() = if (dark) lerp(line, Color.White, 0.20f) else lerp(line, text, 0.16f)
    val chip: Color get() = if (dark) card2 else lerp(card2, Color.White, 0.55f)
    val codeWash: Color get() = if (dark) card2 else lerp(card2, Color.White, 0.35f)
}

val DarkPal = Pal(
    dark = true,
    bg = Color(0xFF000000),
    card = Color(0xFF111111),
    card2 = Color(0xFF1B1B1D),
    text = Color(0xFFFFFFFF),
    muted = Color(0xFF9A9AA1),
    line = Color(0xFF26262A),
    bubble = Color(0xFF1E1E21),
    onText = Color(0xFF000000),
    danger = Color(0xFFFF5D52),
    green = Color(0xFF34C77B)
)

val LightPal = Pal(
    dark = false,
    bg = Color(0xFFFFFFFF),
    card = Color(0xFFF6F6F7),
    card2 = Color(0xFFEDEDEF),
    text = Color(0xFF000000),
    muted = Color(0xFF6B6B72),
    line = Color(0xFFE4E4E7),
    bubble = Color(0xFFF1F1F3),
    onText = Color.White,
    danger = Color(0xFFD93A2F),
    green = Color(0xFF168A4E)
)

/**
 * 3.0 "Axion Next" design system. One source of truth for spacing, radius, type, elevation and motion.
 * Rules: black/white canvas, one accent, keyline icons, buttons >= 44dp with one radius, opaque sheets with a scrim.
 */
object Ax {
    // spacing (4pt grid)
    val s1 = 4.dp; val s2 = 8.dp; val s3 = 12.dp; val s4 = 16.dp; val s5 = 20.dp; val s6 = 24.dp; val s8 = 32.dp; val s10 = 40.dp
    // radius
    val rSm = 10.dp; val rMd = 14.dp; val rLg = 20.dp; val rXl = 28.dp
    /** the one button radius */
    val rBtn = 14.dp
    val btnH = 48.dp
    val btnMin = 44.dp
    val rowH = 56.dp
    val hair = 1.dp
    // elevation (shadow dp; only on floating surfaces)
    val e0 = 0.dp; val e1 = 2.dp; val e2 = 8.dp; val e3 = 16.dp
    // type scale (sp)
    val tDisplay = 32.sp; val tTitle = 22.sp; val tHeading = 17.sp; val tBody = 16.sp; val tCallout = 14.sp; val tCaption = 12.sp; val tMicro = 11.sp
    // motion
    const val durFast = 140; const val durMed = 240; const val durSlow = 420
    val easeStd = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val easeOut = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    fun <T> spring() = androidx.compose.animation.core.spring<T>(dampingRatio = 0.72f, stiffness = 520f)
    fun <T> tw(ms: Int = durMed) = androidx.compose.animation.core.tween<T>(ms, easing = easeStd)
    /** scrim behind every sheet and dialog */
    fun scrim(dark: Boolean) = Color.Black.copy(alpha = if (dark) 0.62f else 0.38f)
}

val LocalPal = staticCompositionLocalOf { DarkPal }
val SerifF: FontFamily = FontFamily.Serif
val SansF: FontFamily = FontFamily.SansSerif

@Composable
fun LumiTheme(p0: Pal, content: @Composable () -> Unit) {
    val bg = Tok.bg(p0.dark, p0.bg)
    val card = Tok.card(p0.dark, p0.card)
    val card2 = Tok.card2(p0.dark, p0.card2)
    val bubble = Tok.bubble(p0.bubble)
    val accent = Tok.accent
    val font = S.ch("font", "Default")
    val comp = Tok.composer(p0.dark)
    val (p, scheme, typo) = androidx.compose.runtime.remember(p0, bg, card, card2, bubble, accent, font, comp) {
        val line = if (p0.dark) lerp(card2, Color.White, 0.06f) else p0.line
        val pal = p0.copy(bg = bg, card = card, card2 = card2, line = line, bubble = bubble, accent = accent, composerOverride = comp)
        val sch = if (pal.dark) darkColorScheme(
            primary = accent,
            onPrimary = if (accent.luminance() > 0.5f) Color(0xFF111113) else Color.White,
            background = pal.bg,
            surface = pal.card,
            onSurface = pal.text,
            onBackground = pal.text,
            surfaceVariant = pal.card2,
            onSurfaceVariant = pal.muted,
            outline = pal.line,
            surfaceContainerLow = pal.card,
            surfaceContainer = pal.card,
            surfaceContainerHigh = pal.card2,
            error = pal.danger
        ) else lightColorScheme(
            primary = accent,
            onPrimary = if (accent.luminance() > 0.5f) Color(0xFF111113) else Color.White,
            background = pal.bg,
            surface = pal.card,
            onSurface = pal.text,
            onBackground = pal.text,
            surfaceVariant = pal.card2,
            onSurfaceVariant = pal.muted,
            outline = pal.line,
            surfaceContainerLow = pal.card,
            surfaceContainer = pal.composer,
            surfaceContainerHigh = pal.card2,
            error = pal.danger
        )
        val base = TextStyle(fontFamily = if (font == "Serif") SerifF else if (font == "System") FontFamily.Default else SansF, color = pal.text)
        val typ = Typography(
            displaySmall = base.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp),
            headlineSmall = base.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
            titleLarge = base.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
            titleMedium = base.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
            titleSmall = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            bodyLarge = base.copy(fontSize = 16.sp, lineHeight = 25.sp),
            bodyMedium = base.copy(fontSize = 14.sp, lineHeight = 21.sp),
            bodySmall = base.copy(fontSize = 12.sp, lineHeight = 17.sp),
            labelLarge = base.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
            labelMedium = base.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            labelSmall = base.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
        )
        Triple(pal, sch, typ)
    }
    val sel = androidx.compose.runtime.remember(accent) {
        TextSelectionColors(handleColor = accent, backgroundColor = accent.copy(alpha = 0.28f))
    }
    CompositionLocalProvider(LocalPal provides p, LocalTextSelectionColors provides sel) {
        MaterialTheme(colorScheme = scheme, typography = typo, content = content)
    }
}
