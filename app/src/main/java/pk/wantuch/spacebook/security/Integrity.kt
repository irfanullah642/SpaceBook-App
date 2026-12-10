package pk.wantuch.spacebook.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import pk.wantuch.spacebook.BuildConfig
import java.security.MessageDigest

/**
 * Is this the app the owner built? A release build refuses to run when a debugger is attached, or when its signing certificate is not the one
 * the owner pinned (`-Pspacebook.certSha256=<sha-256 of the release certificate>` at build time; empty = not pinned yet). A copy that somebody
 * unpacked, changed and signed with their own key has another certificate and stops at the first screen.
 *
 * Honest limits: code that runs on the phone can be changed by someone who controls the phone, so this stops casual repackaging, not a
 * determined reverse engineer. The strong protection of the content is that it is encrypted on the phone ([pk.wantuch.spacebook.data.offline.SiteVault])
 * and that accounts, coins and plans live on the server.
 */
object Integrity {
    fun ok(context: Context): Boolean {
        if (BuildConfig.DEBUG) return true
        if (android.os.Debug.isDebuggerConnected()) return false
        val want = normalise(BuildConfig.CERT_SHA256)
        if (want.isEmpty()) return true
        return matches(want, certificates(context))
    }

    internal fun normalise(hex: String) = hex.lowercase().filter { it in "0123456789abcdef" }

    internal fun matches(wantedHex: String, certs: List<ByteArray>): Boolean {
        val want = normalise(wantedHex)
        return want.isNotEmpty() && certs.any { sha256Hex(it) == want }
    }

    internal fun sha256Hex(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    @Suppress("DEPRECATION")
    private fun certificates(context: Context): List<ByteArray> = runCatching {
        if (Build.VERSION.SDK_INT >= 28) {
            val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures?.map { it.toByteArray() }.orEmpty()
        }
    }.getOrDefault(emptyList())

    /**
     * A phone the offline books may be downloaded to (2026-12-08, app hardening): not rooted, not an emulator, no debugger.
     * Online reading works everywhere; only the whole-app offline download (public/sb-offapp.js, SBShell.deviceSafe) is refused here.
     * Debug builds always pass, so the app can be tried on emulators.
     */
    fun deviceSafe(context: Context): Boolean {
        if (BuildConfig.DEBUG) return true
        if (android.os.Debug.isDebuggerConnected()) return false
        return !rooted(context) && !emulator()
    }

    private fun rooted(context: Context): Boolean {
        if (Build.TAGS?.contains("test-keys") == true) return true
        val su = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/sd/xbin/su", "/system/bin/failsafe/su", "/data/local/su",
            "/data/local/bin/su", "/data/local/xbin/su", "/su/bin/su", "/system/app/Superuser.apk", "/system/xbin/daemonsu", "/system/bin/.ext/su")
        if (su.any { runCatching { java.io.File(it).exists() }.getOrDefault(false) }) return true
        val apps = listOf("com.topjohnwu.magisk", "eu.chainfire.supersu", "com.koushikdutta.superuser", "com.noshufou.android.su", "me.weishu.kernelsu")
        return apps.any { runCatching { context.packageManager.getPackageInfo(it, 0); true }.getOrDefault(false) }
    }

    private fun emulator(): Boolean {
        val f = (Build.FINGERPRINT ?: "").lowercase()
        val m = (Build.MODEL ?: "").lowercase()
        val h = (Build.HARDWARE ?: "").lowercase()
        val p = (Build.PRODUCT ?: "").lowercase()
        return f.startsWith("generic") || f.contains("emulator") || f.contains("vbox") || m.contains("emulator") || m.contains("android sdk built for") ||
            h.contains("goldfish") || h.contains("ranchu") || h.contains("vbox") || p.contains("sdk_gphone") || p.contains("emulator") ||
            (Build.MANUFACTURER ?: "").contains("Genymotion", ignoreCase = true)
    }
}
