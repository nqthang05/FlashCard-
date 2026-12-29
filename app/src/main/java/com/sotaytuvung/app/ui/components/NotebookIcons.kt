package com.sotaytuvung.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight hand-crafted thin-line notebook icons to keep the APK tiny
 * (avoids pulling in the multi-megabyte material-icons-extended artifact).
 */
object NotebookIcons {

    private fun lineIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.8f,
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathData
        )
    }

    val Home: ImageVector by lazy {
        lineIcon("Home") {
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(12f, 3.5f)
                lineTo(21f, 10.5f)
                moveTo(5.5f, 9.5f)
                verticalLineTo(19.5f)
                curveTo(5.5f, 20.05f, 5.95f, 20.5f, 6.5f, 20.5f)
                horizontalLineTo(17.5f)
                curveTo(18.05f, 20.5f, 18.5f, 20.05f, 18.5f, 19.5f)
                verticalLineTo(9.5f)
                moveTo(9.5f, 20.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(20.5f)
            }
        }
    }

    val Review: ImageVector by lazy {
        lineIcon("Review") {
            strokePath {
                moveTo(4f, 6.5f)
                lineTo(12f, 3f)
                lineTo(20f, 6.5f)
                lineTo(12f, 10f)
                close()
                moveTo(4f, 12f)
                lineTo(12f, 15.5f)
                lineTo(20f, 12f)
                moveTo(4f, 17f)
                lineTo(12f, 20.5f)
                lineTo(20f, 17f)
            }
        }
    }

    val ImportFile: ImageVector by lazy {
        lineIcon("ImportFile") {
            strokePath {
                moveTo(14f, 3.5f)
                horizontalLineTo(7f)
                curveTo(5.9f, 3.5f, 5f, 4.4f, 5f, 5.5f)
                verticalLineTo(18.5f)
                curveTo(5f, 19.6f, 5.9f, 20.5f, 7f, 20.5f)
                horizontalLineTo(17f)
                curveTo(18.1f, 20.5f, 19f, 19.6f, 19f, 18.5f)
                verticalLineTo(8.5f)
                close()
                moveTo(14f, 3.5f)
                verticalLineTo(8.5f)
                horizontalLineTo(19f)
                moveTo(12f, 11f)
                verticalLineTo(17f)
                moveTo(9.5f, 14.5f)
                lineTo(12f, 17f)
                lineTo(14.5f, 14.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        lineIcon("Settings") {
            strokePath {
                moveTo(12f, 15.2f)
                curveTo(13.77f, 15.2f, 15.2f, 13.77f, 15.2f, 12f)
                curveTo(15.2f, 10.23f, 13.77f, 8.8f, 12f, 8.8f)
                curveTo(10.23f, 8.8f, 8.8f, 10.23f, 8.8f, 12f)
                curveTo(8.8f, 13.77f, 10.23f, 15.2f, 12f, 15.2f)
                close()
                moveTo(12f, 3.5f)
                verticalLineTo(5.7f)
                moveTo(12f, 18.3f)
                verticalLineTo(20.5f)
                moveTo(3.5f, 12f)
                horizontalLineTo(5.7f)
                moveTo(18.3f, 12f)
                horizontalLineTo(20.5f)
                moveTo(6f, 6f)
                lineTo(7.55f, 7.55f)
                moveTo(16.45f, 16.45f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(16.45f, 7.55f)
                moveTo(7.55f, 16.45f)
                lineTo(6f, 18f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        lineIcon("Bell") {
            strokePath {
                moveTo(18f, 9f)
                curveTo(18f, 5.69f, 15.31f, 3f, 12f, 3f)
                curveTo(8.69f, 3f, 6f, 5.69f, 6f, 9f)
                curveTo(6f, 14.5f, 3.5f, 16f, 3.5f, 16f)
                horizontalLineTo(20.5f)
                curveTo(20.5f, 16f, 18f, 14.5f, 18f, 9f)
                close()
                moveTo(10.2f, 19.2f)
                curveTo(10.55f, 19.95f, 11.22f, 20.5f, 12f, 20.5f)
                curveTo(12.78f, 20.5f, 13.45f, 19.95f, 13.8f, 19.2f)
            }
        }
    }

    val Bolt: ImageVector by lazy {
        lineIcon("Bolt") {
            path(
                fill = SolidColor(Color.Black),
                pathBuilder = {
                    moveTo(13.2f, 2.5f)
                    lineTo(5.5f, 13.2f)
                    horizontalLineTo(11.3f)
                    lineTo(10.4f, 21.5f)
                    lineTo(18.5f, 10.6f)
                    horizontalLineTo(12.7f)
                    close()
                }
            )
        }
    }

    val Plus: ImageVector by lazy {
        lineIcon("Plus") {
            strokePath(2f) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lineIcon("ChevronDown") {
            strokePath(2f) {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lineIcon("ChevronRight") {
            strokePath(2f) {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lineIcon("Check") {
            strokePath(2.2f) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19f, 7f)
            }
        }
    }

    val Book: ImageVector by lazy {
        lineIcon("Book") {
            strokePath {
                moveTo(5f, 4.5f)
                curveTo(5f, 3.67f, 5.67f, 3f, 6.5f, 3f)
                horizontalLineTo(18.5f)
                verticalLineTo(19.5f)
                horizontalLineTo(6.5f)
                curveTo(5.67f, 19.5f, 5f, 18.83f, 5f, 18f)
                close()
                moveTo(5f, 16.5f)
                curveTo(5f, 15.67f, 5.67f, 15f, 6.5f, 15f)
                horizontalLineTo(18.5f)
                moveTo(9.5f, 7.5f)
                horizontalLineTo(14.5f)
            }
        }
    }

    val Volume: ImageVector by lazy {
        lineIcon("Volume") {
            strokePath {
                moveTo(4f, 9.5f)
                horizontalLineTo(7.5f)
                lineTo(12f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(7.5f, 14.5f)
                horizontalLineTo(4f)
                close()
                moveTo(15.5f, 9f)
                curveTo(16.6f, 10.6f, 16.6f, 13.4f, 15.5f, 15f)
                moveTo(18.2f, 6.8f)
                curveTo(20.4f, 9.8f, 20.4f, 14.2f, 18.2f, 17.2f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        lineIcon("Moon") {
            strokePath {
                moveTo(19.2f, 14.6f)
                curveTo(18.1f, 15.1f, 16.9f, 15.4f, 15.6f, 15.4f)
                curveTo(11.1f, 15.4f, 7.5f, 11.8f, 7.5f, 7.3f)
                curveTo(7.5f, 6.0f, 7.8f, 4.8f, 8.3f, 3.7f)
                curveTo(5.2f, 4.9f, 3f, 7.9f, 3f, 11.5f)
                curveTo(3f, 16.2f, 6.8f, 20f, 11.5f, 20f)
                curveTo(15.1f, 20f, 18.1f, 17.8f, 19.2f, 14.6f)
                close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        lineIcon("Globe") {
            strokePath {
                moveTo(12f, 20.5f)
                curveTo(16.69f, 20.5f, 20.5f, 16.69f, 20.5f, 12f)
                curveTo(20.5f, 7.31f, 16.69f, 3.5f, 12f, 3.5f)
                curveTo(7.31f, 3.5f, 3.5f, 7.31f, 3.5f, 12f)
                curveTo(3.5f, 16.69f, 7.31f, 20.5f, 12f, 20.5f)
                close()
                moveTo(3.8f, 12f)
                horizontalLineTo(20.2f)
                moveTo(12f, 3.5f)
                curveTo(14.5f, 6.2f, 15.5f, 9.1f, 15.5f, 12f)
                curveTo(15.5f, 14.9f, 14.5f, 17.8f, 12f, 20.5f)
                moveTo(12f, 3.5f)
                curveTo(9.5f, 6.2f, 8.5f, 9.1f, 8.5f, 12f)
                curveTo(8.5f, 14.9f, 9.5f, 17.8f, 12f, 20.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        lineIcon("Trash") {
            strokePath {
                moveTo(4.5f, 6.5f)
                horizontalLineTo(19.5f)
                moveTo(9f, 6.5f)
                verticalLineTo(4.5f)
                horizontalLineTo(15f)
                verticalLineTo(6.5f)
                moveTo(6.5f, 6.5f)
                lineTo(7.5f, 19.5f)
                horizontalLineTo(16.5f)
                lineTo(17.5f, 6.5f)
            }
        }
    }

    val ArrowLeft: ImageVector by lazy {
        lineIcon("ArrowLeft") {
            strokePath(2f) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lineIcon("ChevronLeft") {
            strokePath(2f) {
                moveTo(14.5f, 6.5f)
                lineTo(9f, 12f)
                lineTo(14.5f, 17.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        lineIcon("Close") {
            strokePath(2.2f) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        lineIcon("Edit") {
            strokePath {
                moveTo(15.5f, 4.5f)
                lineTo(19.5f, 8.5f)
                lineTo(8.5f, 19.5f)
                horizontalLineTo(4.5f)
                verticalLineTo(15.5f)
                close()
                moveTo(13.5f, 6.5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val SwapHoriz: ImageVector by lazy {
        lineIcon("SwapHoriz") {
            strokePath {
                moveTo(4f, 8.5f)
                horizontalLineTo(19f)
                moveTo(15.5f, 5f)
                lineTo(19f, 8.5f)
                lineTo(15.5f, 12f)
                moveTo(20f, 15.5f)
                horizontalLineTo(5f)
                moveTo(8.5f, 12f)
                lineTo(5f, 15.5f)
                lineTo(8.5f, 19f)
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        lineIcon("Shuffle") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(7.5f)
                lineTo(15.5f, 17f)
                horizontalLineTo(20f)
                moveTo(17.5f, 14.5f)
                lineTo(20f, 17f)
                lineTo(17.5f, 19.5f)
                moveTo(4f, 17f)
                horizontalLineTo(7.5f)
                lineTo(10.5f, 13.2f)
                moveTo(13.5f, 9.8f)
                lineTo(15.5f, 7f)
                horizontalLineTo(20f)
                moveTo(17.5f, 4.5f)
                lineTo(20f, 7f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        lineIcon("Play") {
            strokePath {
                moveTo(7f, 5f)
                lineTo(19f, 12f)
                lineTo(7f, 19f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        lineIcon("Pause") {
            strokePath(2.2f) {
                moveTo(8.5f, 5.5f)
                verticalLineTo(18.5f)
                moveTo(15.5f, 5.5f)
                verticalLineTo(18.5f)
            }
        }
    }

    val ImageFrame: ImageVector by lazy {
        lineIcon("ImageFrame") {
            strokePath {
                moveTo(4.5f, 5.5f)
                horizontalLineTo(19.5f)
                verticalLineTo(18.5f)
                horizontalLineTo(4.5f)
                close()
                moveTo(4.5f, 15.5f)
                lineTo(9.5f, 10.5f)
                lineTo(14f, 15f)
                lineTo(16.5f, 12.5f)
                lineTo(19.5f, 15.5f)
                moveTo(15f, 8.8f)
                horizontalLineTo(15.1f)
            }
        }
    }

    val Target: ImageVector by lazy {
        lineIcon("Target") {
            strokePath {
                moveTo(12f, 20.5f)
                curveTo(16.69f, 20.5f, 20.5f, 16.69f, 20.5f, 12f)
                curveTo(20.5f, 7.31f, 16.69f, 3.5f, 12f, 3.5f)
                curveTo(7.31f, 3.5f, 3.5f, 7.31f, 3.5f, 12f)
                curveTo(3.5f, 16.69f, 7.31f, 20.5f, 12f, 20.5f)
                close()
                moveTo(12f, 16f)
                curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f)
                curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f)
                curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f)
                curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f)
                close()
            }
        }
    }

    val Keyboard: ImageVector by lazy {
        lineIcon("Keyboard") {
            strokePath {
                moveTo(3.5f, 6.5f)
                horizontalLineTo(20.5f)
                verticalLineTo(17.5f)
                horizontalLineTo(3.5f)
                close()
                moveTo(7f, 10f)
                horizontalLineTo(7.2f)
                moveTo(10.3f, 10f)
                horizontalLineTo(10.5f)
                moveTo(13.6f, 10f)
                horizontalLineTo(13.8f)
                moveTo(16.9f, 10f)
                horizontalLineTo(17.1f)
                moveTo(8f, 14f)
                horizontalLineTo(16f)
            }
        }
    }

    val FillBlank: ImageVector by lazy {
        lineIcon("FillBlank") {
            strokePath {
                moveTo(4f, 8f)
                horizontalLineTo(20f)
                moveTo(4f, 12.5f)
                horizontalLineTo(9f)
                moveTo(15f, 12.5f)
                horizontalLineTo(20f)
                moveTo(10f, 15.5f)
                horizontalLineTo(14f)
                moveTo(4f, 18.5f)
                horizontalLineTo(14f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        lineIcon("Repeat") {
            strokePath {
                moveTo(17f, 4.5f)
                lineTo(20f, 7.5f)
                lineTo(17f, 10.5f)
                moveTo(4f, 11.5f)
                verticalLineTo(9.5f)
                curveTo(4f, 8.4f, 4.9f, 7.5f, 6f, 7.5f)
                horizontalLineTo(20f)
                moveTo(7f, 19.5f)
                lineTo(4f, 16.5f)
                lineTo(7f, 13.5f)
                moveTo(20f, 12.5f)
                verticalLineTo(14.5f)
                curveTo(20f, 15.6f, 19.1f, 16.5f, 18f, 16.5f)
                horizontalLineTo(4f)
            }
        }
    }

    val PenLine: ImageVector by lazy {
        lineIcon("PenLine") {
            strokePath {
                moveTo(4f, 19.5f)
                horizontalLineTo(20f)
                moveTo(6.5f, 15.5f)
                lineTo(15.5f, 5.5f)
                lineTo(18.5f, 8.5f)
                lineTo(9.5f, 16.5f)
                lineTo(6.5f, 15.5f)
                close()
            }
        }
    }
}
