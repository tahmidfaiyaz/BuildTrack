package com.example.buildtrack

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.max

/** Small, dependency-free analytics chart. Values come from the project's Firestore data. */
class DecisionChartView(context:Context, private val values:List<Pair<String,Double>>,private val suffix:String=""):View(context){
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors=intArrayOf(Color.rgb(250,107,17),Color.rgb(239,180,55),Color.rgb(188,81,36),Color.rgb(111,157,105))
    init{minimumHeight=UiKit.dp(context,150);contentDescription=values.joinToString{ "${it.first}: ${it.second.toLong()}$suffix" }}
    override fun onDraw(canvas:Canvas){super.onDraw(canvas)
        if(values.isEmpty())return
        val d=resources.displayMetrics.density;val top=24*d;val bottom=height-34*d;val available=(bottom-top).coerceAtLeast(1f)
        val cell=width.toFloat()/values.size;val maxValue=max(1.0,values.maxOf{it.second})
        paint.strokeWidth=d;paint.color=Color.rgb(225,223,219);canvas.drawLine(0f,bottom,width.toFloat(),bottom,paint)
        values.forEachIndexed{i,(label,value)->
            val x=cell*(i+.5f);val h=(value.coerceAtLeast(0.0)/maxValue*available).toFloat();val half=(cell*.28f).coerceAtMost(28*d)
            paint.color=colors[i%colors.size];canvas.drawRoundRect(RectF(x-half,bottom-h,x+half,bottom),6*d,6*d,paint)
            paint.textAlign=Paint.Align.CENTER;paint.textSize=11*d;paint.color=Color.rgb(47,40,34)
            val text=if(value>=1000 && suffix!="%") "${(value/1000).toLong()}k$suffix" else "${value.toLong()}$suffix"
            canvas.drawText(text,x,(bottom-h-5*d).coerceAtLeast(12*d),paint)
            paint.color=Color.rgb(100,95,90);canvas.drawText(label,x,bottom+17*d,paint)
        }
    }
}
