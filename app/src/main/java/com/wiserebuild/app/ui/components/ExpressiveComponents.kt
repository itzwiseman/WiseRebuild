package com.wiserebuild.app.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Centralized Material 3 Expressive & Essentials-inspired motion specifications.
 * Pre-allocated springs and transitions ensure consistent velocity-preserving physics
 * across tabs, bottom dock, Settings, dialogs, and expandable sections without
 * per-frame spec allocations.
 */
object ExpressiveMotion {
    const val AccordionSpringStiffness = 650f

    val AccordionSizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = AccordionSpringStiffness,
        visibilityThreshold = IntSize.VisibilityThreshold
    )

    val AccordionFloatSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = AccordionSpringStiffness
    )

    val AccordionDpSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = AccordionSpringStiffness,
        visibilityThreshold = Dp.VisibilityThreshold
    )

    val AccordionColorSpring: SpringSpec<Color> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = AccordionSpringStiffness
    )

    val AccordionEnterTransition: EnterTransition = expandVertically(
        animationSpec = AccordionSizeSpring,
        expandFrom = Alignment.Top
    )

    val AccordionExitTransition: ExitTransition = shrinkVertically(
        animationSpec = AccordionSizeSpring,
        shrinkTowards = Alignment.Top
    )

    val AccordionHorizontalEnterTransition: EnterTransition = expandHorizontally(
        animationSpec = AccordionSizeSpring
    )

    val AccordionHorizontalExitTransition: ExitTransition = shrinkHorizontally(
        animationSpec = AccordionSizeSpring
    )

    val DockPagerSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val TabTintSpring: SpringSpec<Color> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val ProgressSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val OverlayTransitionSpec: TweenSpec<Float> = tween(
        durationMillis = 220,
        easing = FastOutSlowInEasing
    )

    val ScrimFadeSpec: TweenSpec<Float> = tween(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )
}

/**
 * Shared pre-allocated shapes to eliminate per-composition RoundedCornerShape allocations.
 */
object ExpressiveShapes {
    // Miuix corner vocabulary: chips and fields at 14, cards at 20, hero cards at 24, sheets
    // at 28. Nothing here is a pill — pills are reserved for controls that are genuinely
    // capsule-shaped (segmented controls, switches, the search field).
    val HeroCard = RoundedCornerShape(24.dp)
    val CardOuter = RoundedCornerShape(20.dp)
    val CardMedium = RoundedCornerShape(18.dp)
    val CardInner = RoundedCornerShape(16.dp)
    val RowItem = RoundedCornerShape(16.dp)
    val SubItem = RoundedCornerShape(14.dp)
    val IconBox = RoundedCornerShape(14.dp)
    val Small = RoundedCornerShape(12.dp)
    val IconBadge = RoundedCornerShape(10.dp)
    val Badge = RoundedCornerShape(10.dp)

    // Pre-allocated Grouped Card Shapes (zero Dp-animation recomposition overhead during scroll)
    val GroupSingle = RoundedCornerShape(16.dp)
    val GroupSelected = RoundedCornerShape(14.dp)
    val GroupTop = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    val GroupMiddle = RoundedCornerShape(0.dp)
    val GroupBottom = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
}

enum class ExpressiveGroupPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM
}

fun groupPositionFor(index: Int, totalCount: Int): ExpressiveGroupPosition {
    if (totalCount <= 1) return ExpressiveGroupPosition.SINGLE
    return when (index) {
        0 -> ExpressiveGroupPosition.TOP
        totalCount - 1 -> ExpressiveGroupPosition.BOTTOM
        else -> ExpressiveGroupPosition.MIDDLE
    }
}

/**
 * Material 3 Expressive 8-Lobe Clover/Scallop Shape.
 */
/**
 * Squircle.
 *
 * Not a rounded rectangle — a superellipse, |x/a|^n + |y/b|^n = 1 with n = 5. It is the
 * curve Miuix uses for icons and grouped content, and the difference from a rounded rect is
 * invisible at 4 dp and obvious at 44 dp.
 */
