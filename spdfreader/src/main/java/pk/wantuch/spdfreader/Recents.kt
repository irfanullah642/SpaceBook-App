package pk.wantuch.spdfreader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject

/** The recently opened files: kept on this phone only (SharedPreferences), newest first. Only files whose read permission could be
 *  kept (ACTION_OPEN_DOCUMENT, or a persistable grant from another app) are listed, so each entry can be opened again later. */
object Recents {
    data class Item(val uri: Uri, val name: String, val time: Long)

    private const val PREFS = "recents"
    private const val KEY = "items"
    private const val MAX = 15

    fun list(ctx: Context): List<Item> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getJSONObject(it) }.map { Item(Uri.parse(it.getString("u")), it.optString("n"), it.optLong("t")) }
        }.getOrDefault(emptyList())
    }

    private fun write(ctx: Context, items: List<Item>) {
        val a = JSONArray()
        items.take(MAX).forEach { a.put(JSONObject().put("u", it.uri.toString()).put("n", it.name).put("t", it.time)) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
    }

    /** Keeps the read permission if it can, then puts the file at the top of the list. */
    fun add(ctx: Context, uri: Uri) {
        val kept = runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); true
        }.getOrDefault(false)
        if (!kept) return
        val items = list(ctx).filterNot { it.uri == uri }
        write(ctx, listOf(Item(uri, displayName(ctx, uri), System.currentTimeMillis())) + items)
    }

    fun remove(ctx: Context, uri: Uri) {
        runCatching { ctx.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        write(ctx, list(ctx).filterNot { it.uri == uri })
    }

    fun clear(ctx: Context) {
        list(ctx).forEach { runCatching { ctx.contentResolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        write(ctx, emptyList())
    }

    fun displayName(ctx: Context, uri: Uri): String {
        val fromProvider = runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
        return fromProvider?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment?.substringAfterLast('/') ?: "file.spdf")
    }
}
