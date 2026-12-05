package com.wiserebuild.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Wise Rebuild — "Miuix" palette.
 *
 * The house style is now Xiaomi's HyperOS language: warm neutral greys, white cards that sit
 * *on* the ground rather than being cut out of it, one saturated system tint, and generous
 * corner radii. It is deliberately not a Material tonal ramp — surfaces are flat planes with a
 * real edge, and depth comes from the card border plus a soft shadow, not from tinting.
 *
 * Every legacy role name used by the screens is kept and repointed at a Miuix value, so no
 * call site had to move when the style did. Light and dark stay first-class: each role has a
 * paired value because the two modes are designed separately, not derived from one another.
 */

// ── Dark: backgrounds ─────────────────────────────────────────────────────────
val MiuixBackgroundDark = Color(0xFF000000)          // page ground
val MiuixSurfaceDark = Color(0xFF141414)             // card face
val MiuixSurfaceRaisedDark = Color(0xFF1E1E1E)       // nested card / field
val MiuixSurfaceHighDark = Color(0xFF2A2A2A)         // pressed / selected fill
val MiuixSurfaceHighestDark = Color(0xFF353535)      // popovers, chips on cards

// ── Dark: labels ──────────────────────────────────────────────────────────────
val MiuixLabelDark = Color(0xFFFFFFFF)
val MiuixLabelSecondaryDark = Color(0xFFC7C7C7)
val MiuixLabelTertiaryDark = Color(0xFF8A8A8A)
val MiuixLabelQuaternaryDark = Color(0xFF5C5C5C)

// ── Dark: separators ──────────────────────────────────────────────────────────
val MiuixSeparatorDark = Color(0xFF2E2E2E)
val MiuixSeparatorSoftDark = Color(0xFF222222)

// ── Light: backgrounds ────────────────────────────────────────────────────────
val MiuixBackgroundLight = Color(0xFFF2F3F5)         // page ground
val MiuixSurfaceLight = Color(0xFFFFFFFF)            // card face
val MiuixSurfaceRaisedLight = Color(0xFFF7F8FA)      // nested card / field
val MiuixSurfaceHighLight = Color(0xFFECEDEF)        // pressed / selected fill
val MiuixSurfaceHighestLight = Color(0xFFE1E2E4)     // popovers, chips on cards

// ── Light: labels ─────────────────────────────────────────────────────────────
val MiuixLabelLight = Color(0xFF0A0A0A)
val MiuixLabelSecondaryLight = Color(0xFF55575A)
val MiuixLabelTertiaryLight = Color(0xFF8B8D90)
val MiuixLabelQuaternaryLight = Color(0xFFBFC1C4)

// ── Light: separators ─────────────────────────────────────────────────────────
val MiuixSeparatorLight = Color(0xFFE4E5E7)
val MiuixSeparatorSoftLight = Color(0xFFEFEFF1)

// ── System tints (dark / light) ───────────────────────────────────────────────
val MiuixBlueDark = Color(0xFF4C8DFF)
val MiuixBlueLight = Color(0xFF3482FF)

val MiuixGreenDark = Color(0xFF34C77B)
val MiuixGreenLight = Color(0xFF00B96B)

val MiuixIndigoDark = Color(0xFF7B7BFF)
val MiuixIndigoLight = Color(0xFF5B5BD6)

val MiuixPinkDark = Color(0xFFFF6482)
val MiuixPinkLight = Color(0xFFFF4D6A)

val MiuixOrangeDark = Color(0xFFFFA033)
val MiuixOrangeLight = Color(0xFFFF8A00)

val MiuixRedDark = Color(0xFFFF6369)
val MiuixRedLight = Color(0xFFE5484D)

val MiuixYellowDark = Color(0xFFFFD666)
val MiuixYellowLight = Color(0xFFFFC53D)

val MiuixTealDark = Color(0xFF4DD4C6)
val MiuixTealLight = Color(0xFF12B5A5)

