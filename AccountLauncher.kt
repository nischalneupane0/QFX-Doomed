package local.cinema.lite

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import java.io.File
import java.nio.file.Files

// Each account runs in a separate process, so avoid SharedPreferences caching.
internal fun Activity.nameFile(slot:Int)=File(filesDir,"account-$slot.name")
internal fun Activity.accountLabel(slot:Int)=
    runCatching { nameFile(slot).readText() }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Account $slot"

internal fun Activity.doomedLogo()=ImageView(this).apply {
    setImageResource(resources.getIdentifier("qfx_wordmark","drawable",packageName))
    contentDescription="QFX Doomed"
    scaleType=ImageView.ScaleType.FIT_CENTER
}

private val accountActivities=listOf(
    AccountOne::class.java, AccountTwo::class.java, AccountThree::class.java,
    AccountFour::class.java, AccountFive::class.java, AccountSix::class.java,
    AccountSeven::class.java, AccountEight::class.java, AccountNine::class.java,
    AccountTen::class.java
)

internal fun accountSuffix(slot:Int,generation:Int):String {
    require(slot in 1..10 && generation>=0)
    return "qfx_account_$slot"+if(generation==0) "" else "_$generation"
}

internal fun Activity.accountIntent(slot:Int)=Intent(this,accountActivities[slot-1])
    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
    .putExtra("generation",getSharedPreferences("catalog",Activity.MODE_PRIVATE).getInt("generation.$slot",0))

private fun slotMask(slots:List<Int>)=slots.fold(0){mask,i->mask or (1 shl (i-1))}
private fun selectedSlots(mask:Int,capacity:Int)=(1..capacity).filter { mask and (1 shl (it-1)) != 0 }

private fun removeTree(file:File) {
    // Do not follow symbolic links in browser storage.
    if(!Files.isSymbolicLink(file.toPath()) && file.isDirectory){
        for(child in checkNotNull(file.listFiles()))removeTree(child)
    }
    Files.deleteIfExists(file.toPath())
}

private var removing=false
private var currentLauncher=java.lang.ref.WeakReference<Launcher>(null)

class Launcher:Activity() {
    private val prefs by lazy { getSharedPreferences("catalog",MODE_PRIVATE) }
    private fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    private lateinit var panel:LinearLayout
    private fun activeSlots():List<Int> {
        val oldCount=prefs.getInt("accountSlots",0).coerceIn(0,accountActivities.size)
        val mask=prefs.getInt("activeSlots",(1 shl oldCount)-1)
        return selectedSlots(mask,accountActivities.size)
    }
    private fun saveSlots(slots:List<Int>)=prefs.edit().remove("accountSlots")
        .putInt("activeSlots",slotMask(slots))
    private fun addAccount(slot:Int) {
        if(removing || slot in activeSlots())return
        saveSlots(activeSlots()+slot).apply()
        startActivity(accountIntent(slot).putExtra("newSlot",true))
    }
    private fun confirmRemoval(slot:Int,name:String){
        val dialog=AlertDialog.Builder(this)
            .setTitle("Remove $name?")
            .setMessage("This removes account $slot from this phone, including its saved sign-in and local eSewa details. Your QFX account and tickets will stay with QFX. This cannot be undone.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Remove account"){_,_->removeAccount(slot)}
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xffff9393.toInt())
    }
    private fun removeAccount(slot:Int){
        val active=activeSlots()
        if(removing || slot !in active)return
        removing=true
        render()
        Thread {
            val success=runCatching {
                val generation=prefs.getInt("generation.$slot",0)
                val suffix=accountSuffix(slot,generation)
                // Close just this app's idle WebView process before clearing its files.
                val manager=getSystemService(ActivityManager::class.java)
                fun process()=checkNotNull(manager.runningAppProcesses).firstOrNull {
                    it.uid==android.os.Process.myUid() && it.processName=="$packageName:account$slot"
                }
                process()?.let { target->
                    android.os.Process.killProcess(target.pid)
                    var attempts=0
                    while(process()!=null && attempts++<60)Thread.sleep(50)
                    check(process()==null)
                }
                PaymentNumber(this,slot).clear(removingAccount=true)
                removeTree(File(dataDir,"app_webview_$suffix"))
                removeTree(File(cacheDir,"webview_$suffix"))
                Files.deleteIfExists(nameFile(slot).toPath())
                // A recycled slot always gets a fresh WebView directory.
                check(saveSlots(active-slot).putInt("generation.$slot",generation+1).commit())
            }.isSuccess
            runOnUiThread {
                removing=false
                currentLauncher.get()?.render()
                Toast.makeText(applicationContext,if(success) "Account removed" else
                    "Removal incomplete. Please retry before reusing this account.",Toast.LENGTH_LONG).show()
            }
        }.start()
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
        currentLauncher=java.lang.ref.WeakReference(this)
        render()
    }
    private fun render() {
        if(isDestroyed || isFinishing)return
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
        if(removing){add(caption("Removing account…",18f,-1),24);return}
        val slots=activeSlots()
        val count=slots.size
        add(caption(if(count==0) "Sign in to QFX" else "Your accounts",26f,-1),26)
        if(count==0) add(action("Sign in",true){addAccount(1)},24)
        else {
            add(caption("$count of ${accountActivities.size} accounts",14f,0xffb3bccf.toInt()),6)
            for(slot in slots){
                val first=slot==slots.first()
                val name=accountLabel(slot)
                val row=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
                row.addView(action(name,first){startActivity(accountIntent(slot))},LinearLayout.LayoutParams(0,-2,1f))
                val remove=ImageButton(this).apply {
                    contentDescription="Remove $name, account $slot"
                    setImageResource(resources.getIdentifier("account_delete","drawable",packageName))
                    background=android.graphics.drawable.RippleDrawable(
                        android.content.res.ColorStateList.valueOf(0x44ff9393),GradientDrawable().apply {
                            cornerRadius=dp(16).toFloat();setColor(0xff302029.toInt())
                        },null)
                    setOnClickListener{confirmRemoval(slot,name)}
                }
                row.addView(remove,LinearLayout.LayoutParams(dp(54),dp(58)).apply{marginStart=dp(10)})
                add(row,if(first)24 else 12)
            }
            val free=(1..accountActivities.size).firstOrNull { it !in slots }
            if(free!=null)add(action("+ Add another account",false){addAccount(free)},12)
        }
    }
}
