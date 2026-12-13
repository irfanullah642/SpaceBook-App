package pk.wantuch.spacebook.ui.shell

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import pk.wantuch.spacebook.BuildConfig
import pk.wantuch.spacebook.R

/**
 * The app as the website (Irfan, 2026-12-08: "the app must look and behave 100% like SpaceBook opened in a phone browser"). One full-screen
 * WebView shows the live site (BuildConfig.SITE_URL); every page, the Board Exam, Tests Preps, books and papers are the website's own, so a
 * change on the website is in the app at once. The website's own service worker (public/sw.js) keeps pages and downloaded books for offline use.
 *
 * The app adds only what a phone browser has and a WebView lacks, and what Google Play requires:
 *  - payments: Google Play Billing only ([ShellBilling]); the server sees "SpaceBookShell/" in the user agent and serves Play-only plans
 *  - Google sign-in through the phone's account picker (Google blocks its web sign-in inside apps)
 *  - saving files and PDFs to Downloads, printing, choosing a file to upload, opening WhatsApp / mail / other sites outside the app
 *  - Back goes back through the pages; a page that cannot load waits for the internet and reloads by itself (no "Try again" wall)
 * The native screens of the older app (ui/AppNav.kt) stay in the code: ui/Features.WEB_SHELL = false brings them back.
 */
class ShellState {
    var progress by mutableStateOf(0)
    var firstPaint by mutableStateOf(false)
    var offline by mutableStateOf(false)
    var barColor by mutableStateOf(Color(0xFF0B1A3A))
    var darkIcons by mutableStateOf(false)
    /** the page now loading failed (no internet, server down): its error page is never shown, the waiting screen is */
    var failed = false
}

private const val SHELL_UA = "SpaceBookShell"
private val main = Handler(Looper.getMainLooper())

private fun siteHost(): String = Uri.parse(BuildConfig.SITE_URL).host.orEmpty()
private fun isSite(uri: Uri): Boolean {
    val h = uri.host ?: return false
    val s = siteHost()
    return h == s || h == "www.$s" || (s.startsWith("www.") && h == s.removePrefix("www."))
}

/** the website's Affiliate Program (spacebook.pk/affiliate-program and the pages under it): website only, never in the Play app, because it
 *  pays out through local methods (Google Play Payments policy). assets/shell/shell.js also hides its links. */
private fun isAffiliate(uri: Uri): Boolean = isSite(uri) && uri.path.orEmpty().startsWith("/affiliate", ignoreCase = true)