/** Fill colours for fields, chips, and segmented tracks. */
val MiuixFillDark = Color(0xFF1E1E1E)
val MiuixFillSecondaryDark = Color(0xFF2A2A2A)
val MiuixFillLight = Color(0xFFF2F3F5)
val MiuixFillSecondaryLight = Color(0xFFE7E8EA)

/**
 * The floating bar's glass. Mostly opaque so text over a scrolling list stays legible, with
 * just enough translucency for the content beneath to register at the edges.
 */
val MiuixGlassDark = Color(0xF01C1C1C)
val MiuixGlassLight = Color(0xF2FCFCFC)

// ── iOS role names, repointed ─────────────────────────────────────────────────
// The screens were written against these names. The values are Miuix now; the names stay so
// two hundred call sites do not have to be touched to change a house style.

val IOSBackgroundDark = MiuixBackgroundDark
val IOSBackgroundSecondaryDark = MiuixSurfaceDark
val IOSBackgroundTertiaryDark = MiuixSurfaceRaisedDark
val IOSBackgroundElevatedDark = MiuixSurfaceHighDark

val IOSLabelDark = MiuixLabelDark
val IOSLabelSecondaryDark = MiuixLabelSecondaryDark
val IOSLabelTertiaryDark = MiuixLabelTertiaryDark
val IOSLabelQuaternaryDark = MiuixLabelQuaternaryDark

val IOSSeparatorDark = MiuixSeparatorDark
val IOSSeparatorSoftDark = MiuixSeparatorSoftDark

val IOSBackgroundLight = MiuixSurfaceLight
val IOSBackgroundSecondaryLight = MiuixBackgroundLight
val IOSBackgroundTertiaryLight = MiuixSurfaceLight
val IOSBackgroundElevatedLight = MiuixSurfaceLight

val IOSLabelLight = MiuixLabelLight
val IOSLabelSecondaryLight = MiuixLabelSecondaryLight
val IOSLabelTertiaryLight = MiuixLabelTertiaryLight
val IOSLabelQuaternaryLight = MiuixLabelQuaternaryLight

val IOSSeparatorLight = MiuixSeparatorLight
val IOSSeparatorSoftLight = MiuixSeparatorSoftLight

val IOSBlueDark = MiuixBlueDark
val IOSBlueLight = MiuixBlueLight

val IOSGreenDark = MiuixGreenDark
val IOSGreenLight = MiuixGreenLight

val IOSIndigoDark = MiuixIndigoDark
val IOSIndigoLight = MiuixIndigoLight

val IOSPinkDark = MiuixPinkDark
val IOSPinkLight = MiuixPinkLight

val IOSOrangeDark = MiuixOrangeDark
val IOSOrangeLight = MiuixOrangeLight

val IOSRedDark = MiuixRedDark
val IOSRedLight = MiuixRedLight

val IOSYellowDark = MiuixYellowDark
val IOSYellowLight = MiuixYellowLight

val IOSTealDark = MiuixTealDark
val IOSTeallight = MiuixTealLight

val IOSFillDark = MiuixFillDark
val IOSFillSecondaryDark = MiuixFillSecondaryDark
val IOSFillLight = MiuixFillLight
val IOSFillSecondaryLight = MiuixFillSecondaryLight

val IOSBarMaterialDark = MiuixGlassDark
val IOSBarMaterialLight = MiuixGlassLight

// ── Legacy symbol names ───────────────────────────────────────────────────────
// These were the "bench instrument" vocabulary. They are kept as aliases so no call site
// has to change when the house style does — the value moves, the name does not.
val BenchInk = IOSBackgroundDark
val BenchPlate = IOSBackgroundSecondaryDark
val BenchPanel = IOSBackgroundSecondaryDark
val BenchPanelHigh = IOSBackgroundTertiaryDark
val BenchPanelHighest = IOSBackgroundElevatedDark

val BenchHairline = IOSSeparatorDark
val BenchHairlineSoft = IOSSeparatorSoftDark

val Brass = IOSBlueDark
val BrassDim = Color(0xFF2F5FA8)
val BrassWash = Color(0xFF11243F)

