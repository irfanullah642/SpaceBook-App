package pk.wantuch.spacebook.ui.practice.testprep

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/** the test is open but the clock waits: the questions stay hidden until Start */
@Composable
internal fun ReadyOverlay(modifier: Modifier, name: String, limitSecs: Int, onStart: () -> Unit) {
    Box(
        modifier.fillMaxSize().background(PageBg)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
            Text("Ready?", fontWeight = FontWeight.Black, fontSize = 30.sp, color = Ink)
            Text(name + if (limitSecs > 0) " · ${limitSecs / 60} minutes" else " · no time limit", fontSize = 14.sp, color = PrepNavy, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            FilledButton("Start", Green, tc(0xFF22C55E), Icons.Filled.PlayArrow, trailing = false, modifier = Modifier.widthIn(min = 180.dp), onClick = onStart)
            Text("The timer starts when you press Start.", fontSize = 12.sp, color = Muted)
        }
    }
}

/** 2026-11-30 the result window at Finish or when time is up */
@Composable
internal fun ResultDialog(t: TestTrack, mode: String, why: String, used: Int, right0: Int, wrong0: Int, newSteps: String = "", streak: Int = 0, onKeep: () -> Unit, onHub: () -> Unit) {
    val right = maxOf(0, right0); val wrong = maxOf(0, wrong0); val n = right + wrong
    AlertDialog(
        onDismissRequest = {},
        containerColor = tc(0xFF0B1A4A),
        title = { Text(if (why == "time") "⏰ Time is up" else "✅ Test finished", color = Ink, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${t.title} · $mode · time used ${hms(used)}", fontSize = 12.5.sp, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    @Composable fun Cell(v: String, l: String, c: Color, m: Modifier) {
                        Column(m.clip(RoundedCornerShape(12.dp)).background(Pill).border(1.dp, Edge, RoundedCornerShape(12.dp)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, fontWeight = FontWeight.Black, fontSize = 18.sp, color = c)
                            Text(l, fontSize = 10.5.sp, color = Muted, maxLines = 1)
                        }
                    }
                    Cell("$n", "Answered", Ink, Modifier.weight(1f))
                    Cell("$right", "Right", tx(0xFF4ADE80), Modifier.weight(1f))
                    Cell("$wrong", "Wrong", tx(0xFFF87171), Modifier.weight(1f))
                    Cell("${if (n > 0) Math.round(right * 100f / n) else 0}%", "Accuracy", tx(0xFF7DD3FC), Modifier.weight(1.2f))
                }
                Text(pk.wantuch.spacebook.domain.model.resultCheer(right, wrong), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink)
                if (newSteps.isNotEmpty()) Text("🎉 Step done on your ${t.title} path: $newSteps", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = tx(0xFFFFD84D))
                if (streak > 0 && n > 0) Text("🔥 $streak-day streak", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = tx(0xFFFB923C))
                Text("Your answers are saved in My Stats" + if (wrong > 0) "; the wrong ones are in Restudy." else ".", fontSize = 12.5.sp, color = Muted)
            }
        },
        confirmButton = { SmallButton("Back to ${t.title} options", Blue, onClick = onHub) },
        dismissButton = { SmallButton("Keep practising", Blue, onClick = onKeep) },
    )
}

@Composable
internal fun StatChip(text: String, bg: Color, fg: Color, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
    Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp,
        modifier = Modifier.padding(vertical = 2.dp).shadow(1.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(bg)
            .border(1.dp, Edge, RoundedCornerShape(50))
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 10.dp, vertical = 5.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PaperBar(vm: PastPrepViewModel, pp: Color, secs: Int, wide: Boolean, onPause: () -> Unit) {
    if (vm.papers.isEmpty()) return
    // one line (Irfan, 2026-11-22): 🎯 time · the past paper · Pause
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = tx(0xFFEF4444), spotColor = tx(0xFFEF4444)).clip(RoundedCornerShape(50)).background(Pill)
                .border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = if (wide) 14.dp else 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(16.dp))
            Text(if (wide) " Time: " else " ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
            Text(hms, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        val labels = vm.papers.map { "${it.board} · ${PastPapers.dateText(it.date, it.year)} · ${it.n} MCQs" }
        Box(Modifier.weight(1f)) { Picker(if (wide) "📄 Past paper" else "", labels, vm.paperIdx, pp, Modifier.fillMaxWidth()) { vm.selectPaper(it) } }
        Box(
            Modifier.size(40.dp).shadow(8.dp, CircleShape, ambientColor = Blue, spotColor = Blue).clip(CircleShape).background(Brush.verticalGradient(listOf(tc(0xFF3B82F6), tc(0xFF1D4ED8)))).border(1.5.dp, tc(0xFF60A5FA), CircleShape).clickable(onClick = onPause),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Pause, "Pause", tint = tf(Color.White)) }
    }
    if (wide) Hint("Left: similar MCQs from the course (Classes 1–12) · Right: the real past paper")
}

