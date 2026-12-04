package com.example.pulzy.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object PulziIcons {

    private fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.85f,
        builder: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = builder
        )
    }

    val Home: ImageVector by lazy {
        strokeIcon("PulziHome") {
            strokePath {
                moveTo(3f, 10f)
                lineTo(12f, 3f)
                lineTo(21f, 10f)
            }
            strokePath {
                moveTo(5f, 9f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(9f)
            }
            strokePath {
                moveTo(9f, 20f)
                verticalLineTo(14f)
                horizontalLineTo(15f)
                verticalLineTo(20f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("PulziCalendar") {
            strokePath {
                moveTo(6f, 5f)
                horizontalLineTo(18f)
                arcTo(3f, 3f, 0f, false, true, 21f, 8f)
                verticalLineTo(18f)
                arcTo(3f, 3f, 0f, false, true, 18f, 21f)
                horizontalLineTo(6f)
                arcTo(3f, 3f, 0f, false, true, 3f, 18f)
                verticalLineTo(8f)
                arcTo(3f, 3f, 0f, false, true, 6f, 5f)
                close()
            }
            strokePath {
                moveTo(8f, 3f)
                verticalLineTo(7f)
                moveTo(16f, 3f)
                verticalLineTo(7f)
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
        }
    }

    val Users: ImageVector by lazy {
        strokeIcon("PulziUsers") {
            strokePath {
                moveTo(13f, 7f)
                arcTo(4f, 4f, 0f, true, true, 5f, 7f)
                arcTo(4f, 4f, 0f, true, true, 13f, 7f)
                close()
                moveTo(2f, 21f)
                verticalLineTo(19f)
                arcTo(5f, 5f, 0f, false, true, 7f, 14f)
                horizontalLineTo(11f)
                arcTo(5f, 5f, 0f, false, true, 16f, 19f)
                verticalLineTo(21f)
                moveTo(17f, 4f)
                arcTo(4f, 4f, 0f, false, true, 17f, 11f)
                moveTo(19f, 15f)
                arcTo(4f, 4f, 0f, false, true, 22f, 19f)
                verticalLineTo(21f)
            }
        }
    }

    val User: ImageVector by lazy {
        strokeIcon("PulziUser") {
            strokePath {
                moveTo(16f, 8f)
                arcTo(4f, 4f, 0f, true, true, 8f, 8f)
                arcTo(4f, 4f, 0f, true, true, 16f, 8f)
                close()
            }
            strokePath {
                moveTo(4f, 21f)
                arcTo(8f, 8f, 0f, false, true, 20f, 21f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("PulziSearch") {
            strokePath {
                moveTo(18f, 11f)
                arcTo(7f, 7f, 0f, true, true, 4f, 11f)
                arcTo(7f, 7f, 0f, true, true, 18f, 11f)
                close()
            }
            strokePath {
                moveTo(20f, 20f)
                lineTo(16f, 16f)
            }
        }
    }

    val MapPin: ImageVector by lazy {
        strokeIcon("PulziMapPin") {
            strokePath {
                moveTo(20f, 10f)
                curveTo(20f, 15f, 12f, 21f, 12f, 21f)
                curveTo(12f, 21f, 4f, 15f, 4f, 10f)
                arcTo(8f, 8f, 0f, true, true, 20f, 10f)
                close()
            }
            strokePath {
                moveTo(14.5f, 10f)
                arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 10f)
                arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 10f)
                close()
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        strokeIcon("PulziBookmark") {
            strokePath {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(21f)
                lineTo(12f, 17f)
                lineTo(6f, 21f)
                verticalLineTo(3f)
                close()
            }
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        strokeIcon("PulziBookmarkFilled") {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(21f)
                lineTo(12f, 17f)
                lineTo(6f, 21f)
                verticalLineTo(3f)
                close()
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("PulziChevronRight") {
            strokePath {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("PulziChevronLeft") {
            strokePath {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("PulziCheck") {
            strokePath {
                moveTo(5f, 12f)
                lineTo(9f, 16f)
                lineTo(19f, 6f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("PulziShield") {
            strokePath {
                moveTo(12f, 22f)
                curveTo(12f, 22f, 20f, 18f, 20f, 12f)
                verticalLineTo(5f)
                lineTo(12f, 2f)
                lineTo(4f, 5f)
                verticalLineTo(12f)
                curveTo(4f, 18f, 12f, 22f, 12f, 22f)
                close()
            }
            strokePath {
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 9f)
            }
        }
    }

    val Ticket: ImageVector by lazy {
        strokeIcon("PulziTicket") {
            strokePath {
                moveTo(3f, 7f)
                arcTo(2f, 2f, 0f, false, false, 5f, 5f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 21f, 7f)
                verticalLineTo(10f)
                arcTo(2f, 2f, 0f, false, false, 21f, 14f)
                verticalLineTo(17f)
                arcTo(2f, 2f, 0f, false, false, 19f, 19f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, false, 3f, 17f)
                verticalLineTo(14f)
                arcTo(2f, 2f, 0f, false, false, 3f, 10f)
                verticalLineTo(7f)
                close()
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("PulziClose") {
            strokePath {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }
    }

    val Logout: ImageVector by lazy {
        strokeIcon("PulziLogout") {
            strokePath {
                moveTo(9f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                horizontalLineTo(9f)
            }
            strokePath {
                moveTo(16f, 17f)
                lineTo(21f, 12f)
                lineTo(16f, 7f)
                moveTo(21f, 12f)
                horizontalLineTo(9f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("PulziClock") {
            strokePath {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                close()
            }
            strokePath {
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15f, 14f)
            }
        }
    }

    val AlertCircle: ImageVector by lazy {
        strokeIcon("PulziAlertCircle") {
            strokePath {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                close()
            }
            strokePath {
                moveTo(12f, 8f)
                verticalLineTo(12.5f)
                moveTo(12f, 16f)
                lineTo(12.01f, 16f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("PulziRefresh") {
            strokePath {
                moveTo(20f, 11f)
                arcTo(8f, 8f, 0f, true, false, 18.2f, 16.2f)
            }
            strokePath {
                moveTo(20f, 4f)
                verticalLineTo(11f)
                horizontalLineTo(13f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("PulziPlus") {
            strokePath {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }
}