val SignalTeal = IOSGreenDark
val SignalTealDim = Color(0xFF0E3B25)

val OxideRed = IOSRedDark
val OxideWash = Color(0xFF3D1416)

val BoneText = IOSLabelDark
val BoneMuted = IOSLabelTertiaryDark
val BoneFaint = IOSLabelQuaternaryDark

val PaperGround = IOSBackgroundSecondaryLight
val PaperPlate = IOSBackgroundLight
val PaperPanel = IOSBackgroundSecondaryLight
val PaperPanelHigh = Color(0xFFE7E8EA)
val PaperPanelHighest = Color(0xFFDDDEE0)

val PaperHairline = IOSSeparatorLight
val PaperHairlineSoft = IOSSeparatorSoftLight

val BrassInk = IOSBlueLight
val BrassInkDim = Color(0xFF6BA5FF)
val BrassInkPaper = Color(0xFFD8E6FF)

val TealInk = IOSGreenLight
val OxideInk = IOSRedLight

val InkText = IOSLabelLight
val InkMuted = IOSLabelTertiaryLight
val InkFaint = IOSLabelQuaternaryLight

// ── Backwards-compatible tonal ramp ───────────────────────────────────────────
val ExpressiveSurfaceLowest = BenchInk
val ExpressiveSurfaceDim = BenchPlate
val ExpressiveSurfaceContainerLow = BenchPanel
val ExpressiveSurfaceContainer = BenchPanelHigh
val ExpressiveSurfaceContainerHigh = BenchPanelHighest
val ExpressiveSurfaceContainerHighest = Color(0xFF3A3A3A)

val ExpressiveMintPrimary = SignalTeal
val ExpressiveMintOnPrimary = Color(0xFF04210D)
val ExpressiveMintContainer = SignalTealDim
val ExpressiveMintOnContainer = Color(0xFFD3F9DF)

val ExpressiveCyanSecondary = SignalTeal
val ExpressiveCyanOnSecondary = Color(0xFF04210D)
val ExpressiveCyanContainer = SignalTealDim
val ExpressiveCyanOnContainer = Color(0xFFD3F9DF)

val ExpressiveVioletTertiary = Brass
val ExpressiveVioletOnTertiary = Color(0xFF001F3F)
val ExpressiveVioletContainer = BrassWash
val ExpressiveVioletOnContainer = Color(0xFFD6E9FF)

val ExpressiveCoralPrimary = OxideRed
val ExpressiveCoralOnPrimary = Color(0xFF2A0B06)
val ExpressiveCoralContainer = OxideWash
val ExpressiveCoralOnContainer = Color(0xFFFFDAD2)

val ExpressiveAmber = IOSOrangeDark
val ExpressiveAmberOnPrimary = Color(0xFF231A08)
val ExpressiveAmberContainer = Color(0xFF3E2A08)
val ExpressiveAmberOnContainer = Color(0xFFFFE8C2)

val ExpressiveRoseError = OxideRed
val ExpressiveRoseContainer = OxideWash
val ExpressiveRoseOnContainer = Color(0xFFFFDAD2)

// Legacy aliases retained for older call sites.
val Slate950 = ExpressiveSurfaceLowest
val Slate900 = ExpressiveSurfaceContainerLow
val Slate800 = ExpressiveSurfaceContainer
val Slate700 = ExpressiveSurfaceContainerHigh
val Slate600 = ExpressiveSurfaceContainerHighest
val Slate400 = BoneMuted
val Slate200 = BoneText
val Slate50 = Color(0xFFF2F3F5)

val CyanPrimary = IOSBlueDark
val CyanPrimaryDark = IOSBlueLight
val CyanGlow = Color(0xFFD8E6FF)
val EmeraldSuccess = IOSGreenDark
val EmeraldDark = IOSGreenLight
val AmberAccent = IOSOrangeDark
val AmberGlow = Color(0xFFFFE8C2)
val VioletAccent = IOSIndigoDark
val RoseError = IOSRedDark
