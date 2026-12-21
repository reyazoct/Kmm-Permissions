package tech.kotlinlang.qrcode

/**
 * Module grid of an encoded QR code, without a quiet zone.
 */
class QrCodeMatrix internal constructor(
    val version: Int,
    val errorCorrection: QrErrorCorrection,
    val mask: Int,
    private val modules: Array<BooleanArray>,
) {
    /** Number of modules on each side: `version * 4 + 17`. */
    val size: Int
        get() = modules.size

    /** True when the module at column [x], row [y] is dark. */
    fun isDark(x: Int, y: Int): Boolean = modules[y][x]

    companion object {
        /**
         * Encodes [data] as UTF-8 bytes in byte mode, using the smallest version that fits.
         *
         * @throws IllegalArgumentException when [data] does not fit in version 40.
         */
        fun encode(
            data: String,
            errorCorrection: QrErrorCorrection = QrErrorCorrection.Low,
        ): QrCodeMatrix = QrCodeEncoder.encode(data.encodeToByteArray(), errorCorrection)
    }
}
