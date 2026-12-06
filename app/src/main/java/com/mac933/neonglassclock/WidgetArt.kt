package com.mac933.neonglassclock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader

object WidgetArt {
    private fun clipRound(canvas: Canvas, rect: RectF, radius: Float) {
        val path = Path()
        path.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.clipPath(path)
    }

    fun glass(width: Int, height: Int, color: Int, opacity: Int, radius: Float, border: Boolean): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(1f, 1f, w.toFloat() - 1f, h.toFloat() - 1f)
        val alpha = (opacity.coerceIn(0, 100) * 2.35f).toInt().coerceIn(0, 235)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            Color.argb((alpha * 0.88f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
            Color.argb((alpha * 0.98f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.shader = null
        if (border) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.argb(150, 66, 220, 255)
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(Color.TRANSPARENT, Color.argb(170, 72, 220, 255), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(3f, 1f, w.toFloat() - 3f, 3f), 2f, 2f, paint)
        }
        return bitmap
    }

    fun batteryFromMask(source: Bitmap, percent: Int, fillColor: Int, direction: Int = 0): Bitmap {
        val width = 144
        val height = 96
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val scale = minOf(width.toFloat() / source.width, height.toFloat() / source.height)
        val drawWidth = source.width * scale
        val drawHeight = source.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        val destination = RectF(left, top, left + drawWidth, top + drawHeight)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = android.graphics.PorterDuffColorFilter(Color.rgb(45, 50, 68), android.graphics.PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, null, destination, paint)
        canvas.save()
        val fraction = percent.coerceIn(0, 100) / 100f
        when (direction.coerceIn(0, 3)) {
            0 -> canvas.clipRect(0f, 0f, width * fraction, height.toFloat()) // left to right
            1 -> canvas.clipRect(width * (1f - fraction), 0f, width.toFloat(), height.toFloat()) // right to left
            2 -> canvas.clipRect(0f, height * (1f - fraction), width.toFloat(), height.toFloat()) // bottom to top
            else -> canvas.clipRect(0f, 0f, width.toFloat(), height * fraction) // top to bottom
        }
        paint.colorFilter = android.graphics.PorterDuffColorFilter(fillColor, android.graphics.PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, null, destination, paint)
        canvas.restore()
        return output
    }

    fun battery(width: Int, height: Int, percent: Int, style: Int, color: Int): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = percent.coerceIn(0, 100)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pad = 5f
        val fillColor = color
        when (style.coerceIn(0, 9)) {
            0, 2, 8 -> {
                val r = RectF(pad, h * 0.18f, w.toFloat() - 10f, h * 0.82f)
                paint.color = Color.argb(55, 255, 255, 255)
                canvas.drawRoundRect(r, 5f, 5f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = if (style == 2) 3f else 2f
                paint.color = if (style == 2) Color.rgb(45, 220, 255) else Color.WHITE
                canvas.drawRoundRect(r, 5f, 5f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(RectF(w.toFloat() - 9f, h * 0.36f, w.toFloat() - 5f, h * 0.64f), 2f, 2f, paint)
                val inner = RectF(pad + 3f, h * 0.25f, w.toFloat() - 13f, h * 0.75f)
                canvas.save()
                clipRound(canvas, inner, 2f)
                paint.color = fillColor
                canvas.drawRect(inner.left, inner.top, inner.left + inner.width() * p / 100f, inner.bottom, paint)
                canvas.restore()
                if (style == 8) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 1f
                    paint.color = Color.argb(90, 255, 255, 255)
                    canvas.drawRoundRect(r, 5f, 5f, paint)
                }
            }
            1, 3, 6 -> {
                val r = RectF(pad, h * 0.30f, w.toFloat() - pad, h * 0.70f)
                paint.color = Color.argb(45, 255, 255, 255)
                canvas.drawRoundRect(r, 18f, 18f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = if (style == 3) 4f else 2f
                paint.color = Color.WHITE
                canvas.drawRoundRect(r, 18f, 18f, paint)
                paint.style = Paint.Style.FILL
                val inner = RectF(r.left + 2f, r.top + 2f, r.right - 2f, r.bottom - 2f)
                canvas.save()
                clipRound(canvas, inner, 14f)
                paint.color = fillColor
                canvas.drawRect(inner.left, inner.top, inner.left + inner.width() * p / 100f, inner.bottom, paint)
                canvas.restore()
                if (style == 3) {
                    for (i in 1..4) {
                        paint.color = Color.argb(130, 20, 20, 30)
                        val x = r.left + r.width() * i / 5f
                        canvas.drawRect(x - 1f, r.top, x + 1f, r.bottom, paint)
                    }
                }
            }
            4 -> {
                val r = RectF(w * 0.32f, pad, w * 0.68f, h.toFloat() - pad)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.WHITE
                canvas.drawRoundRect(r, 5f, 5f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(RectF(w * 0.43f, 1f, w * 0.57f, 5f), 2f, 2f, paint)
                canvas.save()
                canvas.clipRect(r.left + 3f, r.top + 3f, r.right - 3f, r.bottom - 3f)
                val top = r.bottom - 6f - (r.height() - 6f) * p / 100f
                paint.color = fillColor
                canvas.drawRect(r.left + 3f, top, r.right - 3f, r.bottom - 3f, paint)
                canvas.restore()
            }
            5 -> {
                val cx = w / 2f
                val cy = h / 2f
                val rad = minOf(w, h) * 0.36f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = Color.argb(65, 255, 255, 255)
                canvas.drawArc(cx-rad, cy-rad, cx+rad, cy+rad, -90f, 360f, false, paint)
                paint.color = fillColor
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawArc(cx-rad, cy-rad, cx+rad, cy+rad, -90f, 3.6f*p, false, paint)
            }
            7 -> {
                val r = RectF(pad, h * 0.42f, w.toFloat() - pad, h * 0.58f)
                paint.color = Color.argb(80, 255, 255, 255)
                canvas.drawRoundRect(r, 8f, 8f, paint)
                paint.color = fillColor
                canvas.drawRoundRect(RectF(r.left, r.top, r.left + r.width() * p / 100f, r.bottom), 8f, 8f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1f
                paint.color = Color.WHITE
                canvas.drawRoundRect(r, 8f, 8f, paint)
            }
            9 -> {
                val r = RectF(pad, h * 0.22f, w.toFloat() - 7f, h * 0.78f)
                paint.color = Color.argb(45, 255, 255, 255)
                canvas.drawRoundRect(r, 4f, 4f, paint)
                canvas.save()
                clipRound(canvas, r, 4f)
                paint.color = fillColor
                canvas.drawRect(r.left, r.top, r.left + r.width() * p / 100f, r.bottom, paint)
                canvas.restore()
                paint.color = Color.WHITE
                canvas.drawRect(w.toFloat() - 6f, h * 0.38f, w.toFloat() - 2f, h * 0.62f, paint)
            }
        }
        return bmp
    }
}
