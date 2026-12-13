package local.cinema.lite

import android.app.Activity
import android.app.AlertDialog
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.text.InputType
import android.util.AtomicFile
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class PaymentNumber(private val owner:Activity,private val slot:Int){
    init { require(slot in 1..10) }
    private val alias="qfx.number.$slot"
    private val file=AtomicFile(File(owner.noBackupFilesDir,"number-$slot.bin"))
    private fun store()=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun key(create:Boolean):SecretKey {
        val existing=store().getKey(alias,null) as? SecretKey
        if(existing!=null)return existing
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    fun load():String? {
        if(!file.baseFile.exists())return null
        val bytes=file.readFully()
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,bytes,0,12))
        return String(cipher.doFinal(bytes,12,bytes.size-12),Charsets.UTF_8)
    }
    private fun save(number:String){
        require(number.matches(Regex("[0-9]{10}")))
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key(true))
        check(cipher.iv.size==12)
        val encrypted=cipher.iv+cipher.doFinal(number.toByteArray())
        val stream=file.startWrite()
        try { stream.write(encrypted);file.finishWrite(stream) }
        catch(e:Exception){file.failWrite(stream);throw e}
        check(load()==number)
    }
    fun clear(removingAccount:Boolean=false){
        val keys=store()
        if(keys.containsAlias(alias))keys.deleteEntry(alias)
        file.delete()
        check(!file.baseFile.exists() && !keys.containsAlias(alias))
        if(removingAccount){
            // Retire any pre-4.14 encrypted record only on confirmed account removal.
            val oldAlias="qfx.vault.$slot"
            if(keys.containsAlias(oldAlias))keys.deleteEntry(oldAlias)
            val legacy=AtomicFile(File(owner.noBackupFilesDir,"vault-$slot.bin"))
            legacy.delete()
            check(!legacy.baseFile.exists() && !keys.containsAlias(oldAlias))
        }
    }
    fun configure(changed:(String?)->Unit){
        val input=EditText(owner).apply {
            hint="10-digit mobile number"
            inputType=InputType.TYPE_CLASS_PHONE
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
            isSaveEnabled=false
        }
        val dialog=AlertDialog.Builder(owner)
            .setTitle("eSewa ID")
            .setMessage("Auto-fill this number on eSewa for "+owner.accountLabel(slot)+". Anyone using this account can see it at checkout.")
            .setView(input)
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save",null)
        if(file.baseFile.exists())dialog.setNeutralButton("Forget"){_,_->
            runCatching { clear();changed(null) }.onFailure {
                Toast.makeText(owner,"Could not remove number",Toast.LENGTH_SHORT).show()
            }
        }
        val prompt=dialog.create()
        prompt.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        prompt.show()
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val number=input.text.toString().replace(" ","").replace("-","").removePrefix("+977")
            if(!number.matches(Regex("[0-9]{10}"))){
                input.error="Enter a 10-digit mobile number"
                return@setOnClickListener
            }
            runCatching { save(number) }.onSuccess {
                prompt.dismiss()
                changed(number)
            }.onFailure { input.error="Could not save the number" }
        }
    }
}
