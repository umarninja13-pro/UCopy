package com.umkt.ucopy.ui.extras

import android.os.Build
import android.util.Base64
import com.umkt.ucopy.model.Clip
import java.security.SecureRandom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object Vault {
    const val MASK = "🔒"
    private const val PREFIX = "ucopy-vault:1:"
    private const val ITERATIONS = 100_000

    private class Session(val key: SecretKeySpec, val salt: ByteArray, val alg: String, val iterations: Int)

    private val open = ConcurrentHashMap<String, Session>()
    private val released: MutableSet<String> = ConcurrentHashMap.newKeySet()

    var sessionActive by androidx.compose.runtime.mutableStateOf(false)
        private set

    @Volatile
    private var pinValue: String? = null

    private var sessionPin: String?
        get() = pinValue
        set(value) {
            pinValue = value
        }

    private val previews = ConcurrentHashMap<String, Pair<String, String>>()
    private val failed = ConcurrentHashMap<String, String>()

    fun preview(id: String, sealed: String): String? =
        previews[id]?.takeIf { it.first == sealed }?.second

    fun needsPreview(id: String, sealed: String): Boolean =
        previews[id]?.first != sealed && failed[id] != sealed

    fun putPreview(id: String, sealed: String, plain: String) {
        previews[id] = sealed to plain
    }

    fun markFailed(id: String, sealed: String) {
        failed[id] = sealed
    }

    fun forgetPin() {
        sessionPin = null
        sessionActive = false
        previews.clear()
        failed.clear()
    }

    @Volatile
    private var pending: String? = null

    fun sessionPinOrNull(): String? = sessionPin

    fun startSession(pin: String) {
        sessionPin = pin
        sessionActive = true
    }

    fun decryptWith(sealed: String, pin: String): String? {
        val parts = parse(sealed) ?: return null
        return tryOpen(parts, pin)?.second
    }

    fun setPending(pin: String) {
        pending = pin
    }

    fun lockPending(id: String, plain: String): String? {
        val pin = pending ?: return null
        pending = null
        return lock(id, plain, pin)
    }

    fun verify(sealed: String, pin: String): Boolean {
        val parts = parse(sealed) ?: return false
        return tryOpen(parts, pin) != null
    }

    private fun tryOpen(parts: List<String>, pin: String): Pair<Session, String>? {
        val alg = parts[0]
        val iterations = parts[1].toIntOrNull() ?: return null
        val salt = decode(parts[2])
        if (alg == "S256") {
            val quick = try {
                Session(SecretKeySpec(Pbkdf2.sha256(pin, salt, iterations), "AES"), salt, alg, iterations)
            } catch (e: Exception) {
                null
            }
            if (quick != null) {
                val text = decrypt(parts, quick)
                if (text != null) return quick to text
            }
        }
        val key = try {
            derive(pin, salt, alg, iterations)
        } catch (e: Exception) {
            return null
        }
        val session = Session(key, salt, alg, iterations)
        val text = decrypt(parts, session) ?: return null
        return session to text
    }

    fun trySession(id: String, sealed: String): String? {
        val pin = sessionPin ?: return null
        return unlock(id, sealed, pin)
    }

    fun isSealed(content: String): Boolean = content.startsWith(PREFIX)

    fun isOpen(id: String): Boolean = open.containsKey(id)

    fun drop(id: String) {
        open.remove(id)
    }

    fun closeAll() {
        pending = null
        open.clear()
        released.clear()
    }

    fun release(id: String) {
        open.remove(id)
        released.add(id)
    }

    fun mask(items: List<Clip>): List<Clip> =
        if (items.any { isSealed(it.content) }) {
            items.map { if (isSealed(it.content)) it.copy(content = MASK) else it }
        } else {
            items
        }

    fun lock(id: String, plain: String, pin: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val alg = if (Build.VERSION.SDK_INT >= 26) "S256" else "S1"
        val session = Session(derive(pin, salt, alg, ITERATIONS), salt, alg, ITERATIONS)
        open[id] = session
        sessionPin = pin
        return seal(plain, session)
    }

    fun unlock(id: String, sealed: String, pin: String): String? {
        val parts = parse(sealed) ?: return null
        val (session, plain) = tryOpen(parts, pin) ?: return null
        open[id] = session
        sessionPin = pin
        return plain
    }

    fun peek(id: String, sealed: String): String? {
        val session = open[id] ?: return null
        val parts = parse(sealed) ?: return null
        return decrypt(parts, session)
    }

    fun protect(id: String, existing: String, incoming: String): String {
        if (!isSealed(existing)) return incoming
        if (released.remove(id)) return incoming
        val session = open[id] ?: return existing
        if (isSealed(incoming)) return incoming
        val parts = parse(existing)
        if (parts != null && decrypt(parts, session) == incoming) return existing
        return seal(incoming, session)
    }

    private fun parse(sealed: String): List<String>? {
        if (!isSealed(sealed)) return null
        val parts = sealed.removePrefix(PREFIX).split(":")
        return if (parts.size == 5) parts else null
    }

    private fun seal(plain: String, session: Session): String {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, session.key, GCMParameterSpec(128, iv))
        val data = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + session.alg + ":" + session.iterations + ":" +
            encode(session.salt) + ":" + encode(iv) + ":" + encode(data)
    }

    private fun decrypt(parts: List<String>, session: Session): String? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, session.key, GCMParameterSpec(128, decode(parts[3])))
        String(cipher.doFinal(decode(parts[4])), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }

    private fun derive(pin: String, salt: ByteArray, alg: String, iterations: Int): SecretKeySpec {
        val name = if (alg == "S256") "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        val bytes = SecretKeyFactory.getInstance(name).generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)

    private fun decode(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP or Base64.URL_SAFE)
}
