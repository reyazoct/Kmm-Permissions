package tech.kotlinlang.qrcode

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/**
 * Draws [data] as a QR code that fills the smaller side of the given space, centered, without a quiet zone.
 */
@Composable
fun QrCode(
    modifier: Modifier = Modifier,
    data: String,
    color: Color = Color.Black,
    backgroundColor: Color = Color.Transparent,
    errorCorrection: QrErrorCorrection = QrErrorCorrection.Low,
) {
    val matrix = remember(data, errorCorrection) { QrCodeMatrix.encode(data, errorCorrection) }
    Canvas(modifier = modifier) {
        val side = size.minDimension
        val cell = side / matrix.size
        val left = (size.width - side) / 2
        val top = (size.height - side) / 2
        if (backgroundColor != Color.Transparent) {
            drawRect(color = backgroundColor, topLeft = Offset(left, top), size = Size(side, side))
        }
        val path = Path()
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix.isDark(x, y)) {
                    path.addRect(
                        Rect(
                            offset = Offset(left + x * cell, top + y * cell),
                            size = Size(cell, cell),
                        )
                    )
                }
            }
        }
        drawPath(path = path, color = color)
    }
}
