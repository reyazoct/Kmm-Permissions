package tech.kotlinlang.qrcode

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class QrCodeMatrixTest {

    @Test
    fun shortTextUsesVersionOne() {
        val matrix = QrCodeMatrix.encode("HELLO")
        assertEquals(1, matrix.version)
        assertEquals(21, matrix.size)
    }

    @Test
    fun sizeMatchesVersion() {
        val matrix = QrCodeMatrix.encode("a".repeat(300))
        assertEquals(matrix.version * 4 + 17, matrix.size)
    }

    @Test
    fun higherErrorCorrectionNeedsLargerVersion() {
        val data = "a".repeat(100)
        val low = QrCodeMatrix.encode(data, QrErrorCorrection.Low)
        val high = QrCodeMatrix.encode(data, QrErrorCorrection.High)
        assertTrue(high.version > low.version)
    }

    @Test
    fun finderPatternCornersAreDark() {
        val matrix = QrCodeMatrix.encode("HELLO")
        assertTrue(matrix.isDark(0, 0))
        assertTrue(matrix.isDark(matrix.size - 1, 0))
        assertTrue(matrix.isDark(0, matrix.size - 1))
    }

    @Test
    fun tooLongDataFails() {
        assertFailsWith<IllegalArgumentException> {
            QrCodeMatrix.encode("a".repeat(3000))
        }
    }
}
