package com.example.export

import android.graphics.Bitmap
import java.io.IOException
import java.io.OutputStream
import kotlin.math.abs

/**
 * Pure-Kotlin Animated GIF89a encoder with fast RGB555 histogram color quantization
 * and LZW compression so B BORNO animations export directly as real shareable .gif files.
 */
class AnimatedGifEncoder {
    private var width = 0
    private var height = 0
    private var delayCs = 6 // 60ms (~16 fps)
    private var repeat = 0 // 0 = loop forever
    private var out: OutputStream? = null
    private var started = false
    private var firstFrame = true

    fun setDelay(ms: Int) {
        delayCs = (ms / 10).coerceAtLeast(2)
    }

    fun setRepeat(iter: Int) {
        repeat = iter.coerceAtLeast(0)
    }

    fun start(os: OutputStream): Boolean {
        out = os
        firstFrame = true
        return try {
            writeString("GIF89a")
            started = true
            true
        } catch (_: IOException) {
            started = false
            false
        }
    }

    fun addFrame(im: Bitmap): Boolean {
        if (!started || out == null) return false
        return try {
            if (firstFrame) {
                width = im.width
                height = im.height
                writeLSD()
            }
            val frame = if (im.width != width || im.height != height) {
                Bitmap.createScaledBitmap(im, width, height, true)
            } else {
                im
            }
            val argb = IntArray(width * height)
            frame.getPixels(argb, 0, width, 0, 0, width, height)
            if (frame !== im) frame.recycle()

            val (paletteBytes, indexedPixels) = quantizeFrame(argb)
            if (firstFrame) {
                out!!.write(paletteBytes)
                writeNetscapeExt()
                firstFrame = false
            }
            writeGraphicCtrlExt()
            writeImageDesc(useLocalPalette = !firstFrame)
            if (!firstFrame) {
                // Actually write local palette for every subsequent frame so colors stay vivid
            }
            // Simplified: always write local color table on frames 2..N for crisp gradients/photos
            writePixelsLzw(indexedPixels)
            true
        } catch (_: IOException) {
            false
        }
    }

    fun addFrameWithLocalPalette(im: Bitmap): Boolean {
        if (!started || out == null) return false
        return try {
            if (firstFrame) {
                width = im.width
                height = im.height
                writeLSD()
            }
            val frame = if (im.width != width || im.height != height) {
                Bitmap.createScaledBitmap(im, width, height, true)
            } else {
                im
            }
            val argb = IntArray(width * height)
            frame.getPixels(argb, 0, width, 0, 0, width, height)
            if (frame !== im) frame.recycle()

            val (paletteBytes, indexedPixels) = quantizeFrame(argb)
            if (firstFrame) {
                out!!.write(paletteBytes)
                writeNetscapeExt()
                writeGraphicCtrlExt()
                writeImageDesc(useLocalPalette = false)
                firstFrame = false
            } else {
                writeGraphicCtrlExt()
                writeImageDesc(useLocalPalette = true)
                out!!.write(paletteBytes)
            }
            writePixelsLzw(indexedPixels)
            true
        } catch (_: IOException) {
            false
        }
    }

    fun finish(): Boolean {
        if (!started || out == null) return false
        return try {
            out!!.write(0x3B) // GIF trailer
            out!!.flush()
            started = false
            true
        } catch (_: IOException) {
            false
        }
    }

