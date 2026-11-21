package pk.wantuch.spacebook.access

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import pk.wantuch.spacebook.expiry.ExpiryGate
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** A salted PBKDF2-SHA-256 verifier of a licence key (never the key itself). */
data class KeyVerifier(val saltHex: String, val iterations: Int, val hashHex: String) {
    /** true when [key] hashes to this verifier; the key is not logged or kept */
    fun matches(key: String): Boolean {
        if (key.isEmpty()) return false
        val salt = runCatching { ByteArray(saltHex.length / 2) { saltHex.substring(it * 2, it * 2 + 2).toInt(16).toByte() } }.getOrNull() ?: return false
        val got = ExpiryGate.pbkdf2(key.toByteArray(Charsets.UTF_8), salt, iterations).joinToString("") { "%02x".format(it) }
        return MessageDigest.isEqual(got.toByteArray(), hashHex.toByteArray())
    }
}

/**
 * The owner's pass, kept on the phone so the app's own screens (lock marks, the chapter gate) agree with the website inside the WebView.
 * The website sets it (SBHost.setOwnerPass) after js/sb_access.js accepted the licence key; it survives a restart (SharedPreferences, read at once).
 * Same verifier values as OWNER_VERIFIER in js/sb_access.js: only the hash is here.
 */
@Singleton
class OwnerPass @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sb_owner", Context.MODE_PRIVATE)
    private val _on = MutableStateFlow(prefs.getBoolean("on", false))
    val on: StateFlow<Boolean> = _on

    fun set(value: Boolean) {
        prefs.edit().putBoolean("on", value).apply()
        _on.value = value
    }

    companion object {
        val VERIFIER = KeyVerifier("85bef773e4252291aa86a488b87dc8a0", 600000, "0d13fa780c904a2e2c15b659d7b47d4d33fff9b55dc45aa1917200fd0c899d72")
    }
}
