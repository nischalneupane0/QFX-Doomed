package local.cinema.lite

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.text.InputType
import android.util.AtomicFile
import android.view.*
import android.view.inputmethod.EditorInfo
import android.widget.*
import java.io.File
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

// Both the vault and the account chooser run in the main process.
private val vaultLock=Any()
internal fun Activity.clearVault(slot:Int)=synchronized(vaultLock){
    require(slot in 1..10)
    val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val alias="qfx.vault.$slot"
    if(store.containsAlias(alias))store.deleteEntry(alias)
    val record=AtomicFile(File(noBackupFilesDir,"vault-$slot.bin"))
    record.delete()
    check(!record.baseFile.exists() && !store.containsAlias(alias))
}

// A native screen, separate from the checkout WebView. No JavaScript or clipboard bridge.
class AccountVault:Activity() {
    private val slot by lazy { intent.getIntExtra("slot",0) }
    private val file by lazy { AtomicFile(File(noBackupFilesDir,"vault-$slot.bin")) }
    private val alias get()="qfx.vault.$slot"
    private lateinit var panel:LinearLayout
    private var secret:ByteArray?=null
    private val close=Runnable { finish() }
    private val amber=0xffffad54.toInt()
    private val ink=0xff101521.toInt()
    private fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    private fun shape(color:Int)=GradientDrawable().apply {
        setColor(color);cornerRadius=dp(14).toFloat()
    }
    private fun add(v:View,space:Int=12) {
        v.isSaveEnabled=false
        panel.addView(v,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(space) })
    }
    private fun caption(value:String,size:Float=15f,color:Int=0xffc4cee0.toInt())=TextView(this).apply {
        text=value;textSize=size;setTextColor(color)
        add(this)
    }
    private fun action(value:String,primary:Boolean=false,block:()->Unit)=Button(this).apply {
        text=value;isAllCaps=false;textSize=16f;minHeight=dp(50)
        background=shape(if(primary) amber else 0xff283347.toInt())
        setTextColor(if(primary) ink else -1)
        filterTouchesWhenObscured=true
        setOnClickListener { block() }
        add(this)
    }
    private fun field(title:String,numeric:Boolean=false):EditText {
        val label=caption(title)
        return EditText(this).apply {
            id=View.generateViewId();label.labelFor=id
            inputType=if(numeric) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions=EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            setSingleLine();isLongClickable=false;filterTouchesWhenObscured=true
            setTextColor(-1);textSize=17f;minHeight=dp(50)
            background=shape(0xff1e2839.toInt());setPadding(dp(14),0,dp(14),0)
            add(this,6)
        }
    }
    private fun keyStore()=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun crypto(create:Boolean):VaultCrypto {
        val existing=keyStore().getKey(alias,null) as? SecretKey
        val key=existing ?: run {
            check(create)
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256,"AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN)
                    .setKeySize(256).setDigests(KeyProperties.DIGEST_SHA256).build())
            }.generateKey()
        }
        return VaultCrypto(slot,key)
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(slot !in 1..10 || state!=null){finish();return}
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(22),dp(28),dp(22),dp(32))
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            if(android.os.Build.VERSION.SDK_INT>=29)
                importantForContentCapture=View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        val scroll=ScrollView(this).apply {
            setBackgroundColor(0xff0e1119.toInt())
            if(android.os.Build.VERSION.SDK_INT>=30)setOnApplyWindowInsetsListener { v,i ->
                val pad=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or WindowInsets.Type.displayCutout())
                v.setPadding(pad.left,pad.top,pad.right,pad.bottom)
                WindowInsets.CONSUMED
            }
            addView(panel)
        }
        setContentView(scroll)
        val creating=!file.baseFile.exists()
        heading()
        val fill=!creating && intent.getBooleanExtra("fillUsername",false)
        caption(if(creating) "Private storage on this phone only. Choose a unique vault passphrase of at least 12 characters. It cannot be recovered. Never use your mPIN as the passphrase."
            else if(fill) "Unlock to fill only your username at epay.esewa.com.np. Your mPIN stays in the vault."
            else "Enter this account’s vault passphrase to view or remove the saved details.")
        val user=if(creating) field("eSewa username") else null
        val pin=if(creating) field("eSewa mPIN",true) else null
        val password=field("Vault passphrase")
        val repeat=if(creating) field("Confirm passphrase") else null
        val status=caption("",14f,amber)
        lateinit var submit:Button
        submit=action(if(creating) "Save privately" else if(fill) "Unlock and fill username" else "Unlock",true){
            val pass=CharArray(password.length())
            password.text.getChars(0,pass.size,pass,0)
            val problem=when {
                creating && (user!!.text.isBlank() || pin!!.text.isBlank())->"Enter both eSewa details."
                creating && (pass.size<12 || pass.all { it.isWhitespace() })->"Use at least 12 characters."
                creating && !android.text.TextUtils.equals(password.text,repeat!!.text)->"Passphrases do not match."
                pass.isEmpty()->"Enter the vault passphrase."
                else->null
            }
            if(problem!=null){pass.fill('\u0000');status.text=problem;return@action}
            val data=if(creating) (user!!.text.toString().trim()+"\n"+pin!!.text).toByteArray() else null
            listOfNotNull(user,pin,password,repeat).forEach { it.text.clear();it.isEnabled=false }
            submit.isEnabled=false;status.text=if(creating) "Saving…" else "Unlocking…"
            Thread {
                val result=runCatching { synchronized(vaultLock) {
                    check(!isFinishing && !isDestroyed)
                    val vault=crypto(creating)
                    if(data==null) vault.open(pass,file.readFully())
                    else {
                        val encrypted=vault.seal(pass,data)
                        val stream=file.startWrite()
                        try { stream.write(encrypted);file.finishWrite(stream) }
                        catch(e:Exception){file.failWrite(stream);throw e}
                        check(file.readFully().contentEquals(encrypted))
                        null
                    }
                } }
                pass.fill('\u0000');data?.fill(0)
                runOnUiThread {
                    val bytes=result.getOrNull()
                    if(isFinishing || isDestroyed){bytes?.fill(0);return@runOnUiThread}
                    if(result.isFailure){
                        status.text=if(creating) "Could not save the vault." else "Could not unlock. Check your passphrase."
                        listOfNotNull(user,pin,password,repeat).forEach { it.isEnabled=true }
                        submit.isEnabled=true
                    } else if(bytes!=null && fill){
                        val end=bytes.indexOf(10.toByte())
                        if(end>0)setResult(RESULT_OK,android.content.Intent().putExtra("username",String(bytes,0,end,Charsets.UTF_8)))
                        bytes.fill(0)
                        finish()
                    } else if(bytes!=null) showRecord(bytes)
                    else {Toast.makeText(this,"Saved and locked",Toast.LENGTH_SHORT).show();finish()}
                }
            }.start()
        }
        action("Close"){finish()}
    }
    private fun heading(){
        caption("ACCOUNT $slot",13f,amber)
        caption("eSewa vault",26f,-1)
        caption(accountLabel(slot),17f,-1)
    }
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun showRecord(bytes:ByteArray){
        secret=bytes
        panel.removeAllViews();heading()
        caption("Locks after 30 seconds or when you leave. Details stay in this account slot until deleted.")
        val split=bytes.indexOf(10.toByte())
        if(split<0){finish();return}
        fun masked(title:String,start:Int,length:Int){
            caption(title)
            val value=caption("••••••",21f,-1)
            val button=action("Hold to show $title"){}
            button.setOnTouchListener { v,event ->
                when(event.actionMasked){
                    MotionEvent.ACTION_DOWN -> {
                        value.text=secret?.let { String(it,start,length,Charsets.UTF_8) }
                        v.isPressed=true
                    }
                    MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_OUTSIDE -> {
                        value.text="••••••";v.isPressed=false
                    }
                }
                true
            }
        }
        masked("username",0,split)
        masked("mPIN",split+1,bytes.size-split-1)
        action("Lock and close",true){finish()}
        val delete=action("Delete saved details"){}
        delete.setOnClickListener {
            delete.text="Confirm permanent deletion"
            delete.setOnClickListener {
                val removed=runCatching { clearVault(slot) }.isSuccess
                Toast.makeText(this,if(removed) "Details deleted" else "Could not completely delete vault",Toast.LENGTH_SHORT).show()
                finish()
            }
        }
        panel.postDelayed(close,30000)
    }
    override fun onPause(){
        secret?.fill(0);secret=null
        if(::panel.isInitialized){
            panel.removeCallbacks(close)
            panel.visibility=View.INVISIBLE
            for(i in 0 until panel.childCount)(panel.getChildAt(i) as? TextView)?.text=""
        }
        super.onPause()
        finish()
    }
}
