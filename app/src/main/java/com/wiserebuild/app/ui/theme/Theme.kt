package com.wiserebuild.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.wiserebuild.app.data.LanguageHelper
import com.wiserebuild.app.model.AppAccentPalette
import com.wiserebuild.app.model.AppLanguage
import com.wiserebuild.app.model.AppThemeMode

/**
 * Shape scale — Miuix corner vocabulary.
 *
 * HyperOS is rounder than the platform default and rounder than Material You: fields and chips
 * sit at 14 dp, cards at 20 dp, sheets at 28 dp, and only true capsules stay pill-shaped. The
 * five steps here cover every control in the app.
 */
val BenchShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Accent description consumed by the scheme builders. */
private data class Accent(
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color
)

private fun accentFor(palette: AppAccentPalette): Accent = when (palette) {
    // Signal — the bench tint. A technical lime on near-black, chosen so the app has a face
    // of its own before the wallpaper gets a vote.
    AppAccentPalette.SIGNAL -> Accent(
        darkPrimary = Color(0xFFC8F05A),
        darkOnPrimary = Color(0xFF1A2200),
        darkContainer = Color(0xFF2A3410),
        darkOnContainer = Color(0xFFE9F9BD),
        lightPrimary = Color(0xFF4F6B00),
        lightContainer = Color(0xFFE9F9BD),
        lightOnContainer = Color(0xFF1A2200)
    )
    // Hyper Blue.
    AppAccentPalette.OCEAN,
    AppAccentPalette.DYNAMIC -> Accent(
        darkPrimary = IOSBlueDark,
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF10233F),
        darkOnContainer = Color(0xFFD8E6FF),
        lightPrimary = IOSBlueLight,
        lightContainer = Color(0xFFD8E6FF),
        lightOnContainer = Color(0xFF00224D)
    )
    // Mint green.
    AppAccentPalette.EMERALD -> Accent(
        darkPrimary = IOSGreenDark,
        darkOnPrimary = Color(0xFF00210D),
        darkContainer = Color(0xFF0E3B25),
        darkOnContainer = Color(0xFFD3F9E4),
        lightPrimary = IOSGreenLight,
        lightContainer = Color(0xFFD3F9E4),
        lightOnContainer = Color(0xFF00210D)
    )
    // Violet.
    AppAccentPalette.VIOLET -> Accent(
        darkPrimary = IOSIndigoDark,
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF23225C),
        darkOnContainer = Color(0xFFE0DFFF),
        lightPrimary = IOSIndigoLight,
        lightContainer = Color(0xFFE0DFFF),
        lightOnContainer = Color(0xFF1B1A4B)
    )
    // Rose.
    AppAccentPalette.CORAL -> Accent(
        darkPrimary = IOSPinkDark,
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF4A1220),
        darkOnContainer = Color(0xFFFFD9E0),
        lightPrimary = IOSPinkLight,
        lightContainer = Color(0xFFFFD9E0),
        lightOnContainer = Color(0xFF4A0D1C)
    )
    // Amber.
    AppAccentPalette.AMBER -> Accent(
        darkPrimary = IOSOrangeDark,
        darkOnPrimary = Color(0xFF2B1600),
        darkContainer = Color(0xFF3E2A08),
        darkOnContainer = Color(0xFFFFE8C2),
        lightPrimary = IOSOrangeLight,
        lightContainer = Color(0xFFFFE8C2),
        lightOnContainer = Color(0xFF2B1600)
    )
}