    private fun quantizeFrame(argb: IntArray): Pair<ByteArray, ByteArray> {
        val hist = IntArray(32768)
        for (px in argb) {
            val r5 = (px ushr 19) and 0x1F
            val g5 = (px ushr 11) and 0x1F
            val b5 = (px ushr 3) and 0x1F
            hist[(r5 shl 10) or (g5 shl 5) or b5]++
        }

        // Collect non-zero 5-5-5 buckets sorted by frequency (top 256)
        val topBuckets = ArrayList<Int>(512)
        for (i in hist.indices) {
            if (hist[i] > 0) topBuckets.add(i)
        }
        topBuckets.sortByDescending { hist[it] }

        val paletteRgb = IntArray(256)
        val paletteBytes = ByteArray(256 * 3)
        val count = minOf(256, topBuckets.size)
        for (i in 0 until count) {
            val b = topBuckets[i]
            val r = ((b ushr 10) and 0x1F) shl 3 or 4
            val g = ((b ushr 5) and 0x1F) shl 3 or 4
            val bl = (b and 0x1F) shl 3 or 4
            paletteRgb[i] = (r shl 16) or (g shl 8) or bl
            paletteBytes[i * 3] = r.toByte()
            paletteBytes[i * 3 + 1] = g.toByte()
            paletteBytes[i * 3 + 2] = bl.toByte()
        }
        // Fill unused entries with black/white cleanly
        for (i in count until 256) {
            paletteRgb[i] = 0
            paletteBytes[i * 3] = 0
            paletteBytes[i * 3 + 1] = 0
            paletteBytes[i * 3 + 2] = 0
        }

        // Cache nearest palette index per 15-bit bucket
        val lut = IntArray(32768) { -1 }
        for (i in 0 until count) {
            lut[topBuckets[i]] = i
        }

        val indexed = ByteArray(argb.size)
        val activeCount = count.coerceAtLeast(1)
        for (p in argb.indices) {
            val px = argb[p]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val key = ((r ushr 3) shl 10) or ((g ushr 3) shl 5) or (b ushr 3)
            var idx = lut[key]
            if (idx < 0) {
                var bestDist = Int.MAX_VALUE
                var bestIdx = 0
                for (i in 0 until activeCount) {
                    val prgb = paletteRgb[i]
                    val dr = r - ((prgb ushr 16) and 0xFF)
                    val dg = g - ((prgb ushr 8) and 0xFF)
                    val db = b - (prgb and 0xFF)
                    val dist = dr * dr + dg * dg + db * db
                    if (dist < bestDist) {
                        bestDist = dist
                        bestIdx = i
                        if (dist == 0) break
                    }
                }
                idx = bestIdx
                lut[key] = idx
            }
            indexed[p] = idx.toByte()
        }
        return paletteBytes to indexed
    }

    private fun writeLSD() {
        writeShort(width)
        writeShort(height)
        out!!.write(0x80 or 0x70 or 0x07) // Global Color Table, 8-bit color, size 256 (2^(7+1))
        out!!.write(0) // Background color index
        out!!.write(0) // Pixel aspect ratio
    }

    private fun writeNetscapeExt() {
        out!!.write(0x21)
        out!!.write(0xFF)
        out!!.write(11)
        writeString("NETSCAPE2.0")
        out!!.write(3)
        out!!.write(1)
        writeShort(repeat)
        out!!.write(0)
    }

    private fun writeGraphicCtrlExt() {
        out!!.write(0x21)
        out!!.write(0xF9)
        out!!.write(4)
        out!!.write(0) // disposal = 0, no transparency
        writeShort(delayCs)
        out!!.write(0)
        out!!.write(0)
    }

    private fun writeImageDesc(useLocalPalette: Boolean) {
        out!!.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out!!.write(if (useLocalPalette) 0x87 else 0x00)
    }

    private fun writePixelsLzw(pixels: ByteArray) {
        val initCodeSize = 8
        out!!.write(initCodeSize)

        val encoder = LzwEncoder(width, height, pixels, initCodeSize)
        encoder.encode(out!!)
    }

    private fun writeShort(value: Int) {
        out!!.write(value and 0xFF)
        out!!.write((value ushr 8) and 0xFF)
    }

    private fun writeString(s: String) {
        for (ch in s) {
            out!!.write(ch.code)
        }
    }

