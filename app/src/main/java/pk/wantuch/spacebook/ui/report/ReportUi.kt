package pk.wantuch.spacebook.ui.report

import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.WindowManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material3.ButtonDefaults
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.foundation.Canvas as DrawCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import pk.wantuch.spacebook.BuildConfig
import pk.wantuch.spacebook.ui.AppViewModel
import java.time.Instant
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private val RED = Color(0xFFE53935)
private val STROKE_DP = 6.dp

/**
 * The Report button for the whole app: put around the app's content once (MainActivity). It floats at the edge of every screen
 * (movable, 48 dp high), takes the screenshot of the current screen first, and opens [ReportScreen] on top of everything.
 * It is not drawn on the lock screen (MainActivity only wraps the unlocked app).
 */
@Composable
fun ReportHost(app: AppViewModel, nav: NavHostController, vm: ReportViewModel, content: @Composable () -> Unit) {
    val activity = LocalContext.current.findActivity()
    val shot by vm.shot.collectAsStateWithLifecycle()
    val state by app.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var hideButton by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        content()
        // not over the Privacy Policy, Terms of Service and Contact Us pages
        val route = nav.currentBackStackEntryAsState().value?.destination?.route
        val legalPage = route in setOf(pk.wantuch.spacebook.ui.Routes.PRIVACY, pk.wantuch.spacebook.ui.Routes.TERMS, pk.wantuch.spacebook.ui.Routes.CONTACT)
        // on a book page the floating button would sit over the text: there it is "Report a problem" in the reader's ⋮ menu instead
        val readerPage = route == pk.wantuch.spacebook.ui.Routes.READER
        val asked by ReportRequests.pending.collectAsStateWithLifecycle()
        androidx.compose.runtime.LaunchedEffect(asked) {
            if (asked > 0 && activity != null) {
                ReportRequests.handled()
                withFrameNanos { }; withFrameNanos { }   // the menu has closed
                val bmp = runCatching { captureWindow(activity) }.getOrNull()
                if (bmp != null) vm.open(bmp, whereAmI(nav, state.classId, state.user?.name))
            }
        }
        if (shot == null && !legalPage && !readerPage) {
            ReportButton(hidden = hideButton) {
                if (activity == null || hideButton) return@ReportButton
                scope.launch {
                    // the screenshot is taken first, without the button itself in it
                    hideButton = true
                    withFrameNanos { }; withFrameNanos { }
                    val bmp = runCatching { captureWindow(activity) }.getOrNull()
                    hideButton = false
                    if (bmp != null) vm.open(bmp, whereAmI(nav, state.classId, state.user?.name))
                }
            }
        }
        shot?.let { ReportScreen(vm, it) }
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

/** the whole window, WebView included. PixelCopy when the window may be copied; a release build is FLAG_SECURE, so it draws the views instead. */
private suspend fun captureWindow(activity: Activity): Bitmap? {
    val window = activity.window
    val decor = window.decorView
    val w = decor.width; val h = decor.height
    if (w <= 0 || h <= 0) return null
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val secure = window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
    if (Build.VERSION.SDK_INT >= 26 && !secure) {
        val ok = suspendCancellableCoroutine { cont ->
            try { PixelCopy.request(window, bmp, { cont.resume(it == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper())) }
            catch (e: Exception) { cont.resume(false) }
        }
        if (ok) return bmp
    }
    val c = Canvas(bmp)
    c.drawColor(android.graphics.Color.WHITE)
    decor.draw(c)
    return bmp
}

/** where the student is: the route and its arguments (book, chapter, page, tab, web page) plus who and what device, all short text the server whitelists */
private fun whereAmI(nav: NavHostController, classId: String, userName: String?): Map<String, String> {
    val m = LinkedHashMap<String, String>()
    val entry = nav.currentBackStackEntry
    val template = entry?.destination?.route.orEmpty()
    val args = entry?.arguments
    var path = template
    val values = HashMap<String, String>()
    args?.keySet()?.forEach { k -> @Suppress("DEPRECATION") args.get(k)?.toString()?.let { values[k] = it } }
    values.forEach { (k, v) -> path = path.replace("{$k}", v) }
    val screen = template.substringBefore('/').substringBefore('?')
    m["screen"] = screen
    m["route"] = path.take(80)
    when (screen) {
        "reader" -> { values["id"]?.let { m["book"] = it; m["subject"] = it }; values["chapter"]?.let { m["chapter"] = it }; values["page"]?.let { m["page"] = it }; values["tab"]?.takeIf { it.isNotEmpty() }?.let { m["tab"] = it } }
        "subject" -> values["id"]?.let { m["subject"] = it }
        "web" -> { values["page"]?.let { m["tab"] = it }; values["title"]?.let { m["chapterTitle"] = it } }
    }
    if (classId.isNotEmpty()) m["cls"] = classId
    m["version"] = BuildConfig.VERSION_NAME
    m["app"] = "SpaceBook"
    m["platform"] = "app"
    m["lang"] = Locale.getDefault().language
    m["device"] = "${Build.MANUFACTURER} ${Build.MODEL}".take(60)
    m["os"] = "Android ${Build.VERSION.RELEASE}"
    m["sentAt"] = Instant.now().toString().take(30)
    if (!userName.isNullOrBlank()) m["userName"] = userName
    return m
}

/**
 * The small always-visible entry: a 40 dp round flag button. It starts at the bottom end, above the bottom bar, so it does not sit on the
 * posts; it can still be dragged anywhere and settles at the nearest side edge.
 */
@Composable
private fun ReportButton(hidden: Boolean, onClick: () -> Unit) {
    val density = LocalDensity.current
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val btn = with(density) { 40.dp.toPx() }
        // lined up with the centre of the Ask SpaceBook button (56 dp, 16 dp from the edge): 16 + (56 - 40) / 2
        val edge = with(density) { 24.dp.toPx() }
        // never lower than this: the bottom bar (Home, Library, Practice, Me: 80 dp) and the system navigation / gesture bar, plus a gap
        val lowest = maxH - btn - with(density) { (navBar + 80.dp + 8.dp).toPx() }
        // it starts above the Ask SpaceBook button (16 dp over the bar, 56 dp high) with a 12 dp gap, so the two never overlap
        val start = maxH - btn - with(density) { (navBar + 80.dp + 16.dp + 56.dp + 12.dp).toPx() }
        var x by remember(maxW) { mutableStateOf(maxW - btn - edge) }
        var y by remember(maxH, navBar) { mutableStateOf(start.coerceAtLeast(0f)) }
        Box(
            Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .alpha(if (hidden) 0f else 0.92f)
                .size(40.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, RED, CircleShape)
                .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
                .pointerInput(maxW, maxH, navBar) {
                    detectDragGestures(
                        onDrag = { change, drag ->
                            change.consume()
                            x = (x + drag.x).coerceIn(0f, maxW - btn)
                            y = (y + drag.y).coerceIn(0f, lowest.coerceAtLeast(0f))
                        },
                        onDragEnd = {
                            x = if (x + btn / 2 < maxW / 2) edge else maxW - btn - edge
                            // back over the bottom-right corner it would sit on the Ask SpaceBook button: it goes just above it
                            if (x > maxW / 2 && y > start) y = start.coerceAtLeast(0f)
                        },
                    )
                }
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "Report a problem or send a suggestion"
                    onClick(label = "Report") { onClick(); true }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Flag, contentDescription = null, tint = RED, modifier = Modifier.size(20.dp))
        }
    }
}