private fun buildDarkScheme(accent: Accent): ColorScheme {
    val primary = accent.darkPrimary
    return darkColorScheme(
        primary = primary,
        onPrimary = accent.darkOnPrimary,
        primaryContainer = accent.darkContainer,
        onPrimaryContainer = accent.darkOnContainer,
        secondary = IOSGreenDark,
        onSecondary = Color(0xFF00210D),
        secondaryContainer = Color(0xFF0E3B1C),
        onSecondaryContainer = Color(0xFFD3F9DF),
        tertiary = IOSOrangeDark,
        onTertiary = Color(0xFF2B1600),
        tertiaryContainer = Color(0xFF3E2A08),
        onTertiaryContainer = Color(0xFFFFE8C2),
        background = MiuixBackgroundDark,
        onBackground = IOSLabelDark,
        surface = MiuixSurfaceDark,
        onSurface = IOSLabelDark,
        surfaceVariant = MiuixSurfaceRaisedDark,
        onSurfaceVariant = IOSLabelTertiaryDark,
        surfaceContainerLowest = Color(0xFF0A0A0A),
        surfaceContainerLow = MiuixSurfaceDark,
        surfaceContainer = MiuixSurfaceRaisedDark,
        surfaceContainerHigh = MiuixSurfaceHighDark,
        surfaceContainerHighest = MiuixSurfaceHighestDark,
        surfaceTint = primary,
        outline = IOSSeparatorDark,
        outlineVariant = IOSSeparatorSoftDark,
        error = IOSRedDark,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFF3D0F0C),
        onErrorContainer = Color(0xFFFFDAD2),
        inverseSurface = IOSLabelDark,
        inverseOnSurface = IOSBackgroundDark,
        scrim = Color(0xFF000000)
    )
}

private fun buildLightScheme(accent: Accent): ColorScheme {
    val primary = accent.lightPrimary
    return lightColorScheme(
        primary = primary,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = accent.lightContainer,
        onPrimaryContainer = accent.lightOnContainer,
        secondary = IOSGreenLight,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD3F9DF),
        onSecondaryContainer = Color(0xFF00210D),
        tertiary = IOSOrangeLight,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFE8C2),
        onTertiaryContainer = Color(0xFF2B1600),
        background = MiuixBackgroundLight,
        onBackground = IOSLabelLight,
        surface = MiuixSurfaceLight,
        onSurface = IOSLabelLight,
        surfaceVariant = MiuixSurfaceRaisedLight,
        onSurfaceVariant = IOSLabelTertiaryLight,
        surfaceContainerLowest = MiuixSurfaceLight,
        surfaceContainerLow = MiuixSurfaceLight,
        surfaceContainer = MiuixSurfaceRaisedLight,
        surfaceContainerHigh = MiuixSurfaceHighLight,
        surfaceContainerHighest = MiuixSurfaceHighestLight,
        surfaceTint = primary,
        outline = IOSSeparatorLight,
        outlineVariant = IOSSeparatorSoftLight,
        error = IOSRedLight,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD2),
        onErrorContainer = Color(0xFF3A1109),
        inverseSurface = IOSLabelLight,
        inverseOnSurface = IOSBackgroundLight,
        scrim = Color(0xFF000000)
    )
}

internal fun resolveIsDarkTheme(
    themeMode: AppThemeMode,
    systemInDarkTheme: Boolean
): Boolean = when (themeMode) {
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
    AppThemeMode.SYSTEM -> systemInDarkTheme
}

internal fun shouldUseDarkSystemBarIcons(
    isDark: Boolean,
    backgroundColor: Color
): Boolean = !isDark && backgroundColor.luminance() > 0.5f

