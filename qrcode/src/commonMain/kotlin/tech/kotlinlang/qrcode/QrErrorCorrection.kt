package tech.kotlinlang.qrcode

/**
 * Error correction level of a QR code. Higher levels survive more damage but hold less data.
 */
enum class QrErrorCorrection(internal val formatBits: Int) {
    /** Recovers about 7% of the codewords. */
    Low(1),

    /** Recovers about 15% of the codewords. */
    Medium(0),

    /** Recovers about 25% of the codewords. */
    Quartile(3),

    /** Recovers about 30% of the codewords. */
    High(2),
}