private fun online(ctx: Context): Boolean {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

/** the bridge the page reaches as window.SBShell (assets/shell/shell.js) */
private class ShellHost(
    private val activity: Activity,
    private val web: () -> WebView?,
    private val billing: ShellBilling,
    private val printer: (String) -> Unit,
) {
    private fun js(code: String) = main.post { web()?.evaluateJavascript(code, null) }

    @JavascriptInterface fun toast(msg: String) = main.post { if (msg.isNotBlank()) Toast.makeText(activity, msg, Toast.LENGTH_LONG).show() }

    @JavascriptInterface fun pageReady(@Suppress("UNUSED_PARAMETER") url: String) = main.post { billing.restore() }

    @JavascriptInterface fun price(plan: String): String = billing.price(plan)

    @JavascriptInterface fun buy(plan: String, uid: Int) = main.post { billing.buy(activity, plan, uid) }

    @JavascriptInterface fun purchaseResult(token: String, ok: Boolean, msg: String) = main.post {
        billing.confirmed(token, ok)
        if (!ok && msg.isNotBlank()) Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
    }

    @JavascriptInterface fun print(title: String) = main.post { printer(title) }

    /** "Update the app" on the Home card (public/sb-offapp.js): the app's page in the Play Store (its website when the Play Store app is missing) */
    @JavascriptInterface fun openStore(packageId: String) = main.post {
        val id = packageId.trim().ifBlank { "pk.wantuch.spacebook" }.filter { it.isLetterOrDigit() || it == '.' || it == '_' }
        openOutside(activity, Uri.parse("market://details?id=$id"))
    }

    /** false on a rooted phone, an emulator or with a debugger attached (security/Integrity.deviceSafe): public/sb-offapp.js then refuses the
     *  whole-app offline download with an Urdu message; online reading still works */
    /** spacebook.pk/portal/books?spdfa=... opened inside the app: the site hands over the account's SPDF key (sb-spdf-lock.js). It is kept only
     *  if the payload names this app's own SPDF device id (ui/sbk/SpdfLock). */
    @JavascriptInterface fun setSpdfKey(json: String): Boolean {
        val r = pk.wantuch.spacebook.ui.sbk.SpdfLock.accept(activity, json)
        if (r is pk.wantuch.spacebook.ui.sbk.SpdfLock.Result.Ok) main.post { Toast.makeText(activity, "Activated: your SPDF files open on this phone · ایکٹیویٹ ہو گیا", Toast.LENGTH_LONG).show() }
        return r is pk.wantuch.spacebook.ui.sbk.SpdfLock.Result.Ok
    }

    @JavascriptInterface fun deviceTrusted(): Boolean = runCatching { pk.wantuch.spacebook.security.Integrity.deviceSafe(activity) }.getOrDefault(true)

    /** The whole-app offline download (public/sb-offapp.js): an ongoing, quiet notification with a progress bar while it runs
     *  (pct 0..100), removed with pct -1. Tapping it opens the app. On Android 13+ the notification permission is asked once, at the first download. */
    @JavascriptInterface fun offlineProgress(pct: Int, text: String) = main.post {
        runCatching {
            val nm = activity.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val id = 9400
            if (pct < 0) { nm.cancel(id); return@runCatching }
            if (Build.VERSION.SDK_INT >= 33 && activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                val prefs = activity.getSharedPreferences("sb_shell", Context.MODE_PRIVATE)
                if (!prefs.getBoolean("asked_notify", false)) {
                    prefs.edit().putBoolean("asked_notify", true).apply()
                    activity.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 77)
                }
                return@runCatching
            }
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("offline") == null)
                nm.createNotificationChannel(android.app.NotificationChannel("offline", "Offline download", android.app.NotificationManager.IMPORTANCE_LOW))
            val open = activity.packageManager.getLaunchIntentForPackage(activity.packageName)?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            val pi = open?.let { android.app.PendingIntent.getActivity(activity, id, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT) }
            val p = pct.coerceIn(0, 100)
            val n = androidx.core.app.NotificationCompat.Builder(activity, "offline")
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("SpaceBook آف لائن ڈاؤن لوڈ")
                .setContentText(text.ifBlank { "$p%" })
                .setProgress(100, p, false)
                .setOngoing(p < 100)
                .setOnlyAlertOnce(true)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
                .apply { if (pi != null) setContentIntent(pi) }
                .build()
            nm.notify(id, n)
        }
    }

    /** The chapter PDF (public/js/sb_chapter_tools.js): the page's print layout (its page view) is written straight into a PDF with no
     *  print dialog (android.print.SbPdfWriter), as Chrome's "Save as PDF" does: a few seconds for a whole chapter, sharp text, small file,
     *  where drawing every page as a picture in the page took minutes on a phone. The page hears window.SBPdfSaved(true|false). */
    /** The same, from a page of its own (the chapter's page view as a whole HTML document): laid out in a hidden WebView of its own, so the
     *  student keeps reading and using the app while the PDF is written, and only the chapter (not the whole site page) is laid out. */
    @JavascriptInterface fun savePdfHtml(title: String, html: String) = main.post {
        val root = activity.window?.decorView as? android.view.ViewGroup
        if (root == null || html.isBlank()) { js("window.SBPdfSaved&&SBPdfSaved(false)"); return@post }
        val pw = WebView(activity)
        pw.settings.javaScriptEnabled = false
        pw.settings.loadsImagesAutomatically = true
        pw.alpha = 0f
        pw.isFocusable = false
        pw.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        root.addView(pw, 0, android.view.ViewGroup.LayoutParams(activity.resources.displayMetrics.widthPixels, activity.resources.displayMetrics.heightPixels))
        var started = false
        val cleanup = { runCatching { root.removeView(pw); pw.destroy() } }
        val go = Runnable {
            if (started) return@Runnable
            started = true
            writePdf(pw, title) { ok -> cleanup(); js("window.SBPdfSaved&&SBPdfSaved(${ok})") }
        }
        pw.webViewClient = object : android.webkit.WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) { main.postDelayed(go, 700) }   // pictures and fonts settle
        }
        main.postDelayed(go, 30000)   // a picture that never answers does not hold the PDF
        pw.loadDataWithBaseURL("https://spacebook.pk/", html, "text/html", "utf-8", null)
    }

    private fun writePdf(w: WebView, title: String, done: (Boolean) -> Unit) {
        val name = title.replace(Regex("[\\\\/:*?\"<>|]+"), " ").trim().ifBlank { "SpaceBook" }.take(110)
        val tmp = java.io.File(java.io.File(activity.cacheDir, "pdf-make").apply { mkdirs() }, "make-${System.currentTimeMillis()}.pdf")
        val fd = runCatching { android.os.ParcelFileDescriptor.open(tmp, android.os.ParcelFileDescriptor.MODE_READ_WRITE or android.os.ParcelFileDescriptor.MODE_CREATE or android.os.ParcelFileDescriptor.MODE_TRUNCATE) }.getOrNull()
        if (fd == null) { done(false); return }
        val attrs = android.print.PrintAttributes.Builder()
            .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4)
            .setResolution(android.print.PrintAttributes.Resolution("pdf", "pdf", 300, 300))
            .setMinMargins(android.print.PrintAttributes.Margins.NO_MARGINS)
            .build()
        runCatching {
            android.print.SbPdfWriter.write(w.createPrintDocumentAdapter(name), attrs, fd) { ok ->
                runCatching { fd.close() }
                main.post {
                    val bytes = if (ok) runCatching { tmp.readBytes() }.getOrNull() else null
                    tmp.delete()
                    if (bytes == null || bytes.isEmpty()) done(false)
                    else { ShellFiles.save(activity, "$name.pdf", "application/pdf", bytes); done(true) }
                }
            }
        }.onFailure { runCatching { fd.close() }; tmp.delete(); done(false) }
    }

    @JavascriptInterface fun savePdf(title: String) = main.post {
        val w = web()
        if (w == null) { js("window.SBPdfSaved&&SBPdfSaved(false)"); return@post }
        val name = title.replace(Regex("[\\\\/:*?\"<>|]+"), " ").trim().ifBlank { "SpaceBook" }.take(110)
        val tmp = java.io.File(java.io.File(activity.cacheDir, "pdf-make").apply { mkdirs() }, "make-${System.currentTimeMillis()}.pdf")
        val fail = { tmp.delete(); js("window.SBPdfSaved&&SBPdfSaved(false)") }
        val fd = runCatching { android.os.ParcelFileDescriptor.open(tmp, android.os.ParcelFileDescriptor.MODE_READ_WRITE or android.os.ParcelFileDescriptor.MODE_CREATE or android.os.ParcelFileDescriptor.MODE_TRUNCATE) }.getOrNull()
        if (fd == null) { fail(); return@post }
        val attrs = android.print.PrintAttributes.Builder()
            .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4)
            .setResolution(android.print.PrintAttributes.Resolution("pdf", "pdf", 300, 300))
            .setMinMargins(android.print.PrintAttributes.Margins.NO_MARGINS)
            .build()
        runCatching {
            android.print.SbPdfWriter.write(w.createPrintDocumentAdapter(name), attrs, fd) { ok ->
                runCatching { fd.close() }
                main.post {
                    val bytes = if (ok) runCatching { tmp.readBytes() }.getOrNull() else null
                    tmp.delete()
                    if (bytes == null || bytes.isEmpty()) fail()
                    else { ShellFiles.save(activity, "$name.pdf", "application/pdf", bytes); js("window.SBPdfSaved&&SBPdfSaved(true)") }
                }
            }
        }.onFailure { runCatching { fd.close() }; fail() }
    }

    /** A file made in the page. shell.js calls saveFile(name, mime, base64); the website's SDF download (public/js/sb_chapter_tools.js)
     *  calls saveFile(name, base64, mime). A JavaScript bridge cannot have two methods of the same name and size, so the one that looks
     *  like a MIME type ("type/subtype", which base64 of a real file never is) is taken as the type. An SPDF (.spdf, or the older .sdf / .sbk)
     *  is then offered in SpaceBook Reader (ui/sbk/SbkActivity.kt). */
    @JavascriptInterface fun saveFile(name: String, a: String, b: String) {
        val mimeLike = Regex("^[a-zA-Z0-9.+-]{1,60}/[a-zA-Z0-9.+-]{1,80}$")
        val (mime, b64) = if (!mimeLike.matches(a) && mimeLike.matches(b)) b to a else a to b
        val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
        if (bytes == null || bytes.isEmpty()) { toast("Could not save the file."); return }
        val sdf = name.lowercase().let { it.endsWith(".spdf") || it.endsWith(".sdf") || it.endsWith(".sbk") }
        main.post {
            if (!sdf) { ShellFiles.save(activity, name, mime, bytes); return@post }
            val uri = ShellFiles.save(activity, name, mime.ifBlank { "application/x-spacebook" }, bytes, quiet = true)
            if (uri == null) return@post
            val open = { runCatching {
                activity.startActivity(Intent(activity, pk.wantuch.spacebook.ui.sbk.SbkActivity::class.java)
                    .setAction(Intent.ACTION_VIEW).setDataAndType(uri, "application/x-spacebook")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            } }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) { open(); return@post }   // Android 7-9: kept in the app, opened straight away
            Toast.makeText(activity, "Saved in Downloads", Toast.LENGTH_SHORT).show()
            if (activity.isFinishing) return@post
            android.app.AlertDialog.Builder(activity)
                .setTitle("Saved in Downloads")
                .setMessage(name.substringAfterLast('/') + "\n\nOpen it now in SpaceBook Reader? It works with no internet.")
                .setPositiveButton("Open") { _, _ -> open() }
                .setNegativeButton("Later", null)
                .show()
        }
    }

    /** "Continue with Google": the phone's account picker (Credential Manager); the ID token goes back to the page (window.SBShellGoogle) */
    @JavascriptInterface fun google() = main.post {
        MainScope().launch {
            val (token, name, err) = googleToken(activity)
            js("window.SBShellGoogle&&SBShellGoogle(${q(token)},${q(name)},${q(err)})")
        }
    }

    private fun q(s: String?) = if (s == null) "null" else JSONObject.quote(s)
}

