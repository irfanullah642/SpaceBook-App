package pk.wantuch.spacebook.ui.plans

import pk.wantuch.spacebook.ui.components.SbIcons
import android.app.Activity
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.billing.PlanChoice
import pk.wantuch.spacebook.billing.PlayBilling
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.SalePlansDto
import pk.wantuch.spacebook.ui.AppViewModel
import javax.inject.Inject

@HiltViewModel
class PlansViewModel @Inject constructor(private val salePlans: pk.wantuch.spacebook.domain.repository.SalePlansRepository, val billing: PlayBilling) : ViewModel() {
    private val _plans = MutableStateFlow<SalePlansDto?>(null)
    val plans: StateFlow<SalePlansDto?> = _plans.asStateFlow()
    /** the support WhatsApp number (digits, 92…) the server sends with the plans */
    val whatsapp = MutableStateFlow("")
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun load() {
        _error.value = null
        billing.loadProducts()
        viewModelScope.launch {
            when (val r = salePlans.load()) {
                is ApiResult.Success -> {
                    _plans.value = r.value
                    whatsapp.value = runCatching { (r.value.payment as? kotlinx.serialization.json.JsonObject)?.get("whatsapp")?.let { (it as kotlinx.serialization.json.JsonPrimitive).content } }.getOrNull().orEmpty()
                }
                is ApiResult.Failure -> _error.value = if (r.offline) "Cannot reach SpaceBook right now. Check your internet, or try again in a little while." else r.message
            }
        }
    }
}

private val Navy = androidx.compose.ui.graphics.Color(0xFF070D1F)
private val Card = androidx.compose.ui.graphics.Color(0xFF111C3A)
private val Line = androidx.compose.ui.graphics.Color(0x2E94A3B8)
private val Soft = androidx.compose.ui.graphics.Color(0xFFCBD5E1)
private val Mint = androidx.compose.ui.graphics.Color(0xFF4ADE80)
private val Gold = androidx.compose.ui.graphics.Color(0xFFFDE047)

private fun themeColors(t: String): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> = when (t) {
    "purple" -> androidx.compose.ui.graphics.Color(0xFF7C3AED) to androidx.compose.ui.graphics.Color(0xFFD946EF)
    "gold" -> androidx.compose.ui.graphics.Color(0xFF10B981) to androidx.compose.ui.graphics.Color(0xFFEAB308)
    "green" -> androidx.compose.ui.graphics.Color(0xFF16A34A) to androidx.compose.ui.graphics.Color(0xFF22C55E)
    "rose" -> androidx.compose.ui.graphics.Color(0xFFE11D48) to androidx.compose.ui.graphics.Color(0xFFF472B6)
    "cyan" -> androidx.compose.ui.graphics.Color(0xFF0891B2) to androidx.compose.ui.graphics.Color(0xFF22D3EE)
    "orange" -> androidx.compose.ui.graphics.Color(0xFFEA580C) to androidx.compose.ui.graphics.Color(0xFFFDBA74)
    else -> androidx.compose.ui.graphics.Color(0xFF2563EB) to androidx.compose.ui.graphics.Color(0xFF06B6D4)
}