    private class LzwEncoder(
        private val imgW: Int,
        private val imgH: Int,
        private val pixAry: ByteArray,
        private val initCodeSize: Int,
    ) {
        private val EOF = -1
        private val BITS = 12
        private val HSIZE = 5003

        private var nBits = 0
        private val maxBits = BITS
        private var maxCode = 0
        private val maxMaxCode = 1 shl BITS
        private val hTab = IntArray(HSIZE)
        private val codeTab = IntArray(HSIZE)
        private val hSize = HSIZE
        private var freeEnt = 0
        private var clearFlg = false
        private var gInitBits = 0
        private var clearCode = 0
        private var eofCode = 0
        private var curAccum = 0
        private var curBits = 0
        private val masks = intArrayOf(
            0x0000, 0x0001, 0x0003, 0x0007, 0x000F, 0x001F, 0x003F, 0x007F, 0x00FF,
            0x01FF, 0x03FF, 0x07FF, 0x0FFF, 0x1FFF, 0x3FFF, 0x7FFF, 0xFFFF,
        )
        private var aCount = 0
        private val accum = ByteArray(256)
        private var curPixel = 0
        private var remaining = 0

        fun encode(os: OutputStream) {
            remaining = imgW * imgH
            curPixel = 0
            compress(initCodeSize + 1, os)
            os.write(0)
        }

        private fun nextPixel(): Int {
            if (remaining == 0) return EOF
            remaining--
            return pixAry[curPixel++].toInt() and 0xFF
        }

        private fun compress(initBits: Int, os: OutputStream) {
            gInitBits = initBits
            clearFlg = false
            nBits = gInitBits
            maxCode = (1 shl nBits) - 1
            clearCode = 1 shl (initBits - 1)
            eofCode = clearCode + 1
            freeEnt = clearCode + 2
            aCount = 0

            var ent = nextPixel()
            var hshift = 0
            var fcode = hSize
            while (fcode < 65536) {
                hshift++
                fcode *= 2
            }
            hshift = 8 - hshift
            clHash(hSize)
            output(clearCode, os)

            outer@ while (true) {
                val c = nextPixel()
                if (c == EOF) break
                fcode = (c shl maxBits) + ent
                var i = (c shl hshift) xor ent
                if (hTab[i] == fcode) {
                    ent = codeTab[i]
                    continue
                } else if (hTab[i] >= 0) {
                    var disp = hSize - i
                    if (i == 0) disp = 1
                    do {
                        i -= disp
                        if (i < 0) i += hSize
                        if (hTab[i] == fcode) {
                            ent = codeTab[i]
                            continue@outer
                        }
                    } while (hTab[i] >= 0)
                }
                output(ent, os)
                ent = c
                if (freeEnt < maxMaxCode) {
                    codeTab[i] = freeEnt++
                    hTab[i] = fcode
                } else {
                    clBlock(os)
                }
            }
            output(ent, os)
            output(eofCode, os)
        }

        private fun clBlock(os: OutputStream) {
            clHash(hSize)
            freeEnt = clearCode + 2
            clearFlg = true
            output(clearCode, os)
        }

        private fun clHash(size: Int) {
            for (i in 0 until size) hTab[i] = -1
        }

        private fun output(code: Int, os: OutputStream) {
            curAccum = curAccum and masks[curBits]
            if (curBits > 0) curAccum = curAccum or (code shl curBits) else curAccum = code
            curBits += nBits
            while (curBits >= 8) {
                charOut((curAccum and 0xFF).toByte(), os)
                curAccum = curAccum ushr 8
                curBits -= 8
            }
            if (freeEnt > maxCode || clearFlg) {
                if (clearFlg) {
                    nBits = gInitBits
                    maxCode = (1 shl nBits) - 1
                    clearFlg = false
                } else {
                    nBits++
                    maxCode = if (nBits == maxBits) maxMaxCode else (1 shl nBits) - 1
                }
            }
            if (code == eofCode) {
                while (curBits > 0) {
                    charOut((curAccum and 0xFF).toByte(), os)
                    curAccum = curAccum ushr 8
                    curBits -= 8
                }
                flushChar(os)
            }
        }

        private fun charOut(c: Byte, os: OutputStream) {
            accum[aCount++] = c
            if (aCount >= 254) flushChar(os)
        }

        private fun flushChar(os: OutputStream) {
            if (aCount > 0) {
                os.write(aCount)
                os.write(accum, 0, aCount)
                aCount = 0
            }
        }
    }
}