/** the same web client id the native sign-in used (ui/auth/AuthScreen.kt): the server accepts its ID tokens (SocialTokenVerifier) */
private const val GOOGLE_WEB_CLIENT_ID = "710444729724-nv3f81t5piakuseqdqkamsipfq2k71vp.apps.googleusercontent.com"

private suspend fun googleToken(activity: Activity): Triple<String?, String?, String?> = try {
    val option = com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(GOOGLE_WEB_CLIENT_ID).build()
    val request = androidx.credentials.GetCredentialRequest.Builder().addCredentialOption(option).build()
    val cred = androidx.credentials.CredentialManager.create(activity).getCredential(activity, request).credential
    if (cred is androidx.credentials.CustomCredential && cred.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val g = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(cred.data)
        Triple(g.idToken, g.displayName, null)
    } else Triple(null, null, "Google sign-in did not work. Please try again.")
} catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
    Triple(null, null, "")
} catch (e: androidx.credentials.exceptions.NoCredentialException) {
    Triple(null, null, "No Google account found on this phone. Add one in Settings, or use your email and password.")
} catch (e: Exception) {
    android.util.Log.w("SpaceBookGoogle", "google sign-in: " + e.message)
    Triple(null, null, "Google sign-in did not work. Please use your email and password.")
}

