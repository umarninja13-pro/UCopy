package com.umkt.ucopy.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CacheCrypt {
    private const val ALIAS = "ucopy_cache_key"
    private val MAGIC = byteArrayOf('U'.code.toByte(), 'C'.code.toByte(), 'C'.code.toByte(), '1'.code.toByte())
    private const val IV_SIZE = 12

    fun seal(text: String): ByteArray? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        MAGIC + cipher.iv + cipher.doFinal(text.toByteArray(Charsets.UTF_8))
    } catch (e: Throwable) {
        null
    }

    fun open(bytes: ByteArray): String? {
        if (bytes.size < MAGIC.size || !bytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            return String(bytes, Charsets.UTF_8)
        }
        return try {
            if (bytes.size < MAGIC.size + IV_SIZE + 16) return null
            val iv = bytes.copyOfRange(MAGIC.size, MAGIC.size + IV_SIZE)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(bytes, MAGIC.size + IV_SIZE, bytes.size - MAGIC.size - IV_SIZE), Charsets.UTF_8)
        } catch (e: Throwable) {
            null
        }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
