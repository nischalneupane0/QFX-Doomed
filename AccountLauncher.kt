package local.cinema.lite

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*

internal fun Activity.doomedLogo()=ImageView(this).apply {
    setImageResource(resources.getIdentifier("qfx_wordmark","drawable",packageName))
    contentDescription="QFX Doomed"
    scaleType=ImageView.ScaleType.FIT_CENTER
}

internal fun Activity.accountIntent(slot:Int) = Intent(this,when(slot) {
    2->AccountTwo::class.java
    3->AccountThree::class.java
    else->AccountOne::class.java
})

class Launcher:Activity() {
    private val prefs by lazy { getSharedPreferences("catalog",MODE_PRIVATE) }
    private fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    private lateinit var panel:LinearLayout
    private fun addAccount(slot:Int) {
        prefs.edit().putInt("accountSlots",maxOf(slot,prefs.getInt("accountSlots",1))).apply()
        startActivity(accountIntent(slot).putExtra("newSlot",true))
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        val scroll=ScrollView(this).apply {
            isFillViewport=true
            setBackgroundColor(0xff0e1119.toInt())
            if(android.os.Build.VERSION.SDK_INT>=30) setOnApplyWindowInsetsListener { v,i ->
                val bars=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
                WindowInsets.CONSUMED
            }
        }
        panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(24),dp(32),dp(24),dp(32))
        }
        scroll.addView(panel)
        setContentView(scroll)
    }
    override fun onResume() {
        super.onResume()
        panel.removeAllViews()
        fun add(v:View,space:Int,h:Int=-2) {
            panel.addView(v,LinearLayout.LayoutParams(-1,if(h<0)h else dp(h)).apply { topMargin=dp(space) })
        }
        fun caption(value:String,size:Float,color:Int)=TextView(this).apply {
            text=value;textSize=size;setTextColor(color);gravity=Gravity.CENTER
        }
        fun action(title:String,primary:Boolean,run:()->Unit)=Button(this).apply {
            text=title;isAllCaps=false;textSize=17f
            setTextColor(if(primary) 0xff101521.toInt() else -1)
            background=GradientDrawable().apply {
                cornerRadius=dp(16).toFloat()
                setColor(if(primary) 0xffffad54.toInt() else 0xff1c2230.toInt())
            }
            minHeight=dp(58)
            setOnClickListener{run()}
        }
        add(doomedLogo(),0,76)
        val count=prefs.getInt("accountSlots",0).coerceIn(0,3)
        add(caption(if(count==0) "Sign in to QFX" else "Your accounts",26f,-1),26)
        if(count==0) add(action("Sign in",true){addAccount(1)},24)
        else {
            for(i in 1..count) add(action("Open account $i",i==1){startActivity(accountIntent(i))},if(i==1)24 else 12)
            if(count<3) add(action("+ Add another account",false){addAccount(count+1)},12)
        }
        add(caption("Sign-in is handled by www.qfxcinemas.com",14f,0xffb3bccf.toInt()),24)
    }
}