/** files the page saved: Downloads on Android 10+, else shared from the app's cache so the student can keep or send them */
object ShellFiles {
    /** Returns the saved file's address (null when it failed). quiet: no toast, notification or "Save or send" sheet (the caller shows its own). */
    fun save(ctx: Context, rawName: String, mime: String, bytes: ByteArray, quiet: Boolean = false): android.net.Uri? {
        val name = rawName.replace(Regex("[\\\\/:*?\"<>|]+"), " ").trim().ifBlank { "SpaceBook file" }.take(120)
        val type = mime.ifBlank { android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream" }
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, type)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("no uri")
                resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("no stream")
                values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                if (!quiet) {
                    Toast.makeText(ctx, "Saved to Downloads: $name", Toast.LENGTH_LONG).show()
                    // the student stays in SpaceBook: no other app is opened; the notification opens the file when they want it
                    savedNotice(ctx, name, Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                uri
            } else {
                val dir = java.io.File(ctx.cacheDir, "exports").apply { mkdirs() }
                val file = java.io.File(dir, name).apply { writeBytes(bytes) }
                val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
                if (!quiet) {
                    val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    ctx.startActivity(Intent.createChooser(send, "Save or send").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                uri
            }
        }.onFailure { Toast.makeText(ctx, "Could not save the file.", Toast.LENGTH_LONG).show() }.getOrNull()
    }

    private fun savedNotice(ctx: Context, name: String, open: Intent) {
        runCatching {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("downloads") == null)
                nm.createNotificationChannel(android.app.NotificationChannel("downloads", "Downloads", android.app.NotificationManager.IMPORTANCE_DEFAULT))
            val id = (System.currentTimeMillis() % 100000).toInt() + 9500
            val pi = android.app.PendingIntent.getActivity(ctx, id, open, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            val n = androidx.core.app.NotificationCompat.Builder(ctx, "downloads")
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Saved in Downloads")
                .setContentText(name)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(id, n)
        }
    }

    /** a normal download link of the site (http/https): the phone's download manager, with this page's sign-in */
    fun download(ctx: Context, url: String, ua: String, disposition: String?, mime: String?) {
        runCatching {
            val name = android.webkit.URLUtil.guessFileName(url, disposition, mime)
            val req = android.app.DownloadManager.Request(Uri.parse(url))
                .setMimeType(mime)
                .addRequestHeader("User-Agent", ua)
                .setTitle(name)
                .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            CookieManager.getInstance().getCookie(url)?.let { req.addRequestHeader("Cookie", it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            else req.setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, name)
            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager).enqueue(req)
            Toast.makeText(ctx, "Downloading $name…", Toast.LENGTH_SHORT).show()
        }.onFailure { Toast.makeText(ctx, "Could not download the file.", Toast.LENGTH_LONG).show() }
    }
}

/** opens a link that is not the site: WhatsApp, mail, phone, Play Store, other websites */
private fun openOutside(ctx: Context, uri: Uri): Boolean {
    val s = uri.toString()
    return try {
        val intent = if (uri.scheme == "intent") Intent.parseUri(s, Intent.URI_INTENT_SCHEME).apply { addCategory(Intent.CATEGORY_BROWSABLE); component = null; selector = null }
        else Intent(Intent.ACTION_VIEW, uri)
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        if (uri.scheme == "market") {   // no Play Store app: the Play Store website
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?" + uri.encodedQuery.orEmpty())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return true
        }
        if (uri.scheme == "intent") runCatching { Intent.parseUri(s, Intent.URI_INTENT_SCHEME).getStringExtra("browser_fallback_url") }.getOrNull()?.let {
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } ?: Toast.makeText(ctx, "No app on this phone can open this link.", Toast.LENGTH_SHORT).show()
        true
    } catch (e: Exception) { true }
}

/** the address the app opens: a link into the site (from a notification or another app), else the site's home, as a browser opens it */
fun shellStartUrl(intent: Intent?): String {
    val d = intent?.data
    return if (d != null && (d.scheme == "https" || d.scheme == "http") && isSite(d)) d.toString() else BuildConfig.SITE_URL
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebShellScreen(startUrl: String, openUrl: String?, onOpenHandled: () -> Unit) {
    val context = LocalContext.current
    val activity = context as Activity
    val state = remember { ShellState() }
    var webRef by remember { mutableStateOf<WebView?>(null) }
    var generation by remember { mutableStateOf(0) }       // a new WebView after the page's renderer died
    val billing = remember { ShellBilling(context).also { it.load() } }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data))
        fileCallback = null
    }
    val shellJs = remember { runCatching { context.assets.open("shell/shell.js").bufferedReader().use { it.readText() } }.getOrDefault("") }
    val retry = remember { ShellRetry() }

