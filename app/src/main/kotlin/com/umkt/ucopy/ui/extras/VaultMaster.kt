package com.umkt.ucopy.ui.extras

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R
import com.umkt.ucopy.data.UserPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object VaultMaster {
    private const val KEY = "vault_master"
    private const val ITERATIONS = 100_000

    private fun prefs(context: Context) = UserPreferences(context.applicationContext)

    fun exists(context: Context): Boolean = prefs(context).getString(KEY, "").isNotEmpty()

    private fun hash(pin: String, salt: ByteArray, alg: String): ByteArray {
        val name = if (alg == "S256") "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance(name).generateSecret(spec).encoded
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)

    private fun decode(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP or Base64.URL_SAFE)

    fun set(context: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val alg = if (Build.VERSION.SDK_INT >= 26) "S256" else "S1"
        prefs(context).putString(KEY, alg + ":" + encode(salt) + ":" + encode(hash(pin, salt, alg)))
    }

    fun check(context: Context, pin: String): Boolean {
        val parts = prefs(context).getString(KEY, "").split(":")
        if (parts.size != 3) return false
        return try {
            val salt = decode(parts[1])
            val expected = decode(parts[2])
            (parts[0] == "S256" && MessageDigest.isEqual(Pbkdf2.sha256(pin, salt, ITERATIONS), expected)) ||
                MessageDigest.isEqual(hash(pin, salt, parts[0]), expected)
        } catch (e: Exception) {
            false
        }
    }
}

@Composable
fun VaultPinPrompt(onDismiss: () -> Unit, onPin: (String) -> Unit) {
    val context = LocalContext.current
    val latest = rememberUpdatedState(onPin)
    val hasMaster = remember { VaultMaster.exists(context) }
    var needEntry by remember { mutableStateOf(false) }
    if (!hasMaster) {
        VaultLockDialog(
            onDismiss = onDismiss,
            onConfirm = { pin ->
                VaultMaster.set(context, pin)
                latest.value(pin)
            }
        )
    } else {
        LaunchedEffect(Unit) {
            val session = Vault.sessionPinOrNull()
            val ok = session != null && withContext(Dispatchers.Default) { VaultMaster.check(context, session) }
            if (session != null && ok) latest.value(session) else needEntry = true
        }
        if (needEntry) VaultEnterDialog(onDismiss = onDismiss, onPin = { latest.value(it) })
    }
}

@Composable
private fun VaultEnterDialog(onDismiss: () -> Unit, onPin: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.vault_master_title)) },
        text = {
            PinField(
                value = pin,
                onChange = { pin = it; wrong = false },
                label = stringResource(R.string.vault_pin_hint),
                error = if (wrong) stringResource(R.string.vault_wrong_pin) else null
            )
        },
        confirmButton = {
            TextButton(
                enabled = pin.isNotEmpty() && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) { VaultMaster.check(context, pin) }
                        busy = false
                        if (ok) onPin(pin) else wrong = true
                    }
                }
            ) { Text(stringResource(R.string.vault_confirm_action)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.vault_cancel)) }
        }
    )
}
