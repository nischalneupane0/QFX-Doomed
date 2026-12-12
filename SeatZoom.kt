package local.cinema.lite

import android.content.Context
import android.view.*
import android.widget.FrameLayout
import android.widget.ScrollView
import kotlin.math.*

/** A single coordinate system for every row, aisle and price band. */
class SeatZoom(context:Context, private val chart:View, private val page:ScrollView,
               private val onZoom:(Float)->Unit):FrameLayout(context) {
    private val slop=ViewConfiguration.get(context).scaledTouchSlop
    private var fit=1f
    private var zoom=1f
    private var startX=0f
    private var startY=0f
    private var lastX=0f
    private var lastY=0f
    private var dragging=false
    private var multi=false
    private val detector=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(d:ScaleGestureDetector):Boolean {
            scaleBy(d.scaleFactor,d.focusX,d.focusY)
            return true
        }
    }).apply { isQuickScaleEnabled=false }
    init {
        chart.pivotX=0f
        chart.pivotY=0f
        addView(chart, LayoutParams(-2,-2))
        isClickable=true
    }
    override fun onMeasure(w:Int,h:Int) {
        val free=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED)
        chart.measure(free,free)
        val width=MeasureSpec.getSize(w).coerceAtLeast(1)
        val desired=(chart.measuredHeight*min(1f,width.toFloat()/chart.measuredWidth.coerceAtLeast(1))).roundToInt()
        val limit=(resources.displayMetrics.heightPixels*0.52f).roundToInt()
        setMeasuredDimension(width,resolveSize(desired.coerceIn(1,limit.coerceAtLeast(1)),h))
    }
    override fun onLayout(changed:Boolean,l:Int,t:Int,r:Int,b:Int) {
        chart.layout(0,0,chart.measuredWidth,chart.measuredHeight)
        val newFit=minOf(1f,width.toFloat()/chart.width.coerceAtLeast(1),height.toFloat()/chart.height.coerceAtLeast(1))
        if(fit!=newFit || !isLaidOut) {
            fit=newFit
            reset()
        } else {
            position(chart.translationX,chart.translationY)
        }
    }
    private fun position(x:Float,y:Float) {
        fun clamp(v:Float,space:Float)=if(space>=0) space/2 else v.coerceIn(space,0f)
        chart.translationX=clamp(x,width-chart.width*chart.scaleX)
        chart.translationY=clamp(y,height-chart.height*chart.scaleY)
    }
    fun reset() {
        zoom=1f
        chart.scaleX=fit
        chart.scaleY=fit
        position(0f,0f)
        onZoom(zoom)
    }
    fun scaleBy(factor:Float,x:Float=width/2f,y:Float=height/2f) {
        if(!factor.isFinite() || factor<=0f) return
        val next=(zoom*factor).coerceIn(1f,4f)
        val ratio=next/zoom
        zoom=next
        chart.scaleX=fit*zoom
        chart.scaleY=fit*zoom
        position(x+(chart.translationX-x)*ratio,y+(chart.translationY-y)*ratio)
        onZoom(zoom)
    }
    // Intercepting a drag or second finger cancels the chair's pressed state.
    override fun onInterceptTouchEvent(e:MotionEvent)=dragging || multi
    override fun dispatchTouchEvent(e:MotionEvent):Boolean {
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent.requestDisallowInterceptTouchEvent(true)
                dragging=false
                multi=false
                startX=e.rawX;startY=e.rawY
                lastX=e.rawX;lastY=e.rawY
            }
            MotionEvent.ACTION_POINTER_DOWN -> multi=true
            MotionEvent.ACTION_POINTER_UP -> {
                val remaining=if(e.actionIndex==0) 1 else 0
                lastX=e.rawX+e.getX(remaining)-e.x;lastY=e.rawY+e.getY(remaining)-e.y
            }
            MotionEvent.ACTION_MOVE -> if(e.pointerCount==1) {
                if(hypot(e.rawX-startX,e.rawY-startY)>slop) dragging=true
                if(dragging || multi) {
                    val dy=e.rawY-lastY
                    val prev=chart.translationY
                    position(chart.translationX+e.rawX-lastX,prev+dy)
                    // A vertical swipe beyond a chart edge scrolls the page.
                    if(!multi) page.scrollBy(0,(chart.translationY-prev-dy).roundToInt())
                }
                lastX=e.rawX;lastY=e.rawY
            }
        }
        detector.onTouchEvent(e)
        val handled=super.dispatchTouchEvent(e)
        if(e.actionMasked==MotionEvent.ACTION_UP || e.actionMasked==MotionEvent.ACTION_CANCEL)
            parent.requestDisallowInterceptTouchEvent(false)
        return handled
    }
}
