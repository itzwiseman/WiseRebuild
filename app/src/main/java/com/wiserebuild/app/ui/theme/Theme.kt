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
 * Shape scale: near-square.
 *
 * A tool that eats files should not look like a messaging app. Corners are 2–8 dp, enough
 * to soften a hit target without turning every surface into a lozenge. Nothing rounder
 * than 12 dp exists in this system.
 */
val BenchShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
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
    // Brass — the house accent. Warm metal against cold ink.
    AppAccentPalette.OCEAN,
    AppAccentPalette.DYNAMIC -> Accent(
        darkPrimary = Brass,
        darkOnPrimary = Color(0xFF1F1608),
        darkContainer = BrassWash,
        darkOnContainer = Color(0xFFF6E3BE),
        lightPrimary = BrassInk,
        lightContainer = BrassInkPaper,
        lightOnContainer = Color(0xFF3A2A0A)
    )
    // Verdigris — oxidised copper, the "done" colour promoted to accent.
    AppAccentPalette.EMERALD -> Accent(
        darkPrimary = SignalTeal,
        darkOnPrimary = Color(0xFF04211D),
        darkContainer = SignalTealDim,
        darkOnContainer = Color(0xFFCFF7F0),
        lightPrimary = TealInk,
        lightContainer = Color(0xFFCDE9E3),
        lightOnContainer = Color(0xFF08322C)
    )
    // Cold steel.
    AppAccentPalette.VIOLET -> Accent(
        darkPrimary = Color(0xFF9DB6D6),
        darkOnPrimary = Color(0xFF0C1725),
        darkContainer = Color(0xFF243449),
        darkOnContainer = Color(0xFFDCE8F7),
        lightPrimary = Color(0xFF3B587C),
        lightContainer = Color(0xFFD3E0F0),
        lightOnContainer = Color(0xFF152436)
    )
    // Oxide — the warning colour, deliberately allowed as an accent.
    AppAccentPalette.CORAL -> Accent(
        darkPrimary = OxideRed,
        darkOnPrimary = Color(0xFF2A0B06),
        darkContainer = OxideWash,
        darkOnContainer = Color(0xFFFFDAD2),
        lightPrimary = OxideInk,
        lightContainer = Color(0xFFF3D2CA),
        lightOnContainer = Color(0xFF3A1109)
    )
    // Sand — drafting paper heat.
    AppAccentPalette.AMBER -> Accent(
        darkPrimary = Color(0xFFE8C27E),
        darkOnPrimary = Color(0xFF231A08),
        darkContainer = Color(0xFF3E3118),
        darkOnContainer = Color(0xFFF8E8C8),
        lightPrimary = Color(0xFF7A5A16),
        lightContainer = Color(0xFFF0E2C2),
        lightOnContainer = Color(0xFF332405)
    )
}

private fun buildDarkScheme(accent: Accent): ColorScheme {
    val primary = accent.darkPrimary
    return darkColorScheme(
        primary = primary,
        onPrimary = accent.darkOnPrimary,
        primaryContainer = accent.darkContainer,
        onPrimaryContainer = accent.darkOnContainer,
        secondary = SignalTeal,
        onSecondary = Color(0xFF04211D),
        secondaryContainer = SignalTealDim,
        onSecondaryContainer = Color(0xFFCFF7F0),
        tertiary = Brass,
        onTertiary = Color(0xFF1F1608),
        tertiaryContainer = BrassWash,
        onTertiaryContainer = Color(0xFFF6E3BE),
        background = BenchInk,
        onBackground = BoneText,
        surface = BenchPlate,
        onSurface = BoneText,
        surfaceVariant = BenchPanelHigh,
        onSurfaceVariant = BoneMuted,
        surfaceContainerLowest = BenchInk,
        surfaceContainerLow = BenchPanel,
        surfaceContainer = BenchPanelHigh,
        surfaceContainerHigh = BenchPanelHighest,
        surfaceContainerHighest = Color(0xFF2B313A),
        surfaceTint = primary,
        outline = BenchHairline,
        outlineVariant = BenchHairlineSoft,
        error = OxideRed,
        onError = Color(0xFF2A0B06),
        errorContainer = OxideWash,
        onErrorContainer = Color(0xFFFFDAD2),
        inverseSurface = BoneText,
        inverseOnSurface = BenchInk,
        scrim = Color(0xFF000000)
    )
}

private fun buildLightScheme(accent: Accent): ColorScheme {
    val primary = accent.lightPrimary
    return lightColorScheme(
        primary = primary,
        onPrimary = Color(0xFFFFFBF2),
        primaryContainer = accent.lightContainer,
        onPrimaryContainer = accent.lightOnContainer,
        secondary = TealInk,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFCDE9E3),
        onSecondaryContainer = Color(0xFF08322C),
        tertiary = BrassInk,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = BrassInkPaper,
        onTertiaryContainer = Color(0xFF3A2A0A),
        background = PaperGround,
        onBackground = InkText,
        surface = PaperPlate,
        onSurface = InkText,
        surfaceVariant = PaperPanelHigh,
        onSurfaceVariant = InkMuted,
        surfaceContainerLowest = PaperPlate,
        surfaceContainerLow = PaperPanel,
        surfaceContainer = PaperPanelHigh,
        surfaceContainerHigh = PaperPanelHighest,
        surfaceContainerHighest = Color(0xFFCBC4B4),
        surfaceTint = primary,
        outline = PaperHairline,
        outlineVariant = PaperHairlineSoft,
        error = OxideInk,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF3D2CA),
        onErrorContainer = Color(0xFF3A1109),
        inverseSurface = InkText,
        inverseOnSurface = PaperPlate,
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
            if (isDark) {
                // Keep the wallpaper hue but force the bench's ink ground back underneath it,
                // otherwise Material You hands back a light-grey surface and the whole
                // instrument look collapses.
                val dyn = dynamicDarkColorScheme(context)
                dyn.copy(
                    background = BenchInk,
                    surface = BenchPlate,
                    surfaceContainerLowest = BenchInk,
                    surfaceContainerLow = BenchPanel,
                    surfaceContainer = BenchPanelHigh,
                    surfaceContainerHigh = BenchPanelHighest,
                    surfaceContainerHighest = Color(0xFF2B313A),
                    onBackground = BoneText,
                    onSurface = BoneText,
                    onSurfaceVariant = BoneMuted,
                    outline = BenchHairline,
                    outlineVariant = BenchHairlineSoft
                )
            } else {
                val dyn = dynamicLightColorScheme(context)
                dyn.copy(
                    background = PaperGround,
                    surface = PaperPlate,
                    surfaceContainerLowest = PaperPlate,
                    surfaceContainerLow = PaperPanel,
                    surfaceContainer = PaperPanelHigh,
                    surfaceContainerHigh = PaperPanelHighest,
                    surfaceContainerHighest = Color(0xFFCBC4B4),
                    onBackground = InkText,
                    onSurface = InkText,
                    onSurfaceVariant = InkMuted,
                    outline = PaperHairline,
                    outlineVariant = PaperHairlineSoft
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
internal fun Color.onPlate(alpha: Float = 0.08f): Color = lerp(BenchPlate, this, alpha)
