package pk.wantuch.spacebook.referral

import android.content.Context
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener

/**
 * Who sent this person to the Play Store (2026-11-29). An affiliate's Google Play link carries `&referrer=ref%3DCODE`; Google hands that text to the app once, on first
 * launch. The code is kept on the phone and pre-fills the "Referral code" box at sign-up and before a Google Play purchase, where the server credits the affiliate
 * (Affiliates::claimCode: the same path as a typed code, so the affiliate's analytics shows it as a sign-up from the app). Only the code text is read: no advertising
 * id, no device id. Asked once; nothing is read again after the answer is stored.
 */
object InstallRef {
    private const val PREFS = "sb_install_ref"
    private val SAFE = Regex("^[A-Za-z0-9_-]{3,24}$")

    /** Asks Google Play once (a no-op after the first answer, or when the app was not installed from Play). Never throws. */
    fun capture(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getBoolean("done", false)) return
        runCatching {
            val c = InstallReferrerClient.newBuilder(ctx).build()
            c.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(code: Int) {
                    runCatching {
                        if (code == InstallReferrerClient.InstallReferrerResponse.OK) {
                            val code0 = parse(c.installReferrer.installReferrer)
                            p.edit().putBoolean("done", true).apply { if (code0 != null) putString("code", code0) }.apply()
                        } else if (code == InstallReferrerClient.InstallReferrerResponse.FEATURE_NOT_SUPPORTED) {
                            p.edit().putBoolean("done", true).apply()
                        }
                    }
                    runCatching { c.endConnection() }
                }
                override fun onInstallReferrerServiceDisconnected() {}
            })
        }
    }

    /** `ref=CODE` (also `utm_content=CODE`) from the referrer text; null when it is not a code of ours. */
    fun parse(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        for (part in raw.split('&')) {
            val kv = part.split('=', limit = 2)
            if (kv.size == 2 && (kv[0] == "ref" || kv[0] == "utm_content")) {
                val v = java.net.URLDecoder.decode(kv[1], "UTF-8").trim()
                if (SAFE.matches(v)) return v.uppercase()
            }
        }
        return null
    }

    fun code(ctx: Context): String = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("code", "") ?: ""

    /** After the code was used (signed up / purchase sent with it): forget it, so it is not sent for a second account on this phone. */
    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("code").apply()
    }
}