/** time · (Download) · pause on one line, above the pickers */
@Composable
internal fun ControlsTop(secs: Int, onPause: () -> Unit, middle: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = tx(0xFFEF4444), spotColor = tx(0xFFEF4444)).clip(RoundedCornerShape(50)).background(Pill)
                .border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(16.dp))
            Text(" $hms", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        Box(Modifier.weight(1f)) { middle() }
        Box(
            Modifier.size(40.dp).shadow(8.dp, CircleShape, ambientColor = Blue, spotColor = Blue).clip(CircleShape).background(Brush.verticalGradient(listOf(tc(0xFF3B82F6), tc(0xFF1D4ED8))))
                .border(1.5.dp, tc(0xFF60A5FA), CircleShape).clickable(onClick = onPause),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Pause, "Pause", tint = tf(Color.White)) }
    }
}

/** phones: the questions open in their own screen (FocusPractice) from this button */
@Composable
internal fun StartPractice(label: String, nav: DeckNav, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().shadow(12.dp, shape, ambientColor = Blue2, spotColor = Blue2).clip(shape)
            .background(Brush.horizontalGradient(listOf(tc(0xFF1D4ED8), tc(0xFF2563EB), tc(0xFF0EA5E9)))).border(1.5.dp, tc(0xFF38BDF8), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(tc(Color.White.copy(alpha = .2f))).border(1.dp, tc(Color.White.copy(alpha = .45f)), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, null, tint = tf(Color.White))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("Start practice", color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(label, color = tf(Color.White.copy(alpha = .9f)), fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("Q ${nav.idx + 1} / ${nav.total}", color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(tc(0x4D020617)).padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** the practice screen: a fixed top bar (back, what is practised, Q x / y), the card(s) scrolling, Previous / Next fixed at the bottom */
@Composable
internal fun FocusPractice(label: String, nav: DeckNav, clock: String, onFinish: () -> Unit, onClose: () -> Unit, card: @Composable (Int) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        val scroll = rememberScrollState()
        LaunchedEffect(nav.idx) { scroll.scrollTo(0) }
        Column(Modifier.fillMaxSize().background(PageBg)) {
            Row(
                Modifier.fillMaxWidth().background(HeadBg).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x737DD3FC), CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(SbIcons.Back, "Close practice", tint = Ink, modifier = Modifier.size(18.dp))
                }
                Text(label, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                Text(clock, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, fontFamily = FontFamily.Monospace, maxLines = 1, modifier = Modifier.padding(end = 4.dp))
                Text("Q ${nav.idx + 1} / ${nav.total}", color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Pill).border(1.dp, tc(0x737DD3FC), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 5.dp))
                Spacer(Modifier.width(4.dp))
                SmallButton("Finish", Green, onClick = onFinish)
            }
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 10.dp, vertical = 10.dp)) {
                Deck(nav) { i -> card(i) }
            }
            Box(Modifier.fillMaxWidth().background(HeadBg).padding(vertical = 10.dp).navigationBarsPadding()) { NavRow(nav) }
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text("💡 $text", fontSize = 11.sp, color = tf(0xFFCBD5E1), maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(Pill)
            .border(1.dp, tc(0x4DFACC15), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp))
}

/** 🎯 Time: 00:12:34 and the round Pause / Resume button */
@Composable
internal fun TimerRow(secs: Int, paused: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = tx(0xFFEF4444), spotColor = tx(0xFFEF4444)).clip(RoundedCornerShape(50)).background(Pill)
                .border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(17.dp))
            Text(" Time: ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink)
            Text(hms, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(44.dp).shadow(8.dp, CircleShape, ambientColor = Blue, spotColor = Blue).clip(CircleShape).background(if (paused) tc(0xFF16A34A) else Blue).border(1.5.dp, if (paused) tc(0xFF4ADE80) else tc(0xFF60A5FA), CircleShape).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) { Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, if (paused) "Resume" else "Pause", tint = tf(Color.White)) }
    }
}

@Composable
internal fun Empty(text: String) {
    Text(text, fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(24.dp))
}

/** the plain Download / Print of the test being taken (paid plans); every other paper is in the Downloads library */
@Composable
internal fun PrintButton(pp: Color, onPrint: () -> Unit) { SmallButton("🖨 Download / Print", pp, onClick = onPrint) }

/** 2026-11-30 one compact top bar for every test: Back, title + subtitle, the selectors, Save, time left, Pause, Finish and the theme switch.
 *  Wide: all in one row; phone: row 1 Back, title, theme; row 2 selectors and the clock buttons. */
