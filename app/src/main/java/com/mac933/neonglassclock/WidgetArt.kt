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
            paint.strokeWidth = 8f
            paint.color = Color.argb(48, 150, 30, 255)
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.strokeWidth = 3f
            paint.shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(Color.rgb(205, 20, 255), Color.rgb(80, 65, 255), Color.rgb(20, 205, 255)),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(Color.TRANSPARENT, Color.argb(155, 190, 25, 255), Color.argb(100, 25, 190, 255), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(3f, 1f, w.toFloat() - 3f, 4f), 2f, 2f, paint)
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


    // Reference-inspired vertical neon battery with dynamic charge and optional charging bolt.
    // Portrait neon battery modeled on the supplied reference. Percent fill is dynamic.
    private fun neonReferenceBattery(width: Int, height: Int, percent: Int, charging: Boolean): Bitmap {
        val w = 96
        val h = 144
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = percent.coerceIn(0, 100)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun r(l: Float, t: Float, rr: Float, b: Float) = RectF(l, t, rr, b)
        val cyan = Color.rgb(32, 255, 204)
        val green = Color.rgb(48, 255, 0)
        val body = r(12f, 27f, 84f, 135f)
        val terminal = r(34f, 8f, 62f, 29f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 12f
        paint.color = Color.argb(35, 0, 255, 190)
        c.drawRoundRect(body, 15f, 15f, paint)
        paint.strokeWidth = 7f
        paint.color = Color.argb(75, 0, 255, 180)
        c.drawRoundRect(body, 15f, 15f, paint)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(12f, 27f, 84f, 135f, cyan, Color.rgb(0, 220, 160), Shader.TileMode.CLAMP)
        c.drawRoundRect(body, 15f, 15f, paint)
        paint.shader = null
        val inner = r(20f, 35f, 76f, 127f)
        paint.color = Color.rgb(0, 28, 27)
        c.drawRoundRect(inner, 10f, 10f, paint)
        c.save()
        clipRound(c, inner, 10f)
        val fillTop = inner.bottom - inner.height() * p / 100f
        paint.shader = LinearGradient(inner.left, fillTop, inner.right, inner.bottom, Color.rgb(105, 255, 0), green, Shader.TileMode.CLAMP)
        c.drawRect(inner.left, fillTop, inner.right, inner.bottom, paint)
        paint.shader = null
        c.restore()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = cyan
        c.drawRoundRect(body, 15f, 15f, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(0, 220, 180)
        c.drawRoundRect(terminal, 5f, 5f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.rgb(100, 255, 220)
        c.drawRoundRect(terminal, 5f, 5f, paint)
        if (charging) {
            val bolt = Path().apply {
                moveTo(52f, 57f); lineTo(36f, 86f); lineTo(47f, 83f)
                lineTo(42f, 108f); lineTo(64f, 76f); lineTo(52f, 79f); close()
            }
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            c.drawPath(bolt, paint)
        }
        return bmp
    }

    private fun batteryVariant(width:Int,height:Int,percent:Int,style:Int,color:Int):Bitmap {
        val w=width.coerceAtLeast(1);val h=height.coerceAtLeast(1);val bmp=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val c=Canvas(bmp);val p=percent.coerceIn(0,100);val paint=Paint(Paint.ANTI_ALIAS_FLAG);val v=style-10;val group=v/8;val n=v%8
        val cx=w/2f;val cy=h/2f
        when(group){
            0->{val r=minOf(w,h)*(.28f+(n%3)*.035f);paint.style=Paint.Style.STROKE;paint.strokeWidth=2f+n%3;paint.color=Color.argb(95,220,235,255);c.drawArc(cx-r,cy-r,cx+r,cy+r,-90f,360f,false,paint);paint.color=color;paint.strokeCap=if(n%2==0)Paint.Cap.ROUND else Paint.Cap.SQUARE
                if(n%2==0)c.drawArc(cx-r,cy-r,cx+r,cy+r,-90f,3.6f*p,false,paint) else for(i in 0 until 24)if(i*15f<3.6f*p)c.drawArc(cx-r,cy-r,cx+r,cy+r,-90f+i*15f,10f,false,paint)
                if(n>=4){paint.style=Paint.Style.FILL;paint.color=color;c.drawCircle(cx,cy,3f+n,paint)}}
            1->{val count=5+n;val gap=w*.035f;val bw=(w*.72f-gap*(count-1))/count;val base=h*.84f;val maxH=h*.64f
                for(i in 0 until count){val x=w*.14f+i*(bw+gap);val top=base-maxH*(p/100f)*(.58f+.42f*((i+n)%count+1)/count);paint.style=Paint.Style.FILL;paint.color=Color.argb(45,255,255,255);c.drawRoundRect(RectF(x,h*.18f,x+bw,base),bw/2,bw/2,paint);paint.color=color;c.drawRoundRect(RectF(x,top,x+bw,base),bw/2,bw/2,paint)}}
            2->{val cols=8;val rows=3+n%3;val gx=w*.075f;val gy=h*.16f;val r=minOf(gx,gy)*.27f
                for(y in 0 until rows)for(x in 0 until cols){paint.style=Paint.Style.FILL;paint.color=if(x<kotlin.math.ceil(cols*p/100f).toInt())color else Color.argb(55,220,235,255);val xx=w*.18f+x*gx;val yy=cy-(rows-1)*gy/2f+y*gy
                    when(n%3){0->c.drawCircle(xx,yy,r,paint);1->c.drawRoundRect(RectF(xx-r,yy-r,xx+r,yy+r),2f,2f,paint);else->{val path=Path().apply{moveTo(xx,yy-r);lineTo(xx+r,yy);lineTo(xx,yy+r);lineTo(xx-r,yy);close()};c.drawPath(path,paint)}}}}
            3->{val r=minOf(w,h)*.34f;val path=Path();for(i in 0..5){val a=Math.toRadians((i*60-30).toDouble());val x=cx+kotlin.math.cos(a).toFloat()*r;val y=cy+kotlin.math.sin(a).toFloat()*r;if(i==0)path.moveTo(x,y)else path.lineTo(x,y)};path.close();paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;paint.color=Color.argb(150,230,240,255);c.drawPath(path,paint);paint.strokeWidth=3f+n%3;paint.color=color;c.drawArc(cx-r*.72f,cy-r*.72f,cx+r*.72f,cy+r*.72f,-90f,3.6f*p,false,paint);if(n%2==0){paint.style=Paint.Style.FILL;paint.color=color;c.drawCircle(cx,cy,3f,paint)}}
            else->{val r=RectF(w*.12f,h*.28f,w*.88f,h*.72f);paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;paint.color=Color.argb(150,230,240,255);val radius=if(n%2==0)r.height()/2 else 4f;c.drawRoundRect(r,radius,radius,paint);val inner=RectF(r.left+3,r.top+3,r.right-3,r.bottom-3);c.save();clipRound(c,inner,if(n%2==0)inner.height()/2 else 3f);paint.style=Paint.Style.FILL;paint.color=color;val fill=inner.width()*p/100f
                when(n%4){0->c.drawRect(inner.left,inner.top,inner.left+fill,inner.bottom,paint);1->{val path=Path().apply{moveTo(inner.left,inner.bottom);lineTo(inner.left+fill,inner.bottom);lineTo(inner.left+fill,inner.top+inner.height()*.25f);lineTo(inner.left+fill*.7f,inner.top+inner.height()*.45f);lineTo(inner.left+fill*.4f,inner.top+inner.height()*.2f);lineTo(inner.left,inner.top+inner.height()*.35f);close()};c.drawPath(path,paint)};2->{for(i in 0 until 7){val x=inner.left+i*inner.width()/7;if(x<inner.left+fill)c.drawRoundRect(RectF(x+1,inner.top+2,x+inner.width()/7-1,inner.bottom-2),3f,3f,paint)}};else->{val wave=Path().apply{moveTo(inner.left,inner.bottom);for(i in 0..20){val x=inner.left+fill*i/20f;val y=inner.top+inner.height()*(.5f+.18f*kotlin.math.sin((i*.65+n).toDouble()).toFloat());lineTo(x,y)};lineTo(inner.left+fill,inner.bottom);close()};c.drawPath(wave,paint)}};c.restore()}
        };return bmp
    }
    private fun recolorGradient(source:Bitmap,base:Int,c1:Int,c2:Int,c3:Int,mode:Int):Bitmap {
        if(mode==0)return source
        val out=source.copy(Bitmap.Config.ARGB_8888,true);val w=out.width;val h=out.height;val px=IntArray(w*h);out.getPixels(px,0,w,0,0,w,h)
        fun mix(a:Int,b:Int,t:Float)=Color.rgb((Color.red(a)+(Color.red(b)-Color.red(a))*t).toInt().coerceIn(0,255),(Color.green(a)+(Color.green(b)-Color.green(a))*t).toInt().coerceIn(0,255),(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t).toInt().coerceIn(0,255))
        for(i in px.indices){val q=px[i];if(Color.alpha(q)==0)continue;if(maxOf(kotlin.math.abs(Color.red(q)-Color.red(base)),kotlin.math.abs(Color.green(q)-Color.green(base)),kotlin.math.abs(Color.blue(q)-Color.blue(base)))>8)continue
            val t=(i%w).toFloat()/maxOf(1,w-1);val col=when(mode){1->mix(c1,c2,t);2->if(t<.5f)mix(c1,c2,t*2)else mix(c2,c3,(t-.5f)*2);3->Color.HSVToColor(floatArrayOf(t*360f,1f,1f));else->mix(c1,c2,((i%w)+(i/w)).toFloat()/(w+h))}
            px[i]=Color.argb(Color.alpha(q),Color.red(col),Color.green(col),Color.blue(col))}
        out.setPixels(px,0,w,0,0,w,h);source.recycle();return out
    }
    fun batteryFromMaskColored(source:Bitmap,percent:Int,c1:Int,c2:Int,c3:Int,mode:Int,direction:Int):Bitmap {
        val base=batteryFromMask(source,percent,c1,direction)
        return recolorGradient(base,c1,c1,c2,c3,mode)
    }
    fun batteryColored(width:Int,height:Int,percent:Int,style:Int,c1:Int,c2:Int,c3:Int,mode:Int,charging:Boolean=false):Bitmap {
        if(style==50) return neonReferenceBattery(width,height,percent,charging)
        val base=if(style<10)battery(width,height,percent,style,c1)else batteryVariant(width,height,percent,style.coerceIn(10,49),c1)
        return recolorGradient(base,c1,c1,c2,c3,mode)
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