private val CATEGORIES = listOf("problem" to "Problem", "suggestion" to "Suggestion", "wrong_answer" to "Wrong answer", "other" to "Other")

/** the screenshot full size, a finger draws red lines, Undo and Clear, the words, a kind, Cancel and Send */
@Composable
private fun ReportScreen(vm: ReportViewModel, shot: Bitmap) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    val outcome by vm.outcome.collectAsStateWithLifecycle()
    var strokes by remember { mutableStateOf(listOf<Stroke>()) }
    var category by remember { mutableStateOf("problem") }
    var text by remember { mutableStateOf("") }
    var limited by remember { mutableStateOf(false) }
    var fraction by remember { mutableStateOf(0.01f) }
    val density = LocalDensity.current
    val context = LocalContext.current
    BackHandler { if (!busy) vm.close() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Draw a red circle around the place with your finger.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                val bw = shot.width.toFloat(); val bh = shot.height.toFloat()
                val maxWpx = with(density) { maxWidth.toPx() }; val maxHpx = with(density) { maxHeight.toPx() }
                val scale = minOf(maxWpx / bw, maxHpx / bh)
                val dw = bw * scale; val dh = bh * scale
                fraction = with(density) { STROKE_DP.toPx() } / dw
                Box(Modifier.size(with(density) { dw.toDp() }, with(density) { dh.toDp() }).border(1.dp, MaterialTheme.colorScheme.outline)) {
                    Image(shot.asImageBitmap(), contentDescription = "Screenshot of the screen. Draw on it to mark the place.", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    DrawCanvas(
                        Modifier.fillMaxSize().pointerInput(dw, dh) {
                            detectDragGestures(
                                onDragStart = { o -> strokes = strokes + Stroke(listOf(norm(o, dw, dh))) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val last = strokes.lastOrNull() ?: return@detectDragGestures
                                    strokes = strokes.dropLast(1) + Stroke(last.points + norm(change.position, dw, dh))
                                },
                            )
                        },
                    ) {
                        for (s in strokes) {
                            val p = s.points
                            if (p.isEmpty()) continue
                            if (p.size == 1) { drawCircle(RED, STROKE_DP.toPx() / 2f, Offset(p[0].first * size.width, p[0].second * size.height)); continue }
                            val path = Path().apply { moveTo(p[0].first * size.width, p[0].second * size.height); for (i in 1 until p.size) lineTo(p[i].first * size.width, p[i].second * size.height) }
                            drawPath(path, RED, style = DrawStroke(STROKE_DP.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { strokes = strokes.dropLast(1) }, enabled = strokes.isNotEmpty() && !busy, modifier = Modifier.height(48.dp)) { Text("Undo") }
                TextButton(onClick = { strokes = emptyList() }, enabled = strokes.isNotEmpty() && !busy, modifier = Modifier.height(48.dp)) { Text("Clear") }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATEGORIES.forEach { (key, label) -> FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) }) }
                }
            }
            OutlinedTextField(
                value = text, onValueChange = { text = it.take(2000) }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
                label = { Text("Tell us what is wrong or your suggestion (optional)") },
            )
            Text("The screenshot of this screen will be sent to SpaceBook.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            // WhatsApp Direct Share Button
            Button(
                onClick = {
                    shareToWhatsApp(context, shot, strokes, fraction, category, text.trim())
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(48.dp)
            ) {
                Text(
                    "💬 Send via WhatsApp (+92 313 9041816)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }

            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { vm.close() }, enabled = !busy, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                Button(
                    onClick = { if (vm.canSend()) vm.send(strokes, fraction, category, text.trim()) else limited = true },
                    enabled = !busy, modifier = Modifier.weight(1f).height(48.dp),
                ) { if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text("Send") }
            }
        }
    }

    if (limited) ThankDialog("Please wait a little", "You have sent several reports in the last hour. Please try again later. Thank you for caring about SpaceBook.", null) { limited = false }
    when (outcome) {
        ReportOutcome.SENT -> ThankDialog("Thank you!", "Your report helps make SpaceBook better for every student. We really appreciate you.", "شکریہ! آپ کی رپورٹ سے اسپیس بک ہر طالب علم کے لیے بہتر بنتی ہے۔ ہم آپ کے بہت شکر گزار ہیں۔") { vm.close() }
        ReportOutcome.QUEUED -> ThankDialog("Thank you!", "You seem to be offline. Your report is saved and will be sent when you are online. We really appreciate you.", "آپ آف لائن ہیں۔ آپ کی رپورٹ محفوظ ہے اور انٹرنیٹ ملتے ہی بھیج دی جائے گی۔ شکریہ!") { vm.close() }
        ReportOutcome.RATE_LIMITED -> ThankDialog("Please wait a little", "You have sent several reports in the last hour. Please try again later. Thank you for caring about SpaceBook.", null) { vm.close() }
        ReportOutcome.REJECTED -> ThankDialog("Sorry", "This report could not be accepted. Please try again later.", null) { vm.close() }
        null -> Unit
    }
}

private fun norm(o: Offset, w: Float, h: Float) = (o.x / w).coerceIn(0f, 1f) to (o.y / h).coerceIn(0f, 1f)

@Composable
private fun ThankDialog(title: String, english: String, urdu: String?, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(english)
                if (urdu != null) Text(urdu, style = TextStyle(textDirection = TextDirection.Rtl, fontSize = 16.sp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("OK") } },
    )
}


