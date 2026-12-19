package com.lanzkila.kvideo.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathFillType
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Small, tintable Material-style vectors used by all eight player presentations. */
internal object PlayerIcons {
    private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.NonZero,
                block = block,
            )
        }.build()

    val Back by lazy {
        icon("PlayerBack") {
            moveTo(20f, 11f)
            horizontalLineTo(7.83f)
            lineTo(13.42f, 5.41f)
            lineTo(12f, 4f)
            lineTo(4f, 12f)
            lineTo(12f, 20f)
            lineTo(13.41f, 18.59f)
            lineTo(7.83f, 13f)
            horizontalLineTo(20f)
            close()
        }
    }

    val More by lazy {
        icon("PlayerMore") {
            moveTo(12f, 5f)
            cubicTo(10.9f, 5f, 10f, 5.9f, 10f, 7f)
            cubicTo(10f, 8.1f, 10.9f, 9f, 12f, 9f)
            cubicTo(13.1f, 9f, 14f, 8.1f, 14f, 7f)
            cubicTo(14f, 5.9f, 13.1f, 5f, 12f, 5f)
            close()
            moveTo(12f, 10f)
            cubicTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
            cubicTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
            cubicTo(13.1f, 14f, 14f, 13.1f, 14f, 12f)
            cubicTo(14f, 10.9f, 13.1f, 10f, 12f, 10f)
            close()
            moveTo(12f, 15f)
            cubicTo(10.9f, 15f, 10f, 15.9f, 10f, 17f)
            cubicTo(10f, 18.1f, 10.9f, 19f, 12f, 19f)
            cubicTo(13.1f, 19f, 14f, 18.1f, 14f, 17f)
            cubicTo(14f, 15.9f, 13.1f, 15f, 12f, 15f)
            close()
        }
    }

    val Play by lazy {
        icon("PlayerPlay") {
            moveTo(8f, 5f)
            lineTo(19f, 12f)
            lineTo(8f, 19f)
            close()
        }
    }

    val Pause by lazy {
        icon("PlayerPause") {
            moveTo(6f, 5f)
            horizontalLineTo(10f)
            verticalLineTo(19f)
            horizontalLineTo(6f)
            close()
            moveTo(14f, 5f)
            horizontalLineTo(18f)
            verticalLineTo(19f)
            horizontalLineTo(14f)
            close()
        }
    }

    val Previous by lazy {
        icon("PlayerPrevious") {
            moveTo(6f, 5f)
            horizontalLineTo(8f)
            verticalLineTo(19f)
            horizontalLineTo(6f)
            close()
            moveTo(19f, 5f)
            lineTo(10f, 12f)
            lineTo(19f, 19f)
            close()
        }
    }

    val Next by lazy {
        icon("PlayerNext") {
            moveTo(16f, 5f)
            horizontalLineTo(18f)
            verticalLineTo(19f)
            horizontalLineTo(16f)
            close()
            moveTo(5f, 5f)
            lineTo(14f, 12f)
            lineTo(5f, 19f)
            close()
        }
    }

    val Rewind by lazy {
        icon("PlayerRewind") {
            moveTo(11f, 6f)
            lineTo(3f, 12f)
            lineTo(11f, 18f)
            close()
            moveTo(21f, 6f)
            lineTo(13f, 12f)
            lineTo(21f, 18f)
            close()
        }
    }

    val Forward by lazy {
        icon("PlayerForward") {
            moveTo(3f, 6f)
            lineTo(11f, 12f)
            lineTo(3f, 18f)
            close()
            moveTo(13f, 6f)
            lineTo(21f, 12f)
            lineTo(13f, 18f)
            close()
        }
    }

    val Audio by lazy {
        icon("PlayerAudio") {
            moveTo(3f, 9f)
            verticalLineTo(15f)
            horizontalLineTo(7f)
            lineTo(12f, 19f)
            verticalLineTo(5f)
            lineTo(7f, 9f)
            close()
            moveTo(15.5f, 8.5f)
            lineTo(14.1f, 9.9f)
            cubicTo(15.3f, 11.1f, 15.3f, 12.9f, 14.1f, 14.1f)
            lineTo(15.5f, 15.5f)
            cubicTo(17.5f, 13.5f, 17.5f, 10.5f, 15.5f, 8.5f)
            close()
            moveTo(18.3f, 5.7f)
            lineTo(16.9f, 7.1f)
            cubicTo(19.6f, 9.8f, 19.6f, 14.2f, 16.9f, 16.9f)
            lineTo(18.3f, 18.3f)
            cubicTo(21.8f, 14.8f, 21.8f, 9.2f, 18.3f, 5.7f)
            close()
        }
    }

    val Subtitle by lazy {
        icon("PlayerSubtitle") {
            moveTo(4f, 5f)
            horizontalLineTo(20f)
            cubicTo(21.1f, 5f, 22f, 5.9f, 22f, 7f)
            verticalLineTo(17f)
            cubicTo(22f, 18.1f, 21.1f, 19f, 20f, 19f)
            horizontalLineTo(4f)
            cubicTo(2.9f, 19f, 2f, 18.1f, 2f, 17f)
            verticalLineTo(7f)
            cubicTo(2f, 5.9f, 2.9f, 5f, 4f, 5f)
            close()
            moveTo(5f, 9f)
            horizontalLineTo(10f)
            verticalLineTo(11f)
            horizontalLineTo(5f)
            close()
            moveTo(12f, 9f)
            horizontalLineTo(19f)
            verticalLineTo(11f)
            horizontalLineTo(12f)
            close()
            moveTo(5f, 13f)
            horizontalLineTo(15f)
            verticalLineTo(15f)
            horizontalLineTo(5f)
            close()
        }
    }

    val Speed by lazy {
        icon("PlayerSpeed") {
            moveTo(12f, 3f)
            cubicTo(6.5f, 3f, 2f, 7.5f, 2f, 13f)
            cubicTo(2f, 16.3f, 3.6f, 19.2f, 6.1f, 21f)
            lineTo(7.4f, 19.3f)
            cubicTo(5.4f, 17.9f, 4f, 15.6f, 4f, 13f)
            cubicTo(4f, 8.6f, 7.6f, 5f, 12f, 5f)
            cubicTo(16.4f, 5f, 20f, 8.6f, 20f, 13f)
            cubicTo(20f, 15.6f, 18.6f, 17.9f, 16.6f, 19.3f)
            lineTo(17.9f, 21f)
            cubicTo(20.4f, 19.2f, 22f, 16.3f, 22f, 13f)
            cubicTo(22f, 7.5f, 17.5f, 3f, 12f, 3f)
            close()
            moveTo(13f, 8f)
            horizontalLineTo(11f)
            verticalLineTo(13.4f)
            lineTo(15.2f, 16f)
            lineTo(16.4f, 14.4f)
            lineTo(13f, 12.3f)
            close()
        }
    }

    val Fit by lazy {
        icon("PlayerFit") {
            moveTo(3f, 5f)
            horizontalLineTo(21f)
            verticalLineTo(19f)
            horizontalLineTo(3f)
            close()
            moveTo(5f, 7f)
            verticalLineTo(17f)
            horizontalLineTo(19f)
            verticalLineTo(7f)
            close()
        }
    }

    val Fullscreen by lazy {
        icon("PlayerFullscreen") {
            moveTo(3f, 3f)
            horizontalLineTo(10f)
            verticalLineTo(5f)
            horizontalLineTo(5f)
            verticalLineTo(10f)
            horizontalLineTo(3f)
            close()
            moveTo(14f, 3f)
            horizontalLineTo(21f)
            verticalLineTo(10f)
            horizontalLineTo(19f)
            verticalLineTo(5f)
            horizontalLineTo(14f)
            close()
            moveTo(3f, 14f)
            horizontalLineTo(5f)
            verticalLineTo(19f)
            horizontalLineTo(10f)
            verticalLineTo(21f)
            horizontalLineTo(3f)
            close()
            moveTo(19f, 14f)
            horizontalLineTo(21f)
            verticalLineTo(21f)
            horizontalLineTo(14f)
            verticalLineTo(19f)
            horizontalLineTo(19f)
            close()
        }
    }

    val Queue by lazy {
        icon("PlayerQueue") {
            moveTo(3f, 5f)
            horizontalLineTo(15f)
            verticalLineTo(7f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 10f)
            horizontalLineTo(15f)
            verticalLineTo(12f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 15f)
            horizontalLineTo(11f)
            verticalLineTo(17f)
            horizontalLineTo(3f)
            close()
            moveTo(17f, 13f)
            lineTo(23f, 17f)
            lineTo(17f, 21f)
            close()
        }
    }

    val Lock by lazy {
        icon("PlayerLock") {
            moveTo(6f, 10f)
            verticalLineTo(7f)
            cubicTo(6f, 3.7f, 8.7f, 1f, 12f, 1f)
            cubicTo(15.3f, 1f, 18f, 3.7f, 18f, 7f)
            verticalLineTo(10f)
            horizontalLineTo(20f)
            verticalLineTo(22f)
            horizontalLineTo(4f)
            verticalLineTo(10f)
            close()
            moveTo(8f, 7f)
            verticalLineTo(10f)
            horizontalLineTo(16f)
            verticalLineTo(7f)
            cubicTo(16f, 4.8f, 14.2f, 3f, 12f, 3f)
            cubicTo(9.8f, 3f, 8f, 4.8f, 8f, 7f)
            close()
        }
    }
}
