package com.mac933.neonglassclock

import android.graphics.*

object WidgetArt {
    fun glass(width: Int, height: Int, color: Int, opacity: Int, radius: Float, border: Boolean): Bitmap {
        val w = width.coerceAtLeast(1); val h = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(1f, 1f, w - 1f, h - 1f)
        val alpha = (opacity.coerceIn(0, 100) * 2.35f).toInt().coerceIn(0, 235)
        val base = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
            Color.argb((alpha * 0.88f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
            Color.argb((alpha * 0.98f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
            Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.shader = null
        if (border) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.argb(150, 66, 220, 255)
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(0f, 0f, w.toFloat(), 0f,
                intArrayOf(Color.TRANSPARENT, Color.argb(170, 72, 220, 255), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(RectF(3f, 1f, w - 3f, 3f), 2f, 2f, paint)
            paint.shader = null
        }
        return bitmap
    }

    fun battery(width: Int, height: Int, percent: Int, style: Int, color: Int): Bitmap {
        val w = width.coerceAtLeast(1); val h = height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = percent.coerceIn(0, 100)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pad = 5f
        val green = color
        fun fillRect(r: RectF, radius: Float = 3f) {
            c.save()
            c.clipPath(Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) })
            val fill = RectF(r.left, r.top, r.left + r.width() * p / 100f, r.bottom)
            paint.style = Paint.Style.FILL
            paint.color = green
            c.drawRoundRect(fill, radius, radius, paint)
            c.restore()
        }
        when (style.coerceIn(0, 9)) {
            0, 2, 8 -> {
                val r = RectF(pad, h*0.18f, w-10f, h*0.82f)
                paint.color = Color.argb(55, 255,255,255); c.drawRoundRect(r, 5f,5f,paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = if(style==2) 3f else 2f
                paint.color = if(style==2) Color.rgb(45,220,255) else Color.WHITE
                c.drawRoundRect(r, 5f,5f,paint)
                paint.style = Paint.Style.FILL
                c.drawRoundRect(RectF(w-9f,h*.36f,w-5f,h*.64f),2f,2f,paint)
                c.save(); c.clipPath(Path().apply { addRoundRect(RectF(pad+3,h*.25f,w-13,h*.75f),2f,2f,Path.Direction.CW) })
                c.drawRect(pad+3,h*.25f,pad+3+(w-16)*p/100f,h*.75f,paint.apply { color=green })
                c.restore()
                if(style==8){paint.style=Paint.Style.STROKE;paint.strokeWidth=1f;paint.color=Color.argb(90,255,255,255);c.drawRoundRect(r,5f,5f,paint)}
            }
            1, 3, 6 -> {
                val r=RectF(pad,h*.30f,w-pad,h*.70f)
                paint.color=Color.argb(45,255,255,255);c.drawRoundRect(r,18f,18f,paint)
                paint.style=Paint.Style.STROKE;paint.strokeWidth=if(style==3)4f else 2f;paint.color=Color.WHITE;c.drawRoundRect(r,18f,18f,paint)
                paint.style=Paint.Style.FILL
                c.save();c.clipPath(Path().apply { addRoundRect(RectF(r.left+2,r.top+2,r.right-2,r.bottom-2),14f,14f,Path.Direction.CW) })
                c.drawRect(r.left+2,r.top+2,r.left+2+(r.width()-4)*p/100f,r.bottom-2,paint.apply{color=green});c.restore()
                if(style==3){for(i in 1..4){paint.color=Color.argb(130,20,20,30);c.drawRect(r.left+r.width()*i/5f-1,r.top,r.left+r.width()*i/5f+1,r.bottom,paint)}}
            }
            4 -> {
                val r=RectF(w*.32f,pad,w*.68f,h-pad)
                paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;paint.color=Color.WHITE;c.drawRoundRect(r,5f,5f,paint)
                paint.style=Paint.Style.FILL;c.drawRoundRect(RectF(w*.43f,1f,w*.57f,5f),2f,2f,paint)
                c.save();c.clipRect(r.left+3,r.top+3,r.right-3,r.bottom-3)
                val top=r.bottom-6-(r.height()-6)*p/100f
                c.drawRect(r.left+3,top,r.right-3,r.bottom-3,paint.apply{color=green});c.restore()
            }
            5 -> {
                val cx=w/2f;val cy=h/2f;val rad=minOf(w,h)*.36f
                paint.style=Paint.Style.STROKE;paint.strokeWidth=5f;paint.color=Color.argb(65,255,255,255);c.drawArc(cx-rad,cy-rad,cx+rad,cy+rad,-90f,360f,false,paint)
                paint.color=green;paint.strokeCap=Paint.Cap.ROUND;c.drawArc(cx-rad,cy-rad,cx+rad,cy+rad,-90f,3.6f*p,false,paint)
            }
            7 -> {
                val r=RectF(pad,h*.42f,w-pad,h*.58f)
                paint.color=Color.argb(80,255,255,255);c.drawRoundRect(r,8f,8f,paint)
                c.drawRoundRect(RectF(r.left,r.top,r.left+r.width()*p/100f,r.bottom),8f,8f,paint.apply{color=green})
                paint.style=Paint.Style.STROKE;paint.strokeWidth=1f;paint.color=Color.WHITE;c.drawRoundRect(r,8f,8f,paint)
            }
            9 -> {
                val r=RectF(pad,h*.22f,w-7f,h*.78f)
                paint.color=Color.argb(45,255,255,255);c.drawRoundRect(r,4f,4f,paint)
                c.save();c.clipPath(Path().apply { addRoundRect(r,4f,4f,Path.Direction.CW) });c.drawRect(r.left,r.top,r.left+r.width()*p/100f,r.bottom,paint.apply{color=green});c.restore()
                paint.style=Paint.Style.FILL;paint.color=Color.WHITE;c.drawRect(w-6f,h*.38f,w-2f,h*.62f,paint)
            }
        }
        return bmp
    }
}