@Composable
internal fun TestBar(
    t: TestTrack, vm: PastPrepViewModel, pp: Color, subtitle: String, rng: RangeSel?, clock: String, paused: Boolean, clockOn: Boolean, finishOn: Boolean,
    onBack: () -> Unit, onPause: () -> Unit, onFinish: () -> Unit, onSave: () -> Unit,
) {
    var paidPlan by remember { mutableStateOf(false) }
    LaunchedEffect(vm.tab, vm.cls) { paidPlan = runCatching { vm.paidPrep() }.getOrDefault(false) }
    val selectors: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            when (vm.tab) {
                Tab.PAST -> if (vm.papers.isNotEmpty()) {
                    val labels = vm.papers.map { "${it.board} · ${PastPapers.dateText(it.date, it.year)} · ${it.n} MCQs" }
                    Picker("", labels, vm.paperIdx, pp, Modifier.weight(1f), fill = true) { vm.selectPaper(it) }
                }
                Tab.SUBJECT -> {
                    val books = vm.ctBooks
                    if (rng != null) {
                        Picker("", rng.classes.map { "Class $it" }, rng.classes.indexOf(vm.cls).coerceAtLeast(0), pp, Modifier.weight(.45f), fill = true) { i ->
                            val c = rng.classes[i]; vm.selectClass(c); vm.selectBook("cls$c-${rng.key}")
                        }
                        Text("📚 " + rng.name, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(.55f).clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 8.dp))
                    } else {
                        Picker("", (1..12).map { "Class $it" }, vm.cls - 1, pp, Modifier.weight(.36f), fill = true) { vm.selectClass(it + 1) }
                        if (books.isNotEmpty()) Picker("", books.map { "${it.name} · ${it.n} MCQs" }, books.indexOfFirst { it.s == vm.ctBookId }, pp, Modifier.weight(.64f), fill = true) { vm.selectBook(books[it].s) }
                    }
                }
                Tab.CLASS -> {
                    Picker("", (1..12).map { "Class $it" }, vm.cls - 1, pp, Modifier.weight(1f), fill = true) { vm.selectClass(it + 1) }
                }
                Tab.WORDS -> Spacer(Modifier.weight(1f))
            }
        }
    }
    val saveBtn: @Composable () -> Unit = {
        when (vm.tab) {
            Tab.SUBJECT -> if (vm.ctBooks.isNotEmpty() && paidPlan && vm.ctBook != null) PrintButton(pp, onSave)
            Tab.CLASS -> if ((vm.cw?.n ?: 0) > 0 && paidPlan) PrintButton(pp, onSave)
            else -> {}
        }
    }
    val clockBtns: @Composable () -> Unit = {
        if (clockOn) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Pill).border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(14.dp))
                Text(" $clock", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Ink, fontFamily = FontFamily.Monospace, maxLines = 1)
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(if (paused) tc(0xFF16A34A) else Blue).border(1.dp, tc(0xFF60A5FA), CircleShape).clickable(enabled = finishOn, onClick = onPause),
                contentAlignment = Alignment.Center,
            ) { Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, if (paused) "Resume" else "Pause", tint = tf(Color.White), modifier = Modifier.size(18.dp)) }
            SmallButton("✔ Finish", Green, enabled = finishOn, onClick = onFinish)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp)) {
        val title: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                Text(t.title + " " + t.fullName, color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Muted, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (maxWidth >= 760.dp) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(" Back", onBack)
            title(Modifier.weight(.8f))
            selectors(Modifier.weight(1.4f))
            saveBtn()
            clockBtns()
            ThemeBtn()
        } else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackPill(" Back", onBack)
                title(Modifier.weight(1f))
                ThemeBtn()
            }
            if (vm.tab != Tab.WORDS) selectors(Modifier.fillMaxWidth())
            if (vm.tab != Tab.WORDS || clockOn) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                saveBtn()
                Spacer(Modifier.weight(1f))
                clockBtns()
            }
        }
    }
}

/** The free Tests Preps questions, shown first (the website's #sbppAcc): how many are left and the way to the Test Module. Nothing for a person who has it. */
@Composable
internal fun AccessStrip(vm: PastPrepViewModel) {
    val a = vm.acc
    if (a.unlimited) return
    val out = a.left <= 0
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(shape).background(if (out) tc(0xFF3B1218) else tc(0xFF3A2410)).border(1.dp, if (out) tc(0x80F87171) else tc(0x80FB923C), shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text((if (out) "🔒 " else "🎁 ") + if (out) "Your ${a.limit} free questions are used. " else "${a.left} of ${a.limit} free questions left. ",
            fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = tx(0xFFFED7AA))
        Text(if (a.demo) "Create a free account for more, or get the Test Module for every test and past paper without a limit." else "The Test Module opens every test and past paper without a limit.",
            fontSize = 12.sp, color = tx(0xFFFED7AA))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton("Get Test Module", tc(0xFFEA580C)) { pk.wantuch.spacebook.billing.PlansRequest.open("{\"plan\":\"tests\"}") }
        }
    }
}
