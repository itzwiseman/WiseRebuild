package com.wiserebuild.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Wise Rebuild — "native sheet" palette.
 *
 * Mirrors the iOS system colour vocabulary rather than Material's tonal ramp: one true
 * background, two raised backgrounds, three label weights, one hairline separator, and a
 * small set of vivid system tints. Surfaces are distinguished by elevation and translucency,
 * never by tinting the ground.
 *
 * Light and dark are first-class: iOS ships both and expects the same structural contrast in
 * each, so every role has a paired value rather than being derived from one another.
 */

// ── Dark: system backgrounds ──────────────────────────────────────────────────
val IOSBackgroundDark = Color(0xFF000000)        // systemBackground
val IOSBackgroundSecondaryDark = Color(0xFF1C1C1E) // secondarySystemBackground
val IOSBackgroundTertiaryDark = Color(0xFF2C2C2E)  // tertiarySystemBackground
val IOSBackgroundElevatedDark = Color(0xFF3A3A3C)  // quaternary, popovers

// ── Dark: labels ──────────────────────────────────────────────────────────────
val IOSLabelDark = Color(0xFFFFFFFF)             // label
val IOSLabelSecondaryDark = Color(0xFFEBEBF5)    // secondaryLabel @ 60%
val IOSLabelTertiaryDark = Color(0xFF8E8E93)     // tertiaryLabel @ 30%
val IOSLabelQuaternaryDark = Color(0xFF48484A)

// ── Dark: separators ──────────────────────────────────────────────────────────
val IOSSeparatorDark = Color(0xFF38383A)         // opaqueSeparator
val IOSSeparatorSoftDark = Color(0xFF2C2C2E)     // separator @ 29%

// ── Light: system backgrounds ─────────────────────────────────────────────────
val IOSBackgroundLight = Color(0xFFFFFFFF)       // systemBackground
val IOSBackgroundSecondaryLight = Color(0xFFF2F2F7) // secondarySystemBackground
val IOSBackgroundTertiaryLight = Color(0xFFFFFFFF)
val IOSBackgroundElevatedLight = Color(0xFFFFFFFF)

// ── Light: labels ─────────────────────────────────────────────────────────────
val IOSLabelLight = Color(0xFF000000)
val IOSLabelSecondaryLight = Color(0xFF3C3C43)   // secondaryLabel @ 60%
val IOSLabelTertiaryLight = Color(0xFF8E8E93)
val IOSLabelQuaternaryLight = Color(0xFFC7C7CC)

// ── Light: separators ─────────────────────────────────────────────────────────
val IOSSeparatorLight = Color(0xFFC6C6C8)
val IOSSeparatorSoftLight = Color(0xFFE5E5EA)

// ── System tints (dark / light) ───────────────────────────────────────────────
val IOSBlueDark = Color(0xFF0A84FF)
val IOSBlueLight = Color(0xFF007AFF)

val IOSGreenDark = Color(0xFF30D158)
val IOSGreenLight = Color(0xFF34C759)

val IOSIndigoDark = Color(0xFF5E5CE6)
val IOSIndigoLight = Color(0xFF5856D6)

val IOSPinkDark = Color(0xFFFF375F)
val IOSPinkLight = Color(0xFFFF2D55)

val IOSOrangeDark = Color(0xFFFF9F0A)
val IOSOrangeLight = Color(0xFFFF9500)

val IOSRedDark = Color(0xFFFF453A)
val IOSRedLight = Color(0xFFFF3B30)

val IOSYellowDark = Color(0xFFFFD60A)
val IOSYellowLight = Color(0xFFFFCC00)

val IOSTealDark = Color(0xFF64D2FF)
val IOSTeallight = Color(0xFF5AC8FA)

/** Fill colours used behind grouped rows and controls, matching iOS's subtle greys. */
val IOSFillDark = Color(0xFF1C1C1E)
val IOSFillSecondaryDark = Color(0xFF2C2C2E)
val IOSFillLight = Color(0xFFF2F2F7)
val IOSFillSecondaryLight = Color(0xFFE5E5EA)

/** Translucent bar material, composited over content by the dock and nav bars. */
val IOSBarMaterialDark = Color(0xF21C1C1E)
val IOSBarMaterialLight = Color(0xF2F9F9F9)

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
val BrassDim = Color(0xFF0A5CBF)
val BrassWash = Color(0xFF0A2540)

val SignalTeal = IOSGreenDark
val SignalTealDim = Color(0xFF0E3B1C)

val OxideRed = IOSRedDark
val OxideWash = Color(0xFF3D0F0C)

val BoneText = IOSLabelDark
val BoneMuted = IOSLabelTertiaryDark
val BoneFaint = IOSLabelQuaternaryDark

val PaperGround = IOSBackgroundSecondaryLight
val PaperPlate = IOSBackgroundLight
val PaperPanel = IOSBackgroundSecondaryLight
val PaperPanelHigh = Color(0xFFE5E5EA)
val PaperPanelHighest = Color(0xFFD1D1D6)

val PaperHairline = IOSSeparatorLight
val PaperHairlineSoft = IOSSeparatorSoftLight

val BrassInk = IOSBlueLight
val BrassInkDim = Color(0xFF5AC8FA)
val BrassInkPaper = Color(0xFFD6E9FF)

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
val ExpressiveSurfaceContainerHighest = Color(0xFF48484A)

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
val Slate50 = Color(0xFFF2F2F7)

val CyanPrimary = IOSBlueDark
val CyanPrimaryDark = IOSBlueLight
val CyanGlow = Color(0xFFD6E9FF)
val EmeraldSuccess = IOSGreenDark
val EmeraldDark = IOSGreenLight
val AmberAccent = IOSOrangeDark
val AmberGlow = Color(0xFFFFE8C2)
val VioletAccent = IOSIndigoDark
val RoseError = IOSRedDark