    DisposableEffect(Unit) {
        billing.onPurchase = { plan, productId, token, fresh ->
            val o = JSONObject().put("plan", plan).put("productId", productId).put("token", token).put("fresh", fresh)
            webRef?.evaluateJavascript("window.SBShellPurchase&&SBShellPurchase($o)", null)
        }
        billing.onState = { plan, msg, kind ->
            webRef?.evaluateJavascript("window.SBShellPlayState&&SBShellPlayState(${JSONObject.quote(plan)},${JSONObject.quote(msg)},${JSONObject.quote(kind)})", null)
            // "unavailable": the page shows its own dialog (sb-plans.js playUnavailable), no toast on top of it
            if (msg.isNotBlank() && kind != "unavailable") Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
        onDispose { billing.end(); retry.stop() }
    }

    // the internet came back while a page could not load: reload by itself
    DisposableEffect(Unit) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { main.post { if (state.offline) { webRef?.settings?.cacheMode = WebSettings.LOAD_DEFAULT; webRef?.reload() } } }
        }
        runCatching { cm?.registerDefaultNetworkCallback(cb) }
        onDispose { runCatching { cm?.unregisterNetworkCallback(cb) } }
    }

    // the WebView follows the screen: paused in the background (timers, video), its cookies written to disk
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> { webRef?.onPause(); CookieManager.getInstance().flush() }
                Lifecycle.Event.ON_RESUME -> webRef?.onResume()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    // a link from a notification or another app while the app is open
    LaunchedEffect(openUrl, webRef) {
        val w = webRef ?: return@LaunchedEffect
        if (openUrl != null) { w.loadUrl(openUrl); onOpenHandled() }
    }

    // status bar in the colour of the page's own header, as the page is shown
    LaunchedEffect(state.darkIcons) {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars = state.darkIcons
    }

    // The phone's Back asks the page first (window.SBPhoneBack in the site's sb-mobile.js): it closes the menu / a window / Ask AI, or goes
    // back one step inside the page (class → its books → a book → ...), the same as the header's Back. "browser" = the page has nothing of its
    // own: the WebView's history; "exit" = on Home with nothing before: the app goes to the background.
    BackHandler {
        val w = webRef
        fun browserBack() { if (w != null && w.canGoBack()) w.goBack() else activity.moveTaskToBack(true) }
        if (w == null || state.offline) { browserBack(); return@BackHandler }
        runCatching {
            w.evaluateJavascript("(function(){try{return window.SBPhoneBack?String(window.SBPhoneBack()):'browser'}catch(e){return 'browser'}})()") { r ->
                when (r?.trim('"')) {
                    "done" -> Unit
                    "exit" -> activity.moveTaskToBack(true)
                    // the page's own history (Board Exam, Plans): the WebView's; with none to go back in (entries added without a tap
                    // are skipped by the WebView), the page's own Back once more, and only then the background
                    else -> if (w.canGoBack()) w.goBack() else w.evaluateJavascript("(function(){try{return window.SBPhoneBack?String(window.SBPhoneBack(true)):'exit'}catch(e){return 'exit'}})()") { r2 ->
                        if (r2?.trim('"') != "done") activity.moveTaskToBack(true)
                    }
                }
            }
        }.onFailure { browserBack() }
    }

    Box(Modifier.fillMaxSize().background(state.barColor)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars).union(WindowInsets.ime))) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    }
                },
                update = { frame ->
                    if (frame.tag != generation) {
                        frame.tag = generation
                        frame.removeAllViews()
                        webRef?.let { old -> runCatching { old.stopLoading(); old.destroy() } }
                        val w = buildWebView(
                            activity, state, billing, shellJs, retry,
                            onFile = { cb, params ->
                                fileCallback?.onReceiveValue(null)
                                fileCallback = cb
                                val i = runCatching { params.createIntent() }.getOrNull()
                                if (i == null) { cb.onReceiveValue(null); fileCallback = null; false }
                                else runCatching { picker.launch(i); true }.getOrElse { cb.onReceiveValue(null); fileCallback = null; false }
                            },
                            onRendererGone = { main.post { state.firstPaint = false; generation++ } },
                            web = { webRef },
                        )
                        frame.addView(w, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        webRef = w
                        w.loadUrl(if (generation == 0) startUrl else (w.url ?: BuildConfig.SITE_URL))
                    }
                },
            )
            // a thin bar while a page loads, as a phone browser shows; the page stays usable under it
            if (state.firstPaint && state.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
                    color = Color(0xFF38BDF8), trackColor = Color.Transparent,
                )
            }
            AnimatedVisibility(visible = !state.firstPaint && !state.offline, exit = fadeOut()) { Splash(state.progress) }
            if (state.offline) Offline(onRetry = { state.offline = false; retry.reset(); webRef?.reload() })
        }
    }
}

