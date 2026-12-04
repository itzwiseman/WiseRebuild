package com.wiserebuild.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Wise Rebuild — "bench instrument" palette.
 *
 * Deliberately not a Material You pastel set. The ground is ink, the accents are metal
 * and signal colours, and the neutral ramp is stepped hard enough that panels read as
 * separate physical plates rather than soft cards floating on one surface.
 */

// ── Ground ────────────────────────────────────────────────────────────────────
val BenchInk = Color(0xFF08090B)          // app background, darkest
val BenchPlate = Color(0xFF0E1013)        // primary surface plate
val BenchPanel = Color(0xFF14171B)        // raised panel
val BenchPanelHigh = Color(0xFF1B1F25)    // controls, inputs
val BenchPanelHighest = Color(0xFF232830) // hover / pressed wells

// ── Hairlines ─────────────────────────────────────────────────────────────────
val BenchHairline = Color(0xFF2C323B)
val BenchHairlineSoft = Color(0xFF1E232A)

// ── Metals & signals ──────────────────────────────────────────────────────────
val Brass = Color(0xFFE3B25C)
val BrassDim = Color(0xFF8A6524)
val BrassWash = Color(0xFF3A2C12)

val SignalTeal = Color(0xFF5FD1C0)
val SignalTealDim = Color(0xFF1F5E56)

val OxideRed = Color(0xFFE4644F)
val OxideWash = Color(0xFF3D1B16)

val BoneText = Color(0xFFE8E4DC)          // warm off-white, not blue-white
val BoneMuted = Color(0xFF9AA0A8)
val BoneFaint = Color(0xFF6B727C)

// ── Light mode: drafting paper ────────────────────────────────────────────────
val PaperGround = Color(0xFFF2EFE7)
val PaperPlate = Color(0xFFFAF8F2)
val PaperPanel = Color(0xFFEDE9DF)
val PaperPanelHigh = Color(0xFFE2DDD1)
val PaperPanelHighest = Color(0xFFD6D0C2)

val PaperHairline = Color(0xFFB9B2A2)
val PaperHairlineSoft = Color(0xFFD2CCBE)

val BrassInk = Color(0xFF8A5F12)
val BrassInkDim = Color(0xFFB98C3E)
val BrassInkPaper = Color(0xFFF0DDB8)

val TealInk = Color(0xFF0F6B5F)
val OxideInk = Color(0xFFB03A24)

val InkText = Color(0xFF14171B)
val InkMuted = Color(0xFF4A5058)
val InkFaint = Color(0xFF6E757E)

// ── Backwards-compatible tonal ramp ───────────────────────────────────────────
// These names are referenced by Theme.kt only; kept so the scheme builders read the
// same regardless of which accent is selected.
val ExpressiveSurfaceLowest = BenchInk
val ExpressiveSurfaceDim = BenchPlate
val ExpressiveSurfaceContainerLow = BenchPanel
val ExpressiveSurfaceContainer = BenchPanelHigh
val ExpressiveSurfaceContainerHigh = BenchPanelHighest
val ExpressiveSurfaceContainerHighest = Color(0xFF2B313A)

val ExpressiveMintPrimary = SignalTeal
val ExpressiveMintOnPrimary = Color(0xFF04211D)
val ExpressiveMintContainer = SignalTealDim
val ExpressiveMintOnContainer = Color(0xFFCFF7F0)

val ExpressiveCyanSecondary = SignalTeal
val ExpressiveCyanOnSecondary = Color(0xFF04211D)
val ExpressiveCyanContainer = SignalTealDim
val ExpressiveCyanOnContainer = Color(0xFFCFF7F0)

val ExpressiveVioletTertiary = Brass
val ExpressiveVioletOnTertiary = Color(0xFF1F1608)
val ExpressiveVioletContainer = BrassWash
val ExpressiveVioletOnContainer = Color(0xFFF6E3BE)

val ExpressiveCoralPrimary = OxideRed
val ExpressiveCoralOnPrimary = Color(0xFF2A0B06)
val ExpressiveCoralContainer = OxideWash
val ExpressiveCoralOnContainer = Color(0xFFFFDAD2)

val ExpressiveAmber = Brass
val ExpressiveAmberOnPrimary = Color(0xFF1F1608)
val ExpressiveAmberContainer = BrassWash
val ExpressiveAmberOnContainer = Color(0xFFF6E3BE)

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
val Slate50 = Color(0xFFF7F5EF)

val CyanPrimary = SignalTeal
val CyanPrimaryDark = Color(0xFF0F6B5F)
val CyanGlow = Color(0xFFCFF7F0)
val EmeraldSuccess = SignalTeal
val EmeraldDark = Color(0xFF0F6B5F)
val AmberAccent = Brass
val AmberGlow = Color(0xFFF6E3BE)
val VioletAccent = Brass
val RoseError = OxideRed
