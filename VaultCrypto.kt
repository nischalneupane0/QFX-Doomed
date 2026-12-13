package local.cinema.lite

import java.security.SecureRandom
import javax.crypto.*
import javax.crypto.spec.*

// Bind each record to both its private Android Keystore key and its owner's passphrase.
internal class VaultCrypto(private val slot:Int, private val deviceKey:SecretKey) {
    private val context="qfx-vault-v1-$slot".toByteArray()

    private fun key(password:CharArray,salt:ByteArray):SecretKey {
        val spec=PBEKeySpec(password,salt,600_000,256)
        val derived=try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
        val raw=try {
            Mac.getInstance("HmacSHA256").apply { init(deviceKey) }.doFinal(derived)
        } finally { derived.fill(0) }
        return try { SecretKeySpec(raw,"AES") } finally { raw.fill(0) }
    }

    fun seal(password:CharArray,data:ByteArray):ByteArray {
        val random=SecureRandom()
        val salt=ByteArray(16).also(random::nextBytes)
        val nonce=ByteArray(12).also(random::nextBytes)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key(password,salt),GCMParameterSpec(128,nonce))
        cipher.updateAAD(context)
        return salt+nonce+cipher.doFinal(data)
    }

    fun open(password:CharArray,record:ByteArray):ByteArray {
        require(record.size>=44)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(password,record.copyOfRange(0,16)),
            GCMParameterSpec(128,record,16,12))
        cipher.updateAAD(context)
        return cipher.doFinal(record,28,record.size-28)
    }
}
