package com.wiserebuild.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import com.wiserebuild.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Wise Rebuild typography — miuix text scale.
 *
 * HyperOS sets its hierarchy with weight and tight tracking more than with size: titles are
 * heavy, body copy sits at 15–16 pt with open leading, and captions stay small and quiet. The
 * steps below follow that: 32 / 28 / 22 / 20 / 17 / 15 / 13 / 11, bold from headline up,
 * negative tracking on everything larger than body.
 *
 * MiSans itself is not redistributable, so [SystemSans] resolves to the platform sans, which on
 * Android is Roboto. It holds the same generous x-height, so the scale reads the same.
 *
 * Monospace survives only where a value has to line up in a column — the I/O console and the
 * recovery journal. It is not part of the text scale.
 */

val SystemSans = FontFamily.SansSerif

/// Bundled display face. Sora carries the geometric, slightly mechanical tone this app
/// wants for titles; body stays on the platform sans so long-form text keeps native
/// metrics. Weight instances resolve through the variable axis on Android 8 and later.
val DisplayFont = FontFamily(
    Font(R.font.sora_display, FontWeight.Normal),
    Font(R.font.sora_display, FontWeight.Medium),
    Font(R.font.sora_display, FontWeight.SemiBold),
    Font(R.font.sora_display, FontWeight.Bold)
)
val JetBrainsMonoFontFamily = FontFamily.Monospace

// Kept so older imports resolve; both now point at the system sans.
val SpaceGroteskFontFamily = SystemSans
val PlusJakartaFontFamily = SystemSans

val Typography = Typography(
    // Page title — 34 pt
    displayLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = 0.37.sp
    ),
    // Screen title — 28 pt
    displayMedium = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.36.sp
    ),
    // Sheet title — 22 pt
    displaySmall = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.35.sp
    ),
    // Section heading — 20 pt
    headlineLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.38.sp
    ),
    // Section heading, used for group headers
    headlineMedium = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.38.sp
    ),
    // Bar title — 17 pt bold
    headlineSmall = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.41).sp
    ),
    // Large row title — 20 pt
    titleLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.38.sp
    ),
    // Standard row title — 17 pt
    titleMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.41).sp
    ),
    // Dense row title — 15 pt
    titleSmall = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.24).sp
    ),
    // Long-form body — 17 pt
    bodyLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.41).sp
    ),
    // Workhorse body — 15 pt
    bodyMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.24).sp
    ),
    // Secondary body — 13 pt
    bodySmall = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.08).sp
    ),
    // Button label — 16 pt
    labelLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.32).sp
    ),
    // Control label — 13 pt
    labelMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.08).sp
    ),
    // Caption — 11 pt, tab bar labels
    labelSmall = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.07.sp
    )
)
