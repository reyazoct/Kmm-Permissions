package tech.kotlinlang.qrcode

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Kotlin port of the QR Code generator library by Project Nayuki (MIT License).
 * https://www.nayuki.io/page/qr-code-generator-library
 * Limited to byte mode, with no automatic error correction boost.
 */
internal object QrCodeEncoder {

    private const val MIN_VERSION = 1
    private const val MAX_VERSION = 40

    private const val PENALTY_N1 = 3
    private const val PENALTY_N2 = 3
    private const val PENALTY_N3 = 40
    private const val PENALTY_N4 = 10

    private val ECC_CODEWORDS_PER_BLOCK = arrayOf(
        intArrayOf(-1, 7, 10, 15, 20, 26, 18, 20, 24, 30, 18, 20, 24, 26, 30, 22, 24, 28, 30, 28, 28, 28, 28, 30, 30, 26, 28, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30),
        intArrayOf(-1, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26, 30, 22, 22, 24, 24, 28, 28, 26, 26, 26, 26, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28),
        intArrayOf(-1, 13, 22, 18, 26, 18, 24, 18, 22, 20, 24, 28, 26, 24, 20, 30, 24, 28, 28, 26, 30, 28, 30, 30, 30, 30, 28, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30),
        intArrayOf(-1, 17, 28, 22, 16, 22, 28, 26, 26, 24, 28, 24, 28, 22, 24, 24, 30, 28, 28, 26, 28, 30, 24, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30),
    )

    private val NUM_ERROR_CORRECTION_BLOCKS = arrayOf(
        intArrayOf(-1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 4, 4, 4, 4, 4, 6, 6, 6, 6, 7, 8, 8, 9, 9, 10, 12, 12, 12, 13, 14, 15, 16, 17, 18, 19, 19, 20, 21, 22, 24, 25),
        intArrayOf(-1, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5, 5, 8, 9, 9, 10, 10, 11, 13, 14, 16, 17, 17, 18, 20, 21, 23, 25, 26, 28, 29, 31, 33, 35, 37, 38, 40, 43, 45, 47, 49),
        intArrayOf(-1, 1, 1, 2, 2, 4, 4, 6, 6, 8, 8, 8, 10, 12, 16, 12, 17, 16, 18, 21, 20, 23, 23, 25, 27, 29, 34, 34, 35, 38, 40, 43, 45, 48, 51, 53, 56, 59, 62, 65, 68),
        intArrayOf(-1, 1, 1, 2, 4, 4, 4, 5, 6, 8, 8, 11, 11, 16, 16, 18, 16, 19, 21, 25, 25, 25, 34, 30, 32, 35, 37, 40, 42, 45, 48, 51, 54, 57, 60, 63, 66, 70, 74, 77, 81),
    )

    fun encode(data: ByteArray, errorCorrection: QrErrorCorrection): QrCodeMatrix {
        var version = MIN_VERSION
        while (true) {
            val capacityBits = numDataCodewords(version, errorCorrection) * 8
            val countBits = byteModeCountBits(version)
            val usedBits = 4 + countBits + data.size * 8
            if (data.size < (1 shl countBits) && usedBits <= capacityBits) break
            require(version < MAX_VERSION) { "Data too long for a QR code: ${data.size} bytes" }
            version++
        }

        val capacityBits = numDataCodewords(version, errorCorrection) * 8
        val bits = BitBuffer()
        bits.append(0x4, 4)
        bits.append(data.size, byteModeCountBits(version))
        data.forEach { bits.append(it.toInt() and 0xFF, 8) }
        bits.append(0, min(4, capacityBits - bits.size))
        bits.append(0, (8 - bits.size % 8) % 8)
        var padByte = 0xEC
        while (bits.size < capacityBits) {
            bits.append(padByte, 8)
            padByte = padByte xor 0xEC xor 0x11
        }

        return QrCodeBuilder(version, errorCorrection).build(bits.toBytes())
    }

    private fun byteModeCountBits(version: Int): Int = if (version <= 9) 8 else 16

    private fun numRawDataModules(version: Int): Int {
        var result = (16 * version + 128) * version + 64
        if (version >= 2) {
            val numAlign = version / 7 + 2
            result -= (25 * numAlign - 10) * numAlign - 55
            if (version >= 7) result -= 36
        }
        return result
    }

    private fun numDataCodewords(version: Int, errorCorrection: QrErrorCorrection): Int {
        val level = errorCorrection.ordinal
        return numRawDataModules(version) / 8 -
            ECC_CODEWORDS_PER_BLOCK[level][version] * NUM_ERROR_CORRECTION_BLOCKS[level][version]
    }

    private fun getBit(value: Int, index: Int): Boolean = ((value ushr index) and 1) != 0

