package pk.wantuch.spacebook.data.offline

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import pk.wantuch.spacebook.data.remote.Endpoint

@Serializable
private data class ShellIndex(val files: Map<String, String> = emptyMap())

/** assets/books/books-index.json (made by tools/app/pack_books.js on the machine that builds the APK): every book file the app carries, with the ?v= hash it belongs to. */
@Serializable
private data class BooksIndex(
    val schema: String = "",
    val builtAt: Long = 0,
    val source: String = "",
    val files: Map<String, String> = emptyMap(),
    val assets: List<String> = emptyList(),
)

/**
 * The phone's copy of the website. The page (lazy.html and its scripts) and the books are plain files; the WebView asks for them
 * by address and [intercept] answers from here, so reading never needs the internet once a file is on the phone:
 *
 *   1. downloaded or already-read files in `filesDir/site/<version>/<path>`
 *   2. the shell that ships inside the app (`assets/site/`, built by tools/app/pack_shell.js) and the books that ship inside it
 *      (`assets/books/`, built by tools/app/pack_books.js: every book of the website as it was when the app was built, so reading works with
 *      no internet from the first start)
 *   3. the website itself; whatever it returns is kept in (1) for next time ("read-through cache")
 *
 * The app's own copy of the site has a build time ([bundleStamp]). The entry page and the list files (`lazy.html` and the json lists under `content/`) are
 * asked of the website first, but only when the website's page is NEWER than the app's copy ([siteIsNewer]: its Last-Modified): a website
 * that was deployed before the app was built must not take the app back to older books. Offline, the app's copy is the answer.
 *
 * Files are immutable per `?v=<hash>` (the site names every script and book file by its content hash), so a copy is never stale.
 * `api/...` calls are never answered here: they go to the real server (and fail quietly when offline; the page keeps its own queue).
 *
 * Everything on the phone's disk is encrypted ([SiteVault]); copies kept by an older version are plain and are encrypted by [migrate]
 * (until then they are still served). The shell inside the app (`assets/site/`) is the website's own public files, it is not secret.
 */
