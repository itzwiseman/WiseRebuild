package com.wiserebuild.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.unit.dp

/**
 * The dock's own glyph set, drawn as strokes rather than borrowed from Material.
 *
 * Material's archive icon set is the first thing every extractor reaches for, so the dock uses
 * shapes taken from what this app actually does: things go into a tray, come out of a tray, the
 * archive is a grid you can read, and the journal is a clock. Two weights per glyph — the dock
 * swaps to the heavier one for the selected tab.
 */
object BenchIcons {

    val Unpack: ImageVector = trayIcon("BenchUnpack", strokeWidth = 1.7f, arrowUp = false)
    val UnpackSelected: ImageVector = trayIcon("BenchUnpackSelected", strokeWidth = 2.1f, arrowUp = false)
    val Pack: ImageVector = trayIcon("BenchPack", strokeWidth = 1.7f, arrowUp = true)
    val PackSelected: ImageVector = trayIcon("BenchPackSelected", strokeWidth = 2.1f, arrowUp = true)
    val Browse: ImageVector = gridIcon("BenchBrowse", strokeWidth = 1.7f)
    val BrowseSelected: ImageVector = gridIcon("BenchBrowseSelected", strokeWidth = 2.1f)
    val Journal: ImageVector = clockIcon("BenchJournal", strokeWidth = 1.7f)
    val JournalSelected: ImageVector = clockIcon("BenchJournalSelected", strokeWidth = 2.1f)

    private fun builder(name: String): ImageVector.Builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )

    private fun ImageVector.Builder.stroke(strokeWidth: Float, path: PathBuilder.() -> Unit) {
        addPath(
            pathData = PathData(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }

    private fun trayIcon(name: String, strokeWidth: Float, arrowUp: Boolean): ImageVector =
        builder(name).apply {
            val trayTop = if (arrowUp) 9.5f else 13.5f
            stroke(strokeWidth) {
                moveTo(4f, trayTop)
                verticalLineTo(19f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 5f, y1 = 20f)
                horizontalLineTo(19f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 20f, y1 = 19f)
                verticalLineTo(trayTop)
            }
            stroke(strokeWidth) {
                if (arrowUp) {
                    moveTo(12f, 14.5f)
                    verticalLineTo(4.5f)
                    moveTo(8.5f, 8f)
                    lineTo(12f, 4.5f)
                    lineTo(15.5f, 8f)
                } else {
                    moveTo(12f, 3.5f)
                    verticalLineTo(13.5f)
                    moveTo(8.5f, 10f)
                    lineTo(12f, 13.5f)
                    lineTo(15.5f, 10f)
                }
            }
        }.build()

    private fun gridIcon(name: String, strokeWidth: Float): ImageVector =
        builder(name).apply {
            stroke(strokeWidth) {
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(14f)
                close()
            }
        }.build()

    private fun clockIcon(name: String, strokeWidth: Float): ImageVector =
        builder(name).apply {
            stroke(strokeWidth) {
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 12f, y1 = 4f)
            }
            stroke(strokeWidth) {
                moveTo(12f, 7.5f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }.build()
}
