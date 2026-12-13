package com.radyoyol.app.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.LruCache
import java.io.ByteArrayOutputStream

object StationBadgeHelper {

    private val byteCache = LruCache<String, ByteArray>(250)

    fun createBadgeBytes(name: String, categoryId: String, sizePx: Int = 128): ByteArray {
        val initials = initialsFor(name)
        val cacheKey = "${categoryId}_$initials"
        byteCache.get(cacheKey)?.let { return it }
        val bmp = createBadgeBitmap(name, categoryId, sizePx)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bmp.recycle()
        val bytes = out.toByteArray()
        byteCache.put(cacheKey, bytes)
        return bytes
    }

    fun categoryGradientColors(categoryId: String): Pair<Int, Int> {
        return when (categoryId) {
            "pop" -> Color.parseColor("#1D84FF") to Color.parseColor("#00C6FF")
            "arabesk" -> Color.parseColor("#7B2CBF") to Color.parseColor("#C77DFF")
            "turku" -> Color.parseColor("#0D9488") to Color.parseColor("#2DD4BF")
            "nostalji" -> Color.parseColor("#D97706") to Color.parseColor("#FBBF24")
            "rock" -> Color.parseColor("#DC2626") to Color.parseColor("#F97316")
            "haber_spor" -> Color.parseColor("#0284C7") to Color.parseColor("#38BDF8")
            "klasik_caz" -> Color.parseColor("#4338CA") to Color.parseColor("#818CF8")
            "karadeniz" -> Color.parseColor("#059669") to Color.parseColor("#34D399")
            "yabanci" -> Color.parseColor("#E11D48") to Color.parseColor("#FB7185")
            "dini" -> Color.parseColor("#15803D") to Color.parseColor("#4ADE80")
            else -> Color.parseColor("#1E3A8A") to Color.parseColor("#3B82F6")
        }
    }

    fun initialsFor(name: String): String {
        val cleaned = name.trim()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .trim()
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
            words.size == 1 && words[0].length >= 2 -> words[0].take(2).uppercase()
            words.size == 1 -> words[0].uppercase()
            else -> "FM"
        }
    }

    fun createBadgeBitmap(name: String, categoryId: String, sizePx: Int = 256): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val (startColor, endColor) = categoryGradientColors(categoryId)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                sizePx.toFloat(),
                sizePx.toFloat(),
                startColor,
                endColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        // Subtle inner ring accent
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.03f
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.40f, ringPaint)

        // Centered bold initials
        val initials = initialsFor(name)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textBounds = android.graphics.Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val y = sizePx / 2f - textBounds.exactCenterY()
        canvas.drawText(initials, sizePx / 2f, y, textPaint)

        return bitmap
    }
}