internal fun applySystemBarAppearance(
    window: Window,
    view: View,
    useDarkIcons: Boolean
) {
    WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = useDarkIcons
        isAppearanceLightNavigationBars = useDarkIcons
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private class LocalizedContextWrapper(
    base: Context,
    private val localizedDelegate: Context
) : ContextWrapper(base) {
    override fun getResources(): android.content.res.Resources = localizedDelegate.resources
    override fun getAssets(): android.content.res.AssetManager = localizedDelegate.assets
}

@Composable
fun WiseRebuildTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPalette: AppAccentPalette = AppAccentPalette.OCEAN,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = resolveIsDarkTheme(themeMode, isSystemInDarkTheme())

    val context = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val systemLocaleTag = remember(baseConfig) {
        LanguageHelper.getDeviceSystemLanguageTag(context)
    }
    val localizedConfiguration = remember(baseConfig, appLanguage, systemLocaleTag) {
        LanguageHelper.createLocalizedConfiguration(baseConfig, appLanguage, context)
    }
    val localizedContext = remember(context, localizedConfiguration, appLanguage, systemLocaleTag) {
        val delegate = context.createConfigurationContext(localizedConfiguration)
        LocalizedContextWrapper(context, delegate)
    }

    val colorScheme = remember(isDark, accentPalette, context) {
        val accent = accentFor(accentPalette)
        val useDynamic = accentPalette == AppAccentPalette.DYNAMIC &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        if (useDynamic) {
            // Material You supplies the tint; the surfaces are pinned back to the Miuix greys
            // so the card-on-ground structure survives whatever wallpaper the user picked.
            if (isDark) {
                val dyn = dynamicDarkColorScheme(context)
                dyn.copy(
                    background = MiuixBackgroundDark,
                    surface = MiuixSurfaceDark,
                    surfaceContainerLowest = Color(0xFF0A0A0A),
                    surfaceContainerLow = MiuixSurfaceDark,
                    surfaceContainer = MiuixSurfaceRaisedDark,
                    surfaceContainerHigh = MiuixSurfaceHighDark,
                    surfaceContainerHighest = MiuixSurfaceHighestDark,
                    onBackground = IOSLabelDark,
                    onSurface = IOSLabelDark,
                    onSurfaceVariant = IOSLabelTertiaryDark,
                    outline = IOSSeparatorDark,
                    outlineVariant = IOSSeparatorSoftDark
                )
            } else {
                val dyn = dynamicLightColorScheme(context)
                dyn.copy(
                    background = MiuixBackgroundLight,
                    surface = MiuixSurfaceLight,
                    surfaceContainerLowest = MiuixSurfaceLight,
                    surfaceContainerLow = MiuixSurfaceLight,
                    surfaceContainer = MiuixSurfaceRaisedLight,
                    surfaceContainerHigh = MiuixSurfaceHighLight,
                    surfaceContainerHighest = MiuixSurfaceHighestLight,
                    onBackground = IOSLabelLight,
                    onSurface = IOSLabelLight,
                    onSurfaceVariant = IOSLabelTertiaryLight,
                    outline = IOSSeparatorLight,
                    outlineVariant = IOSSeparatorSoftLight
                )
            }
        } else {
            if (isDark) buildDarkScheme(accent) else buildLightScheme(accent)
        }
    }

    val isRtl = LanguageHelper.isRtlLanguage(appLanguage, localizedConfiguration, context) ||
        localizedConfiguration.layoutDirection == View.LAYOUT_DIRECTION_RTL
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val view = LocalView.current
    if (!view.isInEditMode) {
        val useDarkSystemBarIcons = shouldUseDarkSystemBarIcons(isDark, colorScheme.background)
        SideEffect {
            val androidLayoutDir = if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            view.layoutDirection = androidLayoutDir
            view.context.findActivity()?.window?.let { window ->
                window.decorView.layoutDirection = androidLayoutDir
                applySystemBarAppearance(window, view, useDarkSystemBarIcons)
            }
        }
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfiguration,
        LocalContext provides localizedContext,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BenchShapes,
            content = content
        )
    }
}

/** Kept as an alias so older call sites and tests continue to compile. */
@Composable
fun BenchTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPalette: AppAccentPalette = AppAccentPalette.OCEAN,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit,
) = WiseRebuildTheme(themeMode, accentPalette, appLanguage, content)

/** Convenience for the few places that need to lerp toward the plate colour. */
internal fun Color.onPlate(alpha: Float = 0.08f): Color =
    lerp(IOSBackgroundSecondaryDark, this, alpha)
