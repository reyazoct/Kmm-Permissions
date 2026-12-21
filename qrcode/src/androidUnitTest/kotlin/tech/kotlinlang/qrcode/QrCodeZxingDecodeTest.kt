package tech.kotlinlang.qrcode

import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.Decoder
import kotlin.test.Test
import kotlin.test.assertEquals

class QrCodeZxingDecodeTest {

    private val samples = listOf(
        "HELLO",
        "{\"retailerCode\":\"RET13531\"}",
        "\"{\\\"retailerCode\\\":\\\"RET13531\\\"}\"",
        "https://kotlinlang.tech",
        "ಕ್ಯೂರ್ ಕಾಯಿನ್ ₹100",
        "a".repeat(150),
        "0123456789".repeat(60),
        "x".repeat(2900),
    )

    @Test
    fun zxingDecodesEveryErrorCorrectionLevel() {
        for (level in QrErrorCorrection.entries) {
            for (sample in samples) {
                if (level != QrErrorCorrection.Low && sample.length > 1200) continue
                val matrix = QrCodeMatrix.encode(sample, level)
                val decoded = Decoder().decode(matrix.toBitMatrix()).text
                assertEquals(sample, decoded, "level=$level version=${matrix.version}")
            }
        }
    }

    @Test
    fun zxingDecodesEveryVersion() {
        for (length in 1..2900 step 37) {
            val sample = "k".repeat(length)
            val matrix = QrCodeMatrix.encode(sample)
            assertEquals(sample, Decoder().decode(matrix.toBitMatrix()).text, "version=${matrix.version}")
        }
    }

    private fun QrCodeMatrix.toBitMatrix(): BitMatrix {
        val bitMatrix = BitMatrix(size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (isDark(x, y)) bitMatrix.set(x, y)
            }
        }
        return bitMatrix
    }
}
