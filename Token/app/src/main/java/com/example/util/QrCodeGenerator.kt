package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.security.MessageDigest

/**
 * Generates a deterministic, crisp QR-style check-in matrix bitmap for a token payload
 * using standard finder patterns, timing patterns, alignment pattern, and SHA-256 encoded modules.
 */
object QrCodeGenerator {
    private const val MODULES = 25

    fun generateBitmap(payload: String, sizePx: Int = 512): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val quietZone = 2
        val total = MODULES + quietZone * 2
        val cell = sizePx.toFloat() / total.toFloat()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1E3D")
            style = Paint.Style.FILL
        }

        val matrix = Array(MODULES) { BooleanArray(MODULES) }
        val reserved = Array(MODULES) { BooleanArray(MODULES) }

        fun drawFinder(row: Int, col: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val rr = row + r
                    val cc = col + c
                    if (rr in 0 until MODULES && cc in 0 until MODULES) {
                        val border = r == 0 || r == 6 || c == 0 || c == 6
                        val center = r in 2..4 && c in 2..4
                        matrix[rr][cc] = border || center
                        reserved[rr][cc] = true
                    }
                }
            }
            // Quiet separator around finder
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = row + r
                    val cc = col + c
                    if (rr in 0 until MODULES && cc in 0 until MODULES && !reserved[rr][cc]) {
                        matrix[rr][cc] = false
                        reserved[rr][cc] = true
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, MODULES - 7)
        drawFinder(MODULES - 7, 0)

        // Timing patterns
        for (i in 8 until MODULES - 8) {
            val dark = i % 2 == 0
            matrix[6][i] = dark
            reserved[6][i] = true
            matrix[i][6] = dark
            reserved[i][6] = true
        }

        // Alignment pattern (Version 2 style at bottom-right)
        val ax = MODULES - 9
        val ay = MODULES - 9
        for (r in 0..4) {
            for (c in 0..4) {
                val border = r == 0 || r == 4 || c == 0 || c == 4
                val center = r == 2 && c == 2
                matrix[ay + r][ax + c] = border || center
                reserved[ay + r][ax + c] = true
            }
        }

        // Fill remaining modules deterministically from chained SHA-256 digest of payload
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = mutableListOf<Byte>()
        var block = payload.toByteArray(Charsets.UTF_8)
        while (bytes.size < 96) {
            block = digest.digest(block)
            bytes.addAll(block.toList())
        }

        var bitIdx = 0
        for (r in 0 until MODULES) {
            for (c in 0 until MODULES) {
                if (!reserved[r][c]) {
                    val b = bytes[(bitIdx / 8) % bytes.size].toInt() and 0xFF
                    val bit = (b shr (bitIdx % 8)) and 1
                    matrix[r][c] = bit == 1
                    bitIdx++
                }
            }
        }

        for (r in 0 until MODULES) {
            for (c in 0 until MODULES) {
                if (matrix[r][c]) {
                    val left = (c + quietZone) * cell
                    val top = (r + quietZone) * cell
                    canvas.drawRect(left, top, left + cell + 0.5f, top + cell + 0.5f, paint)
                }
            }
        }

        return bitmap
    }
}