@Singleton
class SiteStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val endpoint: Endpoint,
    http: OkHttpClient,
    private val json: Json,
    private val vault: SiteVault,
) : pk.wantuch.spacebook.platform.WebSiteServer {
    init { instance = this }

    private val root = File(context.filesDir, "site")
    private val tmp = File(context.filesDir, "site-tmp")
    // book files now come from the server on first use: a slow line must not cut a big file off half way
    private val client: OkHttpClient = http.newBuilder().callTimeout(600, TimeUnit.SECONDS).readTimeout(90, TimeUnit.SECONDS).build()
    private val quick: OkHttpClient = http.newBuilder().callTimeout(3, TimeUnit.SECONDS).connectTimeout(2, TimeUnit.SECONDS).build()
    // a book file asked for while a page opens: one short try only. A slow or failed try shows the "not on this phone" panel at once, whose
    // Download button runs DownloadWorker (progress bar and notification) instead of a silent download behind "Opening ... 98%".
    private val probe: OkHttpClient = http.newBuilder().callTimeout(8, TimeUnit.SECONDS).connectTimeout(4, TimeUnit.SECONDS).build()

    /** path -> the ?v= hash the bundled copy belongs to ("" = unversioned) */
    private val bundled: Map<String, String> by lazy {
        runCatching {
            context.assets.open("site/site-index.json").bufferedReader().use { json.decodeFromString<ShellIndex>(it.readText()).files }
        }.getOrDefault(emptyMap())
    }

    /** the books that ship inside the app ([BooksIndex]); empty in a build made without tools/app/pack_books.js */
    private val books: BooksIndex by lazy {
        runCatching {
            context.assets.open("books/books-index.json").bufferedReader().use { json.decodeFromString<BooksIndex>(it.readText()) }
        }.getOrDefault(BooksIndex())
    }
    private val bookAssets: Set<String> by lazy { books.assets.toHashSet() }

    /** When the app's own copy of the site was made (epoch ms); 0 = the app carries no books. */
    val bundleStamp: Long get() = books.builtAt

    private fun inBooks(path: String, v: String?): Boolean =
        books.files[path]?.let { v.isNullOrEmpty() || it.isEmpty() || it == v } == true || (v.isNullOrEmpty() && path in bookAssets)

    @Volatile private var siteCheckedAt = 0L
    @Volatile private var siteNewer = true

    /**
     * True when the website's entry page was changed after the app's own copy was made (or when the app carries no copy), so the website is the
     * newer source. False when the website is older, cannot be reached, or does not say: the app then answers from what it carries. The answer
     * is kept for five minutes (twenty seconds when the website could not be asked).
     */
    private fun siteIsNewer(): Boolean {
        val stamp = books.builtAt
        if (stamp <= 0) return true
        val now = System.currentTimeMillis()
        if (now - siteCheckedAt < (if (siteNewer) 300_000L else 20_000L)) return siteNewer
        val url = target("lazy.html", null)
        // -2 = could not be asked (offline), -1 = answered without a usable date, otherwise the page's Last-Modified (epoch ms)
        val modified: Long = if (url == null) -2L else try {
            // a plain GET whose body is never read (some servers answer HEAD badly); the headers are all that is needed
            quick.newCall(Request.Builder().url(url).header("Accept", "text/html").build()).execute().use { r ->
                if (r.isSuccessful) (r.headers.getDate("Last-Modified")?.time ?: -1L) else -1L
            }
        } catch (e: IOException) {
            -2L
        }
        val newer = modified > stamp
        siteNewer = newer
        siteCheckedAt = if (modified == -2L) now - 280_000L else now
        return newer
    }

    /** Called (on a WebView thread) when a file the page asked for is not on the phone and could not be fetched. */
    @Volatile override var onMissing: (path: String) -> Unit = {}

    private fun diskFile(path: String, v: String?) = File(root, "${v?.takeIf { it.isNotEmpty() } ?: "-"}/$path")

    private fun safe(path: String) = path.isNotEmpty() && path.split('/').none { it == ".." || it == "." } && !path.startsWith("/")

    fun has(path: String, v: String?): Boolean =
        safe(path) && (runCatching { context.assets.open("site/$path").close(); true }.getOrDefault(false) ||
                       runCatching { context.assets.open("books/$path").close(); true }.getOrDefault(false) ||
                       diskFile(path, v).let { it.isFile && !dropIfWebPage(path, it) } ||
                       // a script asked for with no version (the shared files of OfflineRepositoryImpl): a copy of any version will do
                       (v.isNullOrEmpty() && path.startsWith("js/") && anyCopy(path) != null))

    /**
     * A data file (.js / .json) that holds a web page instead: a server that did not have the file answered with its own error page
     * ("Unauthorized Access", 404) and an older version of the app kept it as the file. It is deleted, so it counts as not on the phone
     * and is downloaded again. Chapter files (content/ch/) are always checked (they are small); other files only when [always].
     */
    private fun dropIfWebPage(path: String, f: File, always: Boolean = false): Boolean {
        if (!(always || path.startsWith("content/ch/")) || !(path.endsWith(".json") || path.endsWith(".js"))) return false
        val first = runCatching { vault.open(f).use { input -> var c: Int; do { c = input.read() } while (c >= 0 && c.toChar().isWhitespace()); c } }.getOrDefault(-1)
        if (first != '<'.code) return false
        f.delete()
        return true
    }

    /**
     * The page the reader shows is the app's own copy of the site (no newer lazy.html was downloaded). The book list that goes with it
     * ([OfflineRepositoryImpl.map]) is then the app's own too: a list from the website names other versions of the book files (older or newer
     * than the page asks for), and the reader then offered the wrong download and opened chapters whose files it never fetched.
     */
    fun entryIsBundled(): Boolean = !diskFile("lazy.html", null).isFile

    /** The copy of [path] that ships inside the app (assets/site/), or null. */
    fun openBundled(path: String): InputStream? = if (!safe(path)) null else runCatching { context.assets.open("site/$path") }.getOrNull()

    /** A stream of the file if the phone has it (downloaded, cached or bundled), otherwise null. */
    fun open(path: String, v: String?): InputStream? {
        if (!safe(path)) return null
        val f = diskFile(path, v)
        if (f.isFile && !dropIfWebPage(path, f, always = true)) return runCatching { vault.open(f) }.getOrNull()
        val shellAsset = runCatching { context.assets.open("site/$path") }.getOrNull()
        if (shellAsset != null) return shellAsset
        val bookAsset = runCatching { context.assets.open("books/$path") }.getOrNull()
        if (bookAsset != null) return bookAsset
        return null
    }

    fun size(path: String, v: String?): Long = diskFile(path, v).takeIf { it.isFile }?.let { vault.plainSize(it) } ?: 0

    private fun target(path: String, v: String?) =
        endpoint.url.resolve(path.split('/').joinToString("/") { Uri.encode(it) } + if (v.isNullOrEmpty()) "" else "?v=$v")

    /**
     * Downloads [path] from the site into the phone's store.
     * @param sha256 when given, the file is kept only if it hashes to this (a half-sent or changed file is rejected)
     * @return true when the file is now on the phone
     */
    fun download(path: String, v: String?, sha256: String? = null, quickTimeout: Boolean = false, force: Boolean = false, shortTry: Boolean = false, onBytes: (Long) -> Unit = {}): Boolean {
        if (!safe(path)) return false
        // a list file (no ?v=) of a website that is older than this app's own copy of the site is not wanted: the app answers from what it carries
        if (v.isNullOrEmpty() && books.builtAt > 0 && !siteIsNewer()) return false
        val dest = diskFile(path, v)
        if (dest.isFile && !force) return true
        val static = target(path, v) ?: return false
        // book and practice files come through the app's content endpoint (signed-in device or known visitor, rate limited, a signed link
        // that works for 5 minutes: api/v2/content.php → content-file.php); a server without it yet answers 404 and the plain address is used
        val viaApp = APP_CONTENT.containsMatchIn(path)
        val url = if (viaApp) endpoint.url.resolve("api/v2/content.php?path=" + Uri.encode(path, "/")) ?: static else static
        tmp.mkdirs()
        val part = File(tmp, UUID.randomUUID().toString())
        return try {
            val http = if (quickTimeout) quick else if (shortTry) probe else client
            var r = http.newCall(Request.Builder().url(url).header("Accept", "*/*").build()).execute()
            if (viaApp && r.code == 404 && r.request.url.encodedPath.endsWith("content.php")) { r.close(); r = http.newCall(Request.Builder().url(static).header("Accept", "*/*").build()).execute() }
            r.use { r ->
                if (!r.isSuccessful) return false
                // a data file answered with a web page is the server's error page (file not there yet, or a blocked request), not the file
                val html = r.header("Content-Type").orEmpty().startsWith("text/html", ignoreCase = true)
                if (html && !path.endsWith(".html") && !path.endsWith(".htm")) return false
                r.header("X-SB-Version")?.let { ver -> meta.edit().putString("v:$path", ver).putLong("t:$path", System.currentTimeMillis()).apply() }
                val body = r.body
                val md = if (sha256 != null) MessageDigest.getInstance("SHA-256") else null
                vault.encrypt(part.outputStream().buffered()).use { out ->
                    val buf = ByteArray(64 * 1024)
                    body.byteStream().use { input ->
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            md?.update(buf, 0, n)
                            onBytes(n.toLong())
                        }
                    }
                }
                if (md != null) {
                    val got = md.digest().joinToString("") { "%02x".format(it) }
                    if (!got.equals(sha256, ignoreCase = true)) return false
                }
                dest.parentFile?.mkdirs()
                if (force) dest.delete()
                part.renameTo(dest) || run { part.copyTo(dest, overwrite = true); true }
            }
        } catch (e: IOException) {
            false
        } finally {
            part.delete()
        }
    }

    /** what version of each content file the phone holds (X-SB-Version of the download) and when it was last compared with the server */
    private val meta by lazy { context.getSharedPreferences("sb_content_versions", Context.MODE_PRIVATE) }
    private val contentRefresher by lazy { java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "sb-content").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } } }

    /**
     * A content file for the app's own screens (Tests Preps papers, class tests, class wise tests, the class MCQ banks): the copy in the app
     * if it still ships one, else the phone's encrypted copy (shared with the web pages), else downloaded now and kept. A kept copy is
     * compared with the server's version at most once a day while online and downloaded again only when the server's file changed.
     * Throws [IOException] when the file is not on the phone and cannot be downloaded (offline): the screen says so and offers Try again.
     */
    fun contentText(path: String): String {
        if (!safe(path)) throw IOException("bad path")
        runCatching { context.assets.open("site/$path") }.getOrNull()?.use { return it.bufferedReader().readText() }
        val f = diskFile(path, null)
        if (f.isFile) {
            runCatching { vault.open(f).bufferedReader().use { it.readText() } }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { refreshLater(path); return it }
        }
        if (!download(path, null, force = true)) throw IOException("Not on this phone yet and could not be downloaded")
        return vault.open(f).bufferedReader().use { it.readText() }
    }

    private fun localVersion(path: String): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        vault.open(diskFile(path, null)).use { input -> val buf = ByteArray(64 * 1024); while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        md.digest().joinToString("") { "%02x".format(it) }.take(12)
    }.getOrNull()

    /** true when [path] is on the phone (or in the app), so it opens without internet */
    fun hasContent(path: String): Boolean = safe(path) && (diskFile(path, null).isFile || runCatching { context.assets.open("site/$path").close(); true }.getOrDefault(false))

    private fun refreshLater(path: String) {
        if (System.currentTimeMillis() - meta.getLong("t:$path", 0L) < 86_400_000L) return
        meta.edit().putLong("t:$path", System.currentTimeMillis()).apply()
        contentRefresher.execute {
            val url = endpoint.url.resolve("api/v2/content.php?check=1&path=" + Uri.encode(path, "/")) ?: return@execute
            val now = runCatching {
                client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                    if (r.isSuccessful) Regex("\"v\"\\s*:\\s*\"([0-9a-f]{6,})\"").find(r.body.string())?.groupValues?.get(1) else null
                }
            }.getOrNull() ?: return@execute
            // a copy from an older app version has no stored version: its own fingerprint (sha256, 12 hex, as the server makes it) is compared
            val have = meta.getString("v:$path", null) ?: localVersion(path)?.also { meta.edit().putString("v:$path", it).apply() }
            if (now != have) download(path, null, force = true)
        }
    }

    /** Bytes the downloaded books and cached files take on the phone. */
    fun usedBytes(): Long = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun delete(path: String, v: String?) { diskFile(path, v).delete() }

    /** Encrypts the plain copies an older version of the app left on the phone (a few at a time is fine: called from a background thread). Returns how many were done. */
    fun migrate(limit: Int = Int.MAX_VALUE): Int {
        var n = 0
        for (f in root.walkTopDown()) {
            if (n >= limit) break
            if (f.isFile && !vault.isEncrypted(f) && vault.migrate(f)) n++
        }
        return n
    }

    // ---------------------------------------------------------------------------------------------------------------- WebView

    /**
     * Answers a WebView request from the phone's store, or returns null to let the WebView do it itself (the API, ranged media, other sites).
     */
    override fun intercept(request: WebResourceRequest): WebResourceResponse? {
        val t = if (pk.wantuch.spacebook.BuildConfig.DEBUG) android.os.SystemClock.elapsedRealtime() else 0L
        val r = interceptInner(request)
        if (t > 0) {
            val ms = android.os.SystemClock.elapsedRealtime() - t
            if (ms >= 15) android.util.Log.i("SBPERF", "intercept ${request.url.path} ${ms}ms")
        }
        return r
    }

    private fun interceptInner(request: WebResourceRequest): WebResourceResponse? {
        if (request.method != "GET") return null
        val url = request.url.toString().toHttpUrlOrNull() ?: return null
        val site = endpoint.url
        if (url.host != site.host || url.port != site.port) return null
        var rel = Uri.decode(url.encodedPath.removePrefix(site.encodedPath)).trimStart('/')
        if (rel.isEmpty()) rel = "lazy.html"
        if (rel.startsWith("api/")) return null
        if (request.requestHeaders.keys.any { it.equals("Range", ignoreCase = true) }) return null
        // the website's service worker would fight this store: the app is its own offline layer
        if (rel == "sw.js") return notFound()
        if (!safe(rel)) return notFound()
        // Files the app owns (Google Play only): always the app's own copy, never a downloaded one, whatever ?v= the page asks for.
        // The website's js/sb_billing.js shows the website's payment window; inside the app plans are bought with Google Play (ui/plans).
        if (rel in APP_OWNED) runCatching { context.assets.open("site/$rel") }.getOrNull()?.let { return respond(rel, it) }
        val v = url.queryParameter("v")

        // the entry page and the list files change when the site is redeployed: ask the site first (briefly) and keep what it says
        val networkFirst = rel == "lazy.html" || (rel.startsWith("content/") && v == null)
        if (networkFirst) {
            // Start-up speed: when the phone already has this file (downloaded earlier, or shipped in the app) answer from it at once and
            // look for a newer copy in the background, used from the next start. Waiting for the website here put up to 3 seconds of network
            // (more on a bad connection) in front of the first screen and again in front of every list file.
            open(rel, v)?.let { local ->
                refreshInBackground(rel)
                return respond(rel, local)
            }
            // not on the phone at all (the app no longer carries the books' data): a full download, not the quick check
            val fresh = if (rel == "lazy.html") refreshEntry() else download(rel, null, force = true)
            if (fresh) diskFile(rel, null).takeIf { it.isFile }?.let { f -> runCatching { vault.open(f) }.getOrNull()?.let { return respond(rel, it) } }
        }
        open(rel, v)?.let { return respond(rel, it, !v.isNullOrEmpty()) }
        // A shared file that a book's download keeps with no version (OfflineRepositoryImpl.addShared: js/bise_swat_data.js, 600 KB, loaded over
        // every Class 9-12 chapter): served at once whatever ?v= the page asks, the asked version is fetched in the background for next time.
        // Before (2026-11-24) it got one 8-second try, which failed on a slow line or offline, and the reader then asked to download the book
        // again on every open.
        if (!networkFirst && !v.isNullOrEmpty() && rel.startsWith("js/")) File(root, "-/$rel").takeIf { it.isFile }?.let { f ->
            runCatching { vault.open(f) }.getOrNull()?.let { fetchLater(rel, v); return respond(rel, it) }
        }
        // the Word Bank's word lists (content/words/, up to 1 MB, never shipped in the app) get a full download, not the 8-second try
        if (!networkFirst && download(rel, v, shortTry = isBookData(rel) && !rel.startsWith("content/words/"))) {
            open(rel, v)?.let { return respond(rel, it, !v.isNullOrEmpty()) }
        }
        // A chapter file of another chapter (a book split by tools/build/split_chapters.cjs; the page reads it when, say, a word list covers
        // the whole book) is not a reason to hide the page: the page carries on without it. The chapter being opened was checked before.
        // The 8-second try failed (a big file on a slow line, or offline): another version of the file on the phone is better than none, and
        // the asked version is fetched in full in the background, so the next open has it
        if (isBookData(rel) && !v.isNullOrEmpty() && !rel.startsWith("content/ch/")) {
            anyCopy(rel)?.let { f -> runCatching { vault.open(f) }.getOrNull()?.let { fetchLater(rel, v); return respond(rel, it) } }
            fetchLater(rel, v)
        }
        // a Word Bank list that could not be fetched is not a missing book: the Word Bank page says so itself (Tests Preps > Word Bank showed
        // "These books are not on this phone yet" instead of the words, 2026-11-24)
        if (isBookData(rel) && !rel.startsWith("content/ch/") && !rel.startsWith("content/words/")) onMissing(rel)
        return notFound()
    }

    /**
     * Fetches the site's current lazy.html and keeps it only when every script and stylesheet it names (by hash) is on the phone or
     * can be downloaded now, so the phone never holds a page whose files it lacks. False = offline or the site is not serving it.
     */
    private fun refreshEntry(): Boolean {
        if (!siteIsNewer()) return false
        val url = target("lazy.html", null) ?: return false
        val html = try {
            quick.newCall(Request.Builder().url(url).header("Accept", "text/html").build()).execute().use { r ->
                if (!r.isSuccessful) return false
                r.body.string()
            }
        } catch (e: IOException) {
            return false
        }
        if (!html.contains("<html", ignoreCase = true)) return false
        val refs = ENTRY_REF.findAll(html).map { it.groupValues[1] to it.groupValues[2] }.filter { !it.first.contains("://") }.toSet()
        for ((p, v) in refs) if (!has(p, v) && !download(p, v)) return false
        vault.write(diskFile("lazy.html", null), html.toByteArray())
        return true
    }

    private val refreshing = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val refresher by lazy { java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "sb-refresh").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } } }

    /** Asks the website for a newer [rel] on a background thread (at most once every five minutes per file); the answer is kept for next time. */
    private fun refreshInBackground(rel: String) {
        // a content file (no longer inside the app): compared with the server's version once a day, downloaded again only when it changed
        if (rel != "lazy.html" && APP_CONTENT.containsMatchIn(rel)) { refreshLater(rel); return }
        val now = System.currentTimeMillis()
        val last = refreshing[rel]
        if (last != null && now - last < 300_000L) return
        refreshing[rel] = now
        runCatching {
            refresher.execute {
                runCatching { if (rel == "lazy.html") refreshEntry() else download(rel, null, quickTimeout = true, force = true) }
            }
        }
    }

    /** a copy of [rel] in any version folder (the "-" folder, a file downloaded with no version, first) */
    private fun anyCopy(rel: String): File? =
        File(root, "-/$rel").takeIf { it.isFile } ?: root.listFiles()?.asSequence()?.map { File(it, rel) }?.firstOrNull { it.isFile }

    private val fetching = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    /** downloads [rel]@[v] in full (long timeout) on a background thread, once at a time per file */
    private fun fetchLater(rel: String, v: String?) {
        val key = rel + "@" + (v ?: "")
        if (!fetching.add(key)) return
        runCatching { refresher.execute { try { download(rel, v) } finally { fetching.remove(key) } } }.onFailure { fetching.remove(key) }
    }

    private fun isBookData(rel: String) = rel.startsWith("js/") || rel.startsWith("content/")

    private fun respond(rel: String, stream: InputStream, immutable: Boolean = false): WebResourceResponse {
        val ext = rel.substringAfterLast('.', "").lowercase()
        val mime = MIME[ext] ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        val text = mime.startsWith("text/") || mime == "application/json" || mime == "image/svg+xml" || mime == "application/manifest+json"
        return WebResourceResponse(mime, if (text) "utf-8" else null, 200, "OK", mapOf("Cache-Control" to if (immutable) "public, max-age=31536000, immutable" else "no-cache"), stream)
    }

    private fun notFound() = WebResourceResponse(
        "text/plain", "utf-8", 404, "Not Found", mapOf("Cache-Control" to "no-store"),
        ByteArrayInputStream("Not on this phone yet.".toByteArray()),
    )

    companion object {
        /** served only from assets/site/ (see interceptInner) */
        val APP_OWNED = setOf("js/sb_billing.js", "js/sb_tutor.js")
        /** files the app gets through the content endpoint (the books' data and the practice files) */
        private val APP_CONTENT = Regex("^(js|content)/")
        @Volatile var instance: SiteStore? = null
            private set
        private val ENTRY_REF = Regex("""(?:src|href)="([^"?#]+)\?v=([0-9a-f]{6,})"""")
        private val MIME = mapOf(
            "html" to "text/html", "htm" to "text/html", "js" to "text/javascript", "mjs" to "text/javascript", "css" to "text/css",
            "json" to "application/json", "webmanifest" to "application/manifest+json", "svg" to "image/svg+xml",
            "png" to "image/png", "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "jfif" to "image/jpeg", "webp" to "image/webp",
            "gif" to "image/gif", "ico" to "image/x-icon", "woff2" to "font/woff2", "woff" to "font/woff", "ttf" to "font/ttf",
            "txt" to "text/plain",
        )
    }
}
