package com.example.buildtrack

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

/** Lightweight architectural illustration shown before a contractor adds a site cover photo. */
class ConstructionSketchView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun polygon(c: Canvas, color: Int, vararg coords: Float) {
        p.color = color; p.style = Paint.Style.FILL
        val path = Path().apply { moveTo(coords[0], coords[1]); for (i in 2 until coords.size step 2) lineTo(coords[i], coords[i+1]); close() }
        c.drawPath(path,p)
    }
    private fun line(c: Canvas, color: Int, a: Float,b:Float,x:Float,y:Float, width:Float=1.4f) {
        p.color=color;p.strokeWidth=width;p.style=Paint.Style.STROKE;c.drawLine(a,b,x,y,p);p.style=Paint.Style.FILL
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx=width/360f; val sy=height/205f
        if(sx<=0 || sy<=0) return
        canvas.save(); canvas.scale(sx,sy)
        val orange=Color.rgb(253,139,52); val line=Color.rgb(116,112,106)
        // Isometric construction block, built entirely from drawable geometry.
        polygon(canvas,Color.rgb(231,222,207),37f,114f,174f,59f,330f,116f,197f,184f)
        polygon(canvas,Color.rgb(255,250,239),39f,96f,174f,43f,174f,133f,39f,189f)
        polygon(canvas,Color.rgb(248,231,202),174f,43f,326f,94f,326f,183f,174f,133f)
        polygon(canvas,Color.rgb(255,183,89),39f,96f,174f,43f,326f,94f,190f,151f)
        polygon(canvas,Color.rgb(255,222,169),51f,96f,174f,48f,313f,95f,190f,144f)
        polygon(canvas,Color.rgb(243,235,221),58f,102f,174f,58f,303f,100f,189f,148f)
        for (i in 0..4) {
            val yy=111f+i*14f
            line(canvas,line,39f,yy,174f,yy-53f,1.2f)
            line(canvas,line,174f,yy-53f,326f,yy-2f,1.2f)
        }
        for (i in 0..5) {
            val xx=57f+i*25f
            line(canvas,line,xx,89f-i*9.5f,xx,184f-i*9.5f,1.25f)
            val x2=196f+i*23f
            line(canvas,line,x2,52f+i*7.7f,x2,141f+i*7.7f,1.15f)
        }
        for (i in 0..3) {
            val x=74f+i*49f
            polygon(canvas,Color.rgb(119,145,150),x,130f-i*17f,x+24f,121f-i*17f,x+24f,142f-i*17f,x,151f-i*17f)
        }
        // Orange construction marker.
        p.color=orange;canvas.drawCircle(260f,90f,8f,p);p.color=Color.WHITE;canvas.drawCircle(260f,90f,2.4f,p)
        canvas.restore()
    }
}