/** reloads a page that failed to load, sooner first and then less often, while the app is open; never gives up with an error wall */
private class ShellRetry {
    private var tries = 0
    private var pending: Runnable? = null
    fun schedule(web: () -> WebView?) {
        stop()
        val delay = listOf(2_000L, 4_000L, 8_000L, 15_000L, 30_000L).getOrElse(tries) { 30_000L }
        tries++
        pending = Runnable { web()?.reload() }.also { main.postDelayed(it, delay) }
    }
    fun reset() { tries = 0; stop() }
    fun stop() { pending?.let { main.removeCallbacks(it) }; pending = null }
}

@SuppressLint("SetJavaScriptEnabled")
@Suppress("DEPRECATION")
private fun buildWebView(
    activity: Activity,
    state: ShellState,
    billing: ShellBilling,
    shellJs: String,
    retry: ShellRetry,
    onFile: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams) -> Boolean,
    onRendererGone: () -> Unit,
    web: () -> WebView?,
): WebView {
    val w = WebView(activity)
    WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
    val ua = w.settings.userAgentString + " $SHELL_UA/${BuildConfig.VERSION_NAME}"
    w.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        cacheMode = WebSettings.LOAD_DEFAULT
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        javaScriptCanOpenWindowsAutomatically = true
        setSupportMultipleWindows(true)
        loadWithOverviewMode = true
        useWideViewPort = true
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        textZoom = 100
        mediaPlaybackRequiresUserGesture = true
        userAgentString = ua
    }
    w.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
    w.isVerticalScrollBarEnabled = true
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(w, true)
    w.addJavascriptInterface(ShellHost(activity, web, billing) { title -> printPage(activity, w, title) }, "SBShell")

    // the page script runs before the site's own scripts on every page of the site (falls back to page start / finish on old WebViews)
    val docStart = shellJs.isNotBlank() && WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
    if (docStart) runCatching {
        val origin = Uri.parse(BuildConfig.SITE_URL).let { "${it.scheme}://${it.host}" + if (it.port > 0) ":${it.port}" else "" }
        WebViewCompat.addDocumentStartJavaScript(w, shellJs, setOf(origin, origin.replace("://", "://www.")))
    }

    w.setDownloadListener { url, _, disposition, mime, _ ->
        val u = Uri.parse(url)
        when (u.scheme) {
            "http", "https" -> ShellFiles.download(activity, url, ua, disposition, mime)
            "data", "blob" -> w.evaluateJavascript("(function(){var a=document.createElement('a');a.href=${JSONObject.quote(url)};a.click();})()", null)
        }
    }

    w.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val uri = request.url
            if ((uri.scheme == "https" || uri.scheme == "http") && isSite(uri)) {
                // no installing apps from the website inside the Play app (the APK is for people who have no Play Store)
                if (uri.path.orEmpty().startsWith("/download/apk")) { Toast.makeText(activity, "You already have the SpaceBook app.", Toast.LENGTH_SHORT).show(); return true }
                if (isAffiliate(uri)) return true
                return false
            }
            if (uri.scheme == "about" || uri.scheme == "javascript") return false
            return openOutside(activity, uri)
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            state.failed = false
            // never more than a few seconds of the start screen: a slow page shows what it has, as a browser does
            main.postDelayed({ if (!state.failed) state.firstPaint = true }, 8_000)
            if (!docStart && shellJs.isNotBlank() && isSite(Uri.parse(url))) view.evaluateJavascript(shellJs, null)
        }

        override fun onPageCommitVisible(view: WebView, url: String) {
            if (!state.failed) state.firstPaint = true
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (state.failed) return
            state.firstPaint = true
            state.offline = false
            if (view.settings.cacheMode != WebSettings.LOAD_DEFAULT && online(activity)) view.settings.cacheMode = WebSettings.LOAD_DEFAULT
            retry.reset()
            if (!isSite(Uri.parse(url))) return
            if (!docStart && shellJs.isNotBlank()) view.evaluateJavascript(shellJs, null)
            readBarColor(view, state)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (!request.isForMainFrame) return
            // the site's service worker answers offline pages it has seen; this is a page it has never seen, with no internet
            state.failed = true
            // no internet: the copy the WebView kept of this page, if it has one
            if (!online(activity) && view.settings.cacheMode != WebSettings.LOAD_CACHE_ELSE_NETWORK) {
                view.settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                main.post { view.reload() }
                return
            }
            if (online(activity)) view.settings.cacheMode = WebSettings.LOAD_DEFAULT
            state.offline = true
            retry.schedule(web)
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            // the page's renderer was killed (low memory): a fresh WebView, not a crash of the whole app
            (view.parent as? ViewGroup)?.removeView(view)
            runCatching { view.destroy() }
            onRendererGone()
            return true
        }
    }

    w.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) { state.progress = newProgress }

        override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean = onFile(cb, params)

        override fun onPermissionRequest(request: android.webkit.PermissionRequest) = request.deny()

        override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: android.webkit.GeolocationPermissions.Callback?) { callback?.invoke(origin, false, false) }

        // target=_blank / window.open: a page of the site opens here, anything else outside the app
        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
            val probe = WebView(activity)
            probe.webViewClient = object : WebViewClient() {
                var done = false
                fun route(v: WebView, uri: Uri) {
                    if (done) return
                    done = true
                    if ((uri.scheme == "https" || uri.scheme == "http") && isSite(uri)) { if (!isAffiliate(uri)) view.loadUrl(uri.toString()) } else if (uri.scheme != "about") openOutside(activity, uri)
                    main.post { runCatching { v.stopLoading(); v.destroy() } }
                }
                override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean { route(v, request.url); return true }
                override fun onPageStarted(v: WebView, url: String, favicon: Bitmap?) { if (url != "about:blank") route(v, Uri.parse(url)) }
            }
            val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
            transport.webView = probe
            resultMsg.sendToTarget()
            return true
        }
    }
    return w
}