val ExpressiveCloverShape: Shape = GenericShape { size, _ ->
    val a = size.width / 2f
    val b = size.height / 2f
    val exponent = 2f / 5f
    val steps = 72
    for (i in 0..steps) {
        val t = (i.toFloat() / steps) * 2.0 * PI
        val c = cos(t).toFloat()
        val s = sin(t).toFloat()
        val x = a + a * (if (c < 0f) -1f else 1f) * (abs(c).pow(exponent))
        val y = b + b * (if (s < 0f) -1f else 1f) * (abs(s).pow(exponent))
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val QuickColorSpring = spring<Color>(stiffness = Spring.StiffnessMediumLow)

/**
 * Material 3 Expressive Grouped Card (Essentials / Android 16 style).
 * Uses pre-allocated static corner shapes and lightweight Box + clip + background instead of
 * 4 per-card animateDpAsState coroutines or heavy Surface wrappers.
 */
@Composable
fun ExpressiveGroupedCard(
    position: ExpressiveGroupPosition,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val shape = if (isSelected) {
        ExpressiveShapes.GroupSelected
    } else {
        when (position) {
            ExpressiveGroupPosition.SINGLE -> ExpressiveShapes.GroupSingle
            ExpressiveGroupPosition.TOP -> ExpressiveShapes.GroupTop
            ExpressiveGroupPosition.MIDDLE -> ExpressiveShapes.GroupMiddle
            ExpressiveGroupPosition.BOTTOM -> ExpressiveShapes.GroupBottom
        }
    }

    val bgColor = if (isSelected) selectedContainerColor else containerColor
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val clickModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            role = Role.Button,
            onClick = {
                HapticUtil.performUIHaptic(view)
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(clickModifier)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Material 3 Expressive Top Screen Header with subtitle and pill status badge.
 */
@Composable
fun ExpressiveCleanHeader(
    badgeText: String = "",
    title: String,
    subtitle: String,
    badgeIcon: ImageVector = Icons.Default.Bolt,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = onSurface
            )
            if (badgeText.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = onSurfaceVariant
        )
    }
}

/**
 * Grouped-list section header, Miuix style: 13 pt, secondary label, sentence case, 16 dp
 * inset. No bold, no uppercase — the hierarchy is carried by the label colour.
 */
@Composable
fun ExpressiveSectionHeader(
    title: String,
    countText: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!countText.isNullOrEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        trailingContent?.invoke()
    }
}

/**
 * Material 3 Expressive Clover / Scallop Icon Container.
 */
@Composable
fun ExpressiveCloverIcon(
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
    size: Dp = 44.dp,
    iconSize: Dp = (size.value * 0.46f).dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(ExpressiveCloverShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Material 3 Expressive Bento Metric Tile.
 * Uses direct Column + clip + background instead of a Surface wrapper.
 */
@Composable
fun ExpressiveBentoTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(ExpressiveShapes.RowItem)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Material 3 Expressive Action CTA Button.
 */
@Composable
fun ExpressiveMorphButton(
    text: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg = if (enabled) containerColor else containerColor.copy(alpha = 0.45f)
    val fg = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)

    Row(
        modifier = modifier
            .height(height)
            .clip(ExpressiveShapes.CardMedium)
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onClick()
                }
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(horizontalAlignment = if (icon != null) Alignment.Start else Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Material 3 Expressive Gapped Progress Indicator.
 * Uses simple, zero-allocation Canvas RoundRect drawing without infinite background wave timers.
 */
@Composable
fun ExpressiveWaveProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    @Suppress("UNUSED_PARAMETER") isWaveAnimated: Boolean = false,
    height: Dp = 6.dp
) {
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ExpressiveMotion.ProgressSpring,
        label = "progress_bar"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
    ) {
        val currentProgress = animatedProgressState.value
        val w = size.width
        val h = size.height
        val radius = CornerRadius(h / 2f, h / 2f)

        // Continuous track with the fill laid over it — no gap. Miuix never splits a
        // progress bar into two pills.
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = radius
        )

        val activeWidth = (w * currentProgress).coerceIn(0f, w)
        if (activeWidth > 1f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset.Zero,
                size = Size(activeWidth, h),
                cornerRadius = radius
            )
        }
    }
}

/**
 * Segmented byte tape: the archive's progress as a row of cells rather than one smooth pill.
 *
 * The cell boundary is the point. A smooth bar tells you roughly how far along extraction is;
 * a tape tells you where the head sits, the way a magnetic tape does, and the partial cell
 * keeps the head visible between whole-entry updates. Forty cells keeps the gaps legible on a
 * 360 dp screen and lets one cell stand for a predictable slice of the run.
 */
@Composable
fun ArchiveByteTape(
    progress: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    segmentCount: Int = 40,
    height: Dp = 16.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ExpressiveMotion.ProgressSpring,
        label = "byte_tape"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val gap = 2.dp.toPx()
        val segmentWidth = ((size.width - gap * (segmentCount - 1)) / segmentCount).coerceAtLeast(1f)
        val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val head = animatedProgress * segmentCount

        repeat(segmentCount) { index ->
            val left = index * (segmentWidth + gap)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = corner
            )
            val fill = (head - index).coerceIn(0f, 1f)
            if (fill > 0.001f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(left, 0f),
                    size = Size(segmentWidth * fill, size.height),
                    cornerRadius = corner
                )
            }
        }
    }
}

/**
 * The archive shrinking as it is consumed. Track is the size on disk when extraction began;
 * the filled portion is what is still there. The bar only shortens in in-place mode, which is
 * exactly the thing worth watching.
 */
@Composable
fun ArchiveDrainStrip(
    originalBytes: Long,
    currentBytes: Long,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    height: Dp = 8.dp
) {
    val fraction = if (originalBytes > 0L) {
        (currentBytes.toFloat() / originalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = ExpressiveMotion.ProgressSpring,
        label = "archive_drain"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
    ) {
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )
        val remaining = (size.width * animatedFraction).coerceIn(0f, size.width)
        if (remaining > 1f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset.Zero,
                size = Size(remaining, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }
    }
}