private fun shareToWhatsApp(
    context: Context,
    shot: Bitmap,
    strokes: List<Stroke>,
    strokeFraction: Float,
    category: String,
    message: String
) {
    try {
        val jpegBytes = ReportViewModel.flatten(shot, strokes, strokeFraction)
        val exportDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val imageFile = File(exportDir, "spacebook_report_${System.currentTimeMillis()}.jpg")
        imageFile.writeBytes(jpegBytes)

        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.files",
            imageFile
        )

        val categoryLabel = when (category) {
            "problem" -> "Problem"
            "suggestion" -> "Suggestion"
            "wrong_answer" -> "Wrong answer"
            else -> "Other"
        }

        val caption = buildString {
            append("📌 *SpaceBook Report*\n")
            append("🏷️ *Category:* $categoryLabel\n")
            if (message.isNotBlank()) {
                append("📝 *Details:* $message\n")
            }
        }

        val phoneNumber = "923139041816"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra("jid", "$phoneNumber@s.whatsapp.net")
            putExtra("address", phoneNumber)
            setPackage("com.whatsapp") // STRICTLY regular consumer WhatsApp, NOT WhatsApp Business
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Regular WhatsApp is not installed on this device (WhatsApp Business is excluded).",
                Toast.LENGTH_LONG
            ).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "WhatsApp could not be opened on this phone.", Toast.LENGTH_SHORT).show()
    }
}

/** "Report a problem" asked for from somewhere else than the floating button (the reader's ⋮ menu): [ReportHost] takes the screenshot and opens the report. */
object ReportRequests {
    private val _pending = kotlinx.coroutines.flow.MutableStateFlow(0)
    val pending: kotlinx.coroutines.flow.StateFlow<Int> = _pending
    fun ask() { _pending.value = _pending.value + 1 }
    fun handled() { _pending.value = 0 }
}
