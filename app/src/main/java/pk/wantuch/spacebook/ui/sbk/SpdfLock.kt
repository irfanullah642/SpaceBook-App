package pk.wantuch.spacebook.ui.sbk

import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom

/**
 * Locked SPDF files (format version 2, SpaceBook-Web docs/sbk-format.md "Locked files"): a file opens only on the computer and the
 * phone of the account that downloaded it ("jo bhi download kare sirf usi device pe chale, aik pc awr aik mobile", Irfan 2026-12-11).
 *
 * This phone has a random device id, made once. "Activate" opens spacebook.pk/portal/books?spdfa=<id>.mobile.sr in the browser; after
 * sign-in the site hands the account's key back through spacebook-spdf-app://activate/<base64url JSON {v,d,kind,u,k,by}>. The key is kept only
 * if d is this phone's id. Kept in this app's private SharedPreferences, apart from the SPDF Reader app. Inside the app's own WebView the site may also hand it over through SBShell.setSpdfKey.
 */
object SpdfLock {
    private const val PREFS = "spdf_lock_app"
    private const val APP = "sb"
    private const val SITE = "https://spacebook.pk/portal/books"

    sealed class Result {
        data class Ok(val by: String) : Result()
        object OtherDevice : Result()
        object Bad : Result()
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun deviceId(ctx: Context): String {
        val p = prefs(ctx)
        p.getString("device", null)?.takeIf { it.matches(HEX32) }?.let { return it }
        val b = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val id = b.joinToString("") { "%02x".format(it) }
        p.edit().putString("device", id).commit()
        return id
    }

    private fun keys(ctx: Context): JSONObject = runCatching { JSONObject(prefs(ctx).getString("keys", "{}") ?: "{}") }.getOrDefault(JSONObject())

    fun activated(ctx: Context) = keys(ctx).length() > 0

    /** the name the site gave for the last activation ("Licensed to"), or "" */
    fun by(ctx: Context): String = prefs(ctx).getString("by", "").orEmpty()

    fun deviceName(): String = listOf("Android", Build.MANUFACTURER, Build.MODEL).filter { !it.isNullOrBlank() }.joinToString(" ")

    fun actUrl(ctx: Context): String = SITE + "?spdfa=" + deviceId(ctx) + ".mobile." + APP + "&n=" + Uri.encode(deviceName())

    /** put before the reader script, next to window.SBK_EMBED */
    fun pageVars(ctx: Context): String =
        "window.SBK_KEYS=" + keys(ctx).toString() + ";window.SBK_DEVICE=" + JSONObject().put("kind", "mobile").put("act", actUrl(ctx)).toString() + ";"

    /** spacebook-spdf-app://activate/<base64url JSON> */
    fun acceptLink(ctx: Context, uri: Uri): Result {
        val enc = uri.path.orEmpty().trim('/').ifEmpty { uri.lastPathSegment.orEmpty() }
        val json = runCatching { String(Base64.decode(enc, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8) }.getOrNull()
            ?: return Result.Bad
        return accept(ctx, json)
    }

    /** the payload {v, d, kind, u, k, by} */
    fun accept(ctx: Context, json: String): Result {
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return Result.Bad
        val d = o.optString("d").lowercase()
        val u = o.optString("u")
        val k = o.optString("k").lowercase()
        if (!d.matches(HEX32) || !u.matches(ACCOUNT) || !k.matches(HEX64)) return Result.Bad
        if (d != deviceId(ctx)) return Result.OtherDevice
        val by = o.optString("by").take(120)
        val all = keys(ctx).put(u, k)
        prefs(ctx).edit().putString("keys", all.toString()).putString("by", by).commit()
        return Result.Ok(by)
    }

    /** the file that was open last, to show it again after activating */
    fun setLast(ctx: Context, uri: Uri) = prefs(ctx).edit().putString("last", uri.toString()).apply()
    fun last(ctx: Context): Uri? = prefs(ctx).getString("last", null)?.let { Uri.parse(it) }

    private val HEX32 = Regex("^[0-9a-f]{32}$")
    private val HEX64 = Regex("^[0-9a-f]{64}$")
    private val ACCOUNT = Regex("^[A-Za-z0-9_.:-]{1,64}$")
}