/** Urdu text, right to left, with room for the Nastaliq line height. */
@Composable
private fun Ur(text: String, color: androidx.compose.ui.graphics.Color = Soft, size: Int = 15, bold: Boolean = false) {
    if (text.isBlank()) return
    Text(text, color = color, fontSize = size.sp, lineHeight = (size * 1.9).sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl), modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Glass(modifier: Modifier = Modifier, border: androidx.compose.ui.graphics.Color = Line, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).border(1.dp, border, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/**
 * The plans inside the app, the whole purchase on one scrolling page (2026-11-24, same sections as spacebook.pk/plans): steps, the three
 * plans (Student, Teacher, Ultimate) with English and Urdu text, the comparison, the class or books, Google Play, the device policy,
 * WhatsApp support and the status of this account's plans. Bought with Google Play only ([PlayBilling]); the plans come from the server
 * (/manage/plans), the prices from Google Play.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlansScreen(app: AppViewModel, startClass: String, startSubject: String, startPlan: String, onBack: () -> Unit, onSignIn: () -> Unit, vm: PlansViewModel = hiltViewModel()) {
    val state by app.state.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    val data by vm.plans.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val products by vm.billing.products.collectAsStateWithLifecycle()
    val playLoaded by vm.billing.loaded.collectAsStateWithLifecycle()
    val status by vm.billing.status.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { vm.load(); vm.billing.clearStatus() }

    var plan by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(startPlan.ifBlank { "" }) }
    var gate by remember { mutableStateOf<Pair<PlanChoice, Int>?>(null) }
    // the introduction is a dialog that opens with the screen (the owner, 2026-11-29), not when someone arrives for one particular plan; "How it works" opens it again
    var intro by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(startPlan.isBlank()) }
    if (intro) IntroDialog { intro = false }
    val refCtx = androidx.compose.ui.platform.LocalContext.current
    var refCode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(pk.wantuch.spacebook.referral.InstallRef.code(refCtx)) } // an affiliate's referral code (optional)
    gate?.let { (choice, uid) ->
        ParentalGate(onPass = { gate = null; activity?.let { vm.billing.buy(it, choice, uid) } }, onCancel = { gate = null })
    }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun wa(text: String) {
        val n = vm.whatsapp.value
        if (n.isBlank()) return
        val t = text + (state.user?.let { " Account ID: ${it.id}." } ?: "")
        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$n?text=" + android.net.Uri.encode(t)))) }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Plans", fontWeight = FontWeight.Bold) }, navigationIcon = { IconButton(onClick = onBack) { Icon(SbIcons.Back, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy, titleContentColor = androidx.compose.ui.graphics.Color.White, navigationIconContentColor = androidx.compose.ui.graphics.Color.White))
        },
        containerColor = Navy,
    ) { pad ->
        val d = data
        if (d == null) {
            Column(Modifier.fillMaxSize().padding(pad).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (error != null) {
                    Text(error.orEmpty(), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = { vm.load() }, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
                } else CircularProgressIndicator()
            }
            return@Scaffold
        }
        val current = d.plans.firstOrNull { it.id == plan }
        val chosen = current != null
        val mine = if (state.user != null) entitlements.subscriptions else emptyList()
        val active = mine.any { it.status == "active" }
        val step = when { status is PlayBilling.Status.Done || (active && plan.isBlank()) -> 4; status is PlayBilling.Status.Working -> 3; chosen -> 2; else -> 1 }
        val white = androidx.compose.ui.graphics.Color.White

        LazyColumn(Modifier.fillMaxSize().padding(pad), state = list, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // 1. introduction: a dialog now (above); here only the way back to it
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Row(Modifier.clip(RoundedCornerShape(20.dp)).border(1.dp, Line, RoundedCornerShape(20.dp)).clickable { intro = true }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("❓ How it works", color = Soft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            // 2. steps
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("Choose Plan" to "پلان منتخب کریں", "Pay with Google Play" to "ادائیگی", "Verify" to "تصدیق", "Activated" to "فعال").forEachIndexed { i, (en, ur) ->
                        val n = i + 1
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(if (n < step || (n == 4 && step == 4)) Mint else if (n == step) androidx.compose.ui.graphics.Color(0x3322C55E) else androidx.compose.ui.graphics.Color(0x14FFFFFF))
                                .border(2.dp, if (n <= step) Mint else Line, CircleShape), contentAlignment = Alignment.Center) {
                                Text(if (n < step || (n == 4 && step == 4)) "✓" else "$n", color = if (n < step) androidx.compose.ui.graphics.Color(0xFF052E16) else white, fontWeight = FontWeight.Bold)
                            }
                            Text(en, color = if (n <= step) white else Soft, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 13.sp)
                            Text(ur, color = Soft, fontSize = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            if (mine.isNotEmpty()) item {
                Glass(border = androidx.compose.ui.graphics.Color(0x6622C55E)) {
                    Text("My plans", color = white, fontWeight = FontWeight.Bold)
                    mine.forEach { p ->
                        Text(p.label, color = white, style = MaterialTheme.typography.titleSmall)
                        Text((when (p.status) { "active" -> "✅ Active"; "suspended" -> "⛔ Suspended"; "cancelled" -> "⛔ Cancelled"; else -> "Ended" }) + (p.expiresAt?.take(10)?.let { " · until $it" } ?: ""),
                            color = if (p.status == "active") Mint else androidx.compose.ui.graphics.Color(0xFFFCA5A5), fontSize = 13.sp)
                    }
                }
            }
            // 3. the plans
            item { Text("Choose your plan", color = white, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
            d.plans.forEach { p ->
                item(key = "plan-" + p.id) {
                    val (c1, c2) = themeColors(p.theme)
                    val on = plan == p.id
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c1.copy(alpha = .45f), Card, Card)))
                        .border(if (on) 3.dp else 2.dp, if (on) Mint else c1, RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (p.badge.isNotBlank()) Text((if (p.theme == "gold") "👑 " else "★ ") + p.badge, color = androidx.compose.ui.graphics.Color(0xFF1F1300), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Color(0xFFFBBF24)).padding(horizontal = 10.dp, vertical = 3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) {
                                Text(p.icon.ifBlank { "📘" }, fontSize = 28.sp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(p.title, color = white, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Ur(p.titleUr, size = 14)
                            }
                        }
                        Text(vm.billing.price(p.id) ?: "PKR %,d".format(p.price), color = Gold, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        if (p.listPrice > p.price && p.save > 0) Text("Regular price PKR %,d · You save PKR %,d (%d%% OFF)".format(p.listPrice, p.save, p.savePct), color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("for " + p.duration, color = Soft, fontSize = 13.sp)
                        if (p.classes.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { p.classes.forEach { c -> Text(c, color = white, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Color(0x22FFFFFF)).padding(horizontal = 8.dp, vertical = 3.dp)) } }
                        if (p.description.isNotBlank()) Text("✔ " + p.description, color = white, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(androidx.compose.ui.graphics.Color(0x14FFFFFF)).padding(10.dp))
                        Ur(p.descriptionUr, color = white)
                        p.includes.forEachIndexed { i, f ->
                            Row { Text("✓ ", color = Mint, fontWeight = FontWeight.Bold); Column { Text(f, color = white, fontSize = 14.sp); p.includesUr.getOrNull(i)?.let { Ur(it, size = 13) } } }
                        }
                        p.excludes.forEach { Text("– $it", color = Soft, fontSize = 13.sp) }
                        Button(onClick = {
                            plan = p.id
                            scope.launch { list.animateScrollToItem(4 + (if (mine.isNotEmpty()) 1 else 0) + d.plans.size - (if (d.plans.size <= 4) 0 else 1)) }
                        }, modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (on) androidx.compose.ui.graphics.Color(0xFF16A34A) else c1)) {
                            Text(if (on) "✓ Selected · ${p.title}" else "Choose ${p.title}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            // 4. comparison (only while there are few plans: seven columns do not fit a phone; the cards above already list what each plan has)
            if (d.plans.size <= 4) item {
                Glass {
                    Text("Compare the plans", color = white, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Ur("تینوں پلانز کا موازنہ")
                    fun scope(s: String, p: pk.wantuch.spacebook.domain.model.SalePlanDto) = when (s) { "all" -> "✓ All"; "level" -> "✓ ${p.classes.size} classes"; else -> "✗" }
                    val rows = listOf<Pair<String, (pk.wantuch.spacebook.domain.model.SalePlanDto) -> String>>(
                        "Chapters" to { p -> scope(p.ent.read, p) },
                        "Study Plan" to { p -> scope(p.ent.study, p) },
                        "Past papers & testing" to { p -> if (p.ent.prep) "✓" else "✗" },
                        "Paper creation" to { p -> scope(p.ent.paper, p) },
                        "Devices" to { _ -> "1 PC + 1 mobile" },
                    )
                    Row { Text("", Modifier.weight(1.3f)); d.plans.forEach { Text(it.title.removeSuffix(" Plan"), color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center) } }
                    rows.forEach { (name, f) ->
                        Row(Modifier.fillMaxWidth().border(0.5.dp, Line).padding(vertical = 6.dp)) {
                            Text(name, color = Soft, fontSize = 12.sp, modifier = Modifier.weight(1.3f))
                            d.plans.forEach { Text(f(it), color = if (f(it).startsWith("✗")) Soft else Mint, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center) }
                        }
                    }
                }
            }
            // 6. payment
            item {
                // the result of a purchase is shown where the person is looking: bring the payment card into view when it changes
                LaunchedEffect(status) { if (status is PlayBilling.Status.Working || status is PlayBilling.Status.Done || status is PlayBilling.Status.Failed) list.animateScrollToItem(4 + (if (mine.isNotEmpty()) 1 else 0) + d.plans.size - (if (d.plans.size <= 4) 0 else 1)) }
                val productThere = current != null && (PlayBilling.PRODUCTS[current.id]?.let { it in products } == true || pk.wantuch.spacebook.BuildConfig.DEBUG)
                Glass(border = androidx.compose.ui.graphics.Color(0x6622C55E)) {
                    Text("🔒 Pay with Google Play", color = white, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Ur("ادائیگی گوگل پلے کے ذریعے محفوظ طریقے سے ہوتی ہے۔")
                    Text(if (current == null) "Choose a plan above." else "${current.title} · " + (vm.billing.price(current.id) ?: "PKR %,d".format(current.price)) + " · " + current.duration, color = Soft)
                    if (state.user != null && current != null) androidx.compose.material3.OutlinedTextField(
                        value = refCode, onValueChange = { v -> refCode = v.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(24) },
                        label = { Text("Referral code (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        supportingText = { Text("Got a code from a SpaceBook affiliate? Enter it here. Google Play prices stay the same.", color = Soft, fontSize = 12.sp) },
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedTextColor = white, unfocusedTextColor = white, focusedLabelColor = Mint, unfocusedLabelColor = Soft),
                    )
                    when {
                        state.user == null -> Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Sign in to buy a plan") }
                        current == null -> {}
                        !playLoaded -> Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(20.dp)); Text("  Connecting to Google Play…", color = Soft) }
                        !productThere -> Text("This plan is not available in Google Play yet. Please check again soon, or contact us on WhatsApp.", color = Soft)
                        else -> Button(
                            enabled = chosen && status !is PlayBilling.Status.Working && activity != null,
                            onClick = {
                                val u = state.user ?: return@Button
                                gate = PlanChoice(current.id, refCode.trim().uppercase().takeIf { Regex("^[A-Z0-9_-]{3,24}$").matches(it) }) to u.id
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF16A34A)),
                        ) { Text("Buy ${current.title} with Google Play", fontWeight = FontWeight.Bold) }
                    }
                    when (val s = status) {
                        is PlayBilling.Status.Working -> Text("Verifying your purchase…", color = Soft)
                        is PlayBilling.Status.Done -> Text("✅ " + s.message, color = Mint)
                        is PlayBilling.Status.Failed -> Text(s.message, color = androidx.compose.ui.graphics.Color(0xFFFCA5A5))
                        else -> {}
                    }
                    if (state.user != null) OutlinedButton(onClick = { vm.billing.restore() }, modifier = Modifier.fillMaxWidth()) { Text("Restore purchases", color = white) }
                    Text("👪 Ask a parent or guardian before buying.", color = Soft, fontSize = 13.sp)
                    Ur("خریدنے سے پہلے والدین یا سرپرست سے پوچھیں۔", size = 13)
                    Text("Already have a plan on this account? Sign in with the same account and it opens here too.", color = Soft, fontSize = 12.sp)
                }
            }
            // 7. devices
            item {
                Glass(border = androidx.compose.ui.graphics.Color(0x66F59E0B)) {
                    Text("🛡️ Device usage policy", color = white, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("A plan works on ONE PC or laptop and ONE mobile. Signing in on a third device is stopped and a request goes to our team. Changed or lost your phone? Contact us on WhatsApp.", color = Soft)
                    Ur("پلان صرف ایک کمپیوٹر اور ایک موبائل پر استعمال ہو سکتا ہے۔ تیسری ڈیوائس کے لیے واٹس ایپ پر رابطہ کریں۔")
                    OutlinedButton(onClick = { wa("Assalam o Alaikum, I need SpaceBook access on another device.") }, modifier = Modifier.fillMaxWidth()) { Text("💬 Request another device", color = white) }
                }
            }
            // 8. support
            item {
                Glass(border = androidx.compose.ui.graphics.Color(0x6625D366)) {
                    Text("💬 Need help? WhatsApp support", color = white, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Ur("کسی بھی سوال کے لیے واٹس ایپ پر ہم سے رابطہ کریں۔")
                    Button(onClick = { wa("Assalam o Alaikum, I have a question about SpaceBook plans.") }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF25D366))) { Text("Contact us on WhatsApp", fontWeight = FontWeight.Bold) }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/**
 * Google Play Families policy: before a purchase starts, a check a young child cannot easily pass. A new random multiplication
 * (6 to 12 × 6 to 12) each time; three wrong answers close the dialog. Nothing is bought here: a right answer only opens Google Play.
 */
@Composable
internal fun ParentalGate(onPass: () -> Unit, onCancel: () -> Unit) {
    fun ask() = (6..12).random() to (6..12).random()
    var q by remember { mutableStateOf(ask()) }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(0) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Ask a parent or guardian") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A parent or guardian must answer this before buying.", style = MaterialTheme.typography.bodyMedium)
                Text("خریداری سے پہلے والدین یا سرپرست یہ سوال حل کریں۔", style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.fillMaxWidth())
                Text("What is ${q.first} × ${q.second}?", style = MaterialTheme.typography.titleLarge)
                androidx.compose.material3.OutlinedTextField(
                    value = answer, onValueChange = { v -> answer = v.filter { it.isDigit() }.take(4) }, singleLine = true,
                    label = { Text("Answer") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (wrong > 0) Text("That is not right. ${3 - wrong} ${if (3 - wrong == 1) "try" else "tries"} left.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(enabled = answer.isNotEmpty(), onClick = {
                if (answer.toIntOrNull() == q.first * q.second) onPass()
                else {
                    wrong += 1
                    if (wrong >= 3) onCancel() else { q = ask(); answer = "" }
                }
            }) { Text("Continue") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

/** The introduction of the Plans screen as a modern dialog: a gradient head, the four steps on a coloured line, the Urdu line and one button (the website's #sbpIntro). Google Play only here. */
@Composable
private fun IntroDialog(onClose: () -> Unit) {
    val white = androidx.compose.ui.graphics.Color.White
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(26.dp))
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(0xFF0F1C44), androidx.compose.ui.graphics.Color(0xFF0A1330))))
                .border(1.dp, androidx.compose.ui.graphics.Color(0x5993C5FD), RoundedCornerShape(26.dp)),
        ) {
            Box(
                Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF047857), androidx.compose.ui.graphics.Color(0xFF1D4ED8), androidx.compose.ui.graphics.Color(0xFF6D28D9))))
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(white.copy(alpha = 0.18f)).border(1.dp, white.copy(alpha = 0.35f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Text("🎓", fontSize = 26.sp) }
                    Text("12 MONTHS · FOUR EASY STEPS", color = androidx.compose.ui.graphics.Color(0xFFBBF7D0), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                    Text("Unlock your complete SpaceBook learning", color = white, fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    Modifier.align(Alignment.TopEnd).size(34.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0x59020617)).border(1.dp, white.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClickLabel = "Close", onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { Text("×", color = white, fontSize = 20.sp) }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Triple("Choose your plan", "Pick the class levels you need, and the Test Prep Plan for the tests.", androidx.compose.ui.graphics.Color(0xFF16A34A)),
                    Triple("Pay with Google Play", "A safe payment in the app, with the account you already use on Google Play.", androidx.compose.ui.graphics.Color(0xFF2563EB)),
                    Triple("Google confirms", "Your plan is checked at once. Nothing to type or send.", androidx.compose.ui.graphics.Color(0xFF7C3AED)),
                    Triple("Plan activated", "It opens on this phone and on your computer with the same account. Nothing renews by itself: you pay again only if you choose to.", androidx.compose.ui.graphics.Color(0xFFDB2777)),
                ).forEachIndexed { i, (t, sub, c) ->
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { Text("${i + 1}", color = white, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp) }
                        Column {
                            Text(t, color = white, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(sub, color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
                Ur("اپنا پلان منتخب کریں اور گوگل پلے سے ادائیگی کریں۔ ادائیگی کی تصدیق ہوتے ہی آپ کا پلان فعال ہو جاتا ہے۔", color = Soft, size = 14)
            }
            // a soft pulse so the one button is noticed
            val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "go")
            val k by pulse.animateFloat(1f, 1.02f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(800), androidx.compose.animation.core.RepeatMode.Reverse), label = "k")
            Button(
                onClick = onClose, shape = RoundedCornerShape(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF16A34A), contentColor = white),
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp).heightIn(min = 44.dp).graphicsLayer { scaleX = k; scaleY = k },
            ) { Text("Choose my plan  →", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        }
    }
}