/** the colour of the page's header (or its theme-color) for the status bar behind it */
private fun readBarColor(view: WebView, state: ShellState) {
    val js = "(function(){var m=document.querySelector('meta[name=theme-color]');var e=document.querySelector('header,.sb-header,.topbar,.sbh,#header')||document.body;" +
        "var c=getComputedStyle(e).backgroundColor;if(!c||c==='rgba(0, 0, 0, 0)'||c==='transparent'){c=getComputedStyle(document.body).backgroundColor;}" +
        "if((!c||c==='rgba(0, 0, 0, 0)')&&m)c=m.content;return c||'';})()"
    view.evaluateJavascript(js) { raw ->
        val s = raw?.trim('"').orEmpty()
        parseCss(s)?.let { c ->
            state.barColor = c
            val lum = 0.299 * c.red + 0.587 * c.green + 0.114 * c.blue
            state.darkIcons = lum > 0.6
        }
    }
}

private fun parseCss(s: String): Color? {
    Regex("rgba?\\(\\s*(\\d+)[ ,]+(\\d+)[ ,]+(\\d+)(?:[ ,/]+([\\d.]+))?").find(s)?.let { m ->
        val a = m.groupValues[4].toFloatOrNull() ?: 1f
        if (a < 0.5f) return null
        return Color(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
    }
    if (s.startsWith("#") && (s.length == 7 || s.length == 4)) return runCatching { Color(android.graphics.Color.parseColor(if (s.length == 4) "#" + s.drop(1).map { "$it$it" }.joinToString("") else s)) }.getOrNull()
    return null
}

/** window.print(): Android's print window, as Chrome opens it (save as PDF or a printer) */
private fun printPage(activity: Activity, w: WebView, title: String) {
    runCatching {
        val pm = activity.getSystemService(Context.PRINT_SERVICE) as android.print.PrintManager
        val name = title.ifBlank { "SpaceBook" }
        pm.print(name, w.createPrintDocumentAdapter(name), android.print.PrintAttributes.Builder().build())
    }.onFailure { Toast.makeText(activity, "Printing is not available on this phone.", Toast.LENGTH_LONG).show() }
}

@Composable
private fun Splash(progress: Int) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B1A3A)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(painterResource(R.drawable.sb_logo), contentDescription = null, modifier = Modifier.size(88.dp))
        Spacer(Modifier.height(18.dp))
        Text("SpaceBook", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
            progress = { (progress.coerceAtLeast(5)) / 100f },
            modifier = Modifier.padding(horizontal = 64.dp).fillMaxWidth().height(3.dp),
            color = Color(0xFF38BDF8), trackColor = Color.White.copy(alpha = .15f),
        )
    }
}

@Composable
private fun Offline(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B1A3A)).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("📡", fontSize = 44.sp)
        Spacer(Modifier.height(14.dp))
        // shown only when the page itself could not load: no internet and nothing kept on the phone yet (the very first start, before the
        // site's service worker was installed). After one online start the service worker opens SpaceBook and downloaded books offline.
        Text("براہِ کرم ایک بار انٹرنیٹ سے جڑیں", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("پہلی بار SpaceBook کھولنے کے لیے ایک بار انٹرنیٹ ضروری ہے۔ اس کے بعد آف لائن ڈاؤن لوڈ کی ہوئی کتابیں بغیر انٹرنیٹ کے کھلیں گی۔",
            color = Color.White.copy(alpha = .85f), fontSize = 16.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Please connect to the internet once. SpaceBook opens by itself as soon as you are online.",
            color = Color.White.copy(alpha = .6f), fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        Text("دوبارہ کوشش کریں  ·  Retry", color = Color(0xFF0B1A3A), fontSize = 16.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.background(Color(0xFF38BDF8), androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                .clickable(onClick = onRetry).padding(horizontal = 26.dp, vertical = 12.dp))
    }
}