    private fun reedSolomonMultiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun reedSolomonComputeDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in result.indices) {
                result[j] = reedSolomonMultiply(result[j], root)
                if (j + 1 < result.size) result[j] = result[j] xor result[j + 1]
            }
            root = reedSolomonMultiply(root, 0x02)
        }
        return result
    }

    private fun reedSolomonComputeRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (value in data) {
            val factor = value xor result[0]
            result.copyInto(result, destinationOffset = 0, startIndex = 1)
            result[result.size - 1] = 0
            for (i in result.indices) {
                result[i] = result[i] xor reedSolomonMultiply(divisor[i], factor)
            }
        }
        return result
    }

    private class BitBuffer {
        private val bits = ArrayList<Boolean>()

        val size: Int
            get() = bits.size

        fun append(value: Int, length: Int) {
            for (i in length - 1 downTo 0) bits.add(getBit(value, i))
        }

        fun toBytes(): IntArray {
            val result = IntArray(bits.size / 8)
            bits.forEachIndexed { index, bit ->
                if (bit) result[index ushr 3] = result[index ushr 3] or (1 shl (7 - (index and 7)))
            }
            return result
        }
    }

    private class QrCodeBuilder(
        private val version: Int,
        private val errorCorrection: QrErrorCorrection,
    ) {
        private val size = version * 4 + 17
        private val modules = Array(size) { BooleanArray(size) }
        private val isFunction = Array(size) { BooleanArray(size) }

        fun build(dataCodewords: IntArray): QrCodeMatrix {
            drawFunctionPatterns()
            drawCodewords(addEccAndInterleave(dataCodewords))

            var bestMask = 0
            var minPenalty = Int.MAX_VALUE
            for (mask in 0 until 8) {
                applyMask(mask)
                drawFormatBits(mask)
                val penalty = penaltyScore()
                if (penalty < minPenalty) {
                    bestMask = mask
                    minPenalty = penalty
                }
                applyMask(mask)
            }
            applyMask(bestMask)
            drawFormatBits(bestMask)

            return QrCodeMatrix(version, errorCorrection, bestMask, modules)
        }

        private fun setFunctionModule(x: Int, y: Int, isDark: Boolean) {
            modules[y][x] = isDark
            isFunction[y][x] = true
        }

        private fun drawFunctionPatterns() {
            for (i in 0 until size) {
                setFunctionModule(6, i, i % 2 == 0)
                setFunctionModule(i, 6, i % 2 == 0)
            }

            drawFinderPattern(3, 3)
            drawFinderPattern(size - 4, 3)
            drawFinderPattern(3, size - 4)

            val positions = alignmentPatternPositions()
            val count = positions.size
            for (i in 0 until count) {
                for (j in 0 until count) {
                    val overlapsFinder = (i == 0 && j == 0) || (i == 0 && j == count - 1) || (i == count - 1 && j == 0)
                    if (!overlapsFinder) drawAlignmentPattern(positions[i], positions[j])
                }
            }

            drawFormatBits(0)
            drawVersion()
        }

        private fun drawFormatBits(mask: Int) {
            val data = (errorCorrection.formatBits shl 3) or mask
            var remainder = data
            repeat(10) { remainder = (remainder shl 1) xor ((remainder ushr 9) * 0x537) }
            val bits = ((data shl 10) or remainder) xor 0x5412

            for (i in 0..5) setFunctionModule(8, i, getBit(bits, i))
            setFunctionModule(8, 7, getBit(bits, 6))
            setFunctionModule(8, 8, getBit(bits, 7))
            setFunctionModule(7, 8, getBit(bits, 8))
            for (i in 9 until 15) setFunctionModule(14 - i, 8, getBit(bits, i))

            for (i in 0 until 8) setFunctionModule(size - 1 - i, 8, getBit(bits, i))
            for (i in 8 until 15) setFunctionModule(8, size - 15 + i, getBit(bits, i))
            setFunctionModule(8, size - 8, true)
        }

        private fun drawVersion() {
            if (version < 7) return
            var remainder = version
            repeat(12) { remainder = (remainder shl 1) xor ((remainder ushr 11) * 0x1F25) }
            val bits = (version shl 12) or remainder
            for (i in 0 until 18) {
                val bit = getBit(bits, i)
                val a = size - 11 + i % 3
                val b = i / 3
                setFunctionModule(a, b, bit)
                setFunctionModule(b, a, bit)
            }
        }

        private fun drawFinderPattern(x: Int, y: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val distance = max(abs(dx), abs(dy))
                    val xx = x + dx
                    val yy = y + dy
                    if (xx in 0 until size && yy in 0 until size) {
                        setFunctionModule(xx, yy, distance != 2 && distance != 4)
                    }
                }
            }
        }

        private fun drawAlignmentPattern(x: Int, y: Int) {
            for (dy in -2..2) {
                for (dx in -2..2) {
                    setFunctionModule(x + dx, y + dy, max(abs(dx), abs(dy)) != 1)
                }
            }
        }

        private fun alignmentPatternPositions(): IntArray {
            if (version == 1) return IntArray(0)
            val count = version / 7 + 2
            val step = (version * 8 + count * 3 + 5) / (count * 4 - 4) * 2
            val result = IntArray(count)
            result[0] = 6
            var position = size - 7
            for (i in count - 1 downTo 1) {
                result[i] = position
                position -= step
            }
            return result
        }

        private fun addEccAndInterleave(data: IntArray): IntArray {
            val level = errorCorrection.ordinal
            val numBlocks = NUM_ERROR_CORRECTION_BLOCKS[level][version]
            val blockEccLength = ECC_CODEWORDS_PER_BLOCK[level][version]
            val rawCodewords = numRawDataModules(version) / 8
            val numShortBlocks = numBlocks - rawCodewords % numBlocks
            val shortBlockLength = rawCodewords / numBlocks

            val divisor = reedSolomonComputeDivisor(blockEccLength)
            val blocks = ArrayList<IntArray>(numBlocks)
            var offset = 0
            for (i in 0 until numBlocks) {
                val dataLength = shortBlockLength - blockEccLength + if (i < numShortBlocks) 0 else 1
                val blockData = data.copyOfRange(offset, offset + dataLength)
                offset += dataLength
                val block = blockData.copyOf(shortBlockLength + 1)
                val ecc = reedSolomonComputeRemainder(blockData, divisor)
                ecc.copyInto(block, destinationOffset = block.size - blockEccLength)
                blocks.add(block)
            }

            val result = IntArray(rawCodewords)
            var index = 0
            for (i in blocks[0].indices) {
                for (j in blocks.indices) {
                    if (i != shortBlockLength - blockEccLength || j >= numShortBlocks) {
                        result[index] = blocks[j][i]
                        index++
                    }
                }
            }
            return result
        }

        private fun drawCodewords(data: IntArray) {
            var bitIndex = 0
            var right = size - 1
            while (right >= 1) {
                if (right == 6) right = 5
                for (vertical in 0 until size) {
                    for (j in 0..1) {
                        val x = right - j
                        val upward = ((right + 1) and 2) == 0
                        val y = if (upward) size - 1 - vertical else vertical
                        if (!isFunction[y][x] && bitIndex < data.size * 8) {
                            modules[y][x] = getBit(data[bitIndex ushr 3], 7 - (bitIndex and 7))
                            bitIndex++
                        }
                    }
                }
                right -= 2
            }
        }

        private fun applyMask(mask: Int) {
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val invert = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (x / 3 + y / 2) % 2 == 0
                        5 -> x * y % 2 + x * y % 3 == 0
                        6 -> (x * y % 2 + x * y % 3) % 2 == 0
                        else -> ((x + y) % 2 + x * y % 3) % 2 == 0
                    }
                    if (invert && !isFunction[y][x]) modules[y][x] = !modules[y][x]
                }
            }
        }

        private fun penaltyScore(): Int {
            var result = 0

            for (y in 0 until size) {
                var runColor = false
                var runLength = 0
                val history = IntArray(7)
                for (x in 0 until size) {
                    if (modules[y][x] == runColor) {
                        runLength++
                        if (runLength == 5) result += PENALTY_N1 else if (runLength > 5) result++
                    } else {
                        addRunToHistory(runLength, history)
                        if (!runColor) result += countFinderPatterns(history) * PENALTY_N3
                        runColor = modules[y][x]
                        runLength = 1
                    }
                }
                result += terminateAndCountFinderPatterns(runColor, runLength, history) * PENALTY_N3
            }

            for (x in 0 until size) {
                var runColor = false
                var runLength = 0
                val history = IntArray(7)
                for (y in 0 until size) {
                    if (modules[y][x] == runColor) {
                        runLength++
                        if (runLength == 5) result += PENALTY_N1 else if (runLength > 5) result++
                    } else {
                        addRunToHistory(runLength, history)
                        if (!runColor) result += countFinderPatterns(history) * PENALTY_N3
                        runColor = modules[y][x]
                        runLength = 1
                    }
                }
                result += terminateAndCountFinderPatterns(runColor, runLength, history) * PENALTY_N3
            }

            for (y in 0 until size - 1) {
                for (x in 0 until size - 1) {
                    val color = modules[y][x]
                    if (color == modules[y][x + 1] && color == modules[y + 1][x] && color == modules[y + 1][x + 1]) {
                        result += PENALTY_N2
                    }
                }
            }

            var dark = 0
            modules.forEach { row -> row.forEach { if (it) dark++ } }
            val total = size * size
            val k = (abs(dark * 20 - total * 10) + total - 1) / total - 1
            result += k * PENALTY_N4

            return result
        }

        private fun countFinderPatterns(history: IntArray): Int {
            val n = history[1]
            val core = n > 0 && history[2] == n && history[3] == n * 3 && history[4] == n && history[5] == n
            return (if (core && history[0] >= n * 4 && history[6] >= n) 1 else 0) +
                (if (core && history[6] >= n * 4 && history[0] >= n) 1 else 0)
        }

        private fun terminateAndCountFinderPatterns(runColor: Boolean, runLength: Int, history: IntArray): Int {
            var length = runLength
            if (runColor) {
                addRunToHistory(length, history)
                length = 0
            }
            length += size
            addRunToHistory(length, history)
            return countFinderPatterns(history)
        }

        private fun addRunToHistory(runLength: Int, history: IntArray) {
            var length = runLength
            if (history[0] == 0) length += size
            history.copyInto(history, destinationOffset = 1, startIndex = 0, endIndex = history.size - 1)
            history[0] = length
        }
    }
}
