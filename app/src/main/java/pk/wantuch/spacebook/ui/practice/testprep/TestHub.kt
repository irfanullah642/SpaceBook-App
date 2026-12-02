package pk.wantuch.spacebook.ui.practice.testprep

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/** the dark "← All tests" / "← Back" pill */
@Composable
internal fun BackPill(label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(50)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SbIcons.Back, label.trim(), tint = tf(0xFFE0F2FE), modifier = Modifier.size(16.dp))
        Text(label, color = tf(0xFFE0F2FE), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

/** 2026-11-30 the test screen's header: only Back, the test's name with what is being taken, and Finish (no circles, no plan buttons, no tab row) */
/** the light / dark switch of the slim workspace header (the website's ◐) */
@Composable
internal fun ThemeBtn() {
    Box(Modifier.size(40.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x667DD3FC), CircleShape).clickable { pk.wantuch.spacebook.ui.home.HeaderLook.toggle() }, contentAlignment = Alignment.Center) {
        Text("◐", fontSize = 18.sp, color = tf(0xFFE0F2FE))
    }
}

@Composable
internal fun TestHeader(t: TestTrack, onBack: () -> Unit, subtitle: String, onFinish: (() -> Unit)?, finishEnabled: Boolean) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        BackPill(" Back", onBack)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(t.title + " " + t.fullName, color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onFinish != null) { FilledButton("Finish", Green, tc(0xFF22C55E), Icons.Filled.Check, trailing = false, enabled = finishEnabled, onClick = onFinish); Spacer(Modifier.width(6.dp)) }
        ThemeBtn()
    }
}

/** the counters row: study plan (Create / Edit plan, Start Study, Today), Paper, Right, Wrong, Accuracy, Restudy, Saved, Retake */
@Composable
internal fun StatsRow(t: TestTrack, pp: Color, vm: PastPrepViewModel, onPlanContinue: (PlanSpot?) -> Unit) {
    val score = vm.record.tests[t.id]
    val right = score?.right ?: 0; val wrong = score?.wrong ?: 0; val n = right + wrong
    val mine = vm.record.restudy.count { it.test == t.id }
    val saved = vm.bookmarks.count { it.test == t.id }
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val planV = StudyPlans.version   // redraw when the plan changes
    androidx.compose.runtime.CompositionLocalProvider(LocalRingBelow provides true) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val ct = vm.tab == Tab.SUBJECT
        val cw = vm.tab == Tab.CLASS
        @Composable fun R(value: String, label: String, pct: Int, color: Color, icon: Boolean = false, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
            RingStat(value, label, pct, color, up = false, icon = icon, enabled = enabled, onClick = onClick)
        }
        fun pctOf(a: Int, b: Int) = if (b > 0) minOf(100, a * 100 / b) else 0
        val blue = tc(0xFF2563EB)
        if (ct) vm.ctBook?.let { b -> R("${vm.ctDone}/${b.qs.size}", "Answered", pctOf(vm.ctDone, b.qs.size), blue) }
        if (cw) vm.cw?.let { c -> R("${vm.cwDone}/${c.n}", "Answered", pctOf(vm.cwDone, c.n), blue) }
        if (!ct && !cw) vm.paper?.let { p -> R("${vm.paperDone}/${p.qs.size}", "Paper", pctOf(vm.paperDone, p.qs.size), blue) }
        if (!ct && !cw) R("${vm.courseDone}" + if (vm.poolN > 0) "/" + java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(vm.poolN) else "", "Course MCQs", pctOf(vm.courseDone, vm.poolN), blue)
        R("$right", "Right", 100, tc(0xFF16A34A))
        R("$wrong", "Wrong", 100, tc(0xFFDC2626))
        R("${if (n > 0) Math.round(right * 100f / n) else 0}%", "Accuracy", if (n > 0) Math.round(right * 100f / n) else 0, blue)
        R("$mine", "Restudy", 100, tc(0xFFDC2626), enabled = mine > 0) { vm.openRestudy() }
        if (saved > 0) R("$saved", "Saved", 100, tc(0xFFF59E0B)) { vm.openSaved() }
        if (ct && vm.ctDone > 0) R("↺", "Retake", 100, tc(0xFF7C3AED), icon = true) { vm.ctRetake() }
        if (cw && vm.cwDone > 0) R("↺", "Retake", 100, tc(0xFF7C3AED), icon = true) { vm.cwRetake() }
        if (!ct && !cw && vm.paperDone > 0) R("↺", "Retake", 100, tc(0xFF7C3AED), icon = true) { vm.retake() }
    }
    }
}

/** the Study plan card's row: Start Study, Today x/y, Create / Edit plan */
@Composable
internal fun PlanRow(t: TestTrack, pp: Color, vm: PastPrepViewModel, onPlanContinue: (PlanSpot?) -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalRingBelow provides true) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { StudyPlanChips(t, pp, vm.poolN, onPlanContinue) }
    }
}

/** a hub card: gradient icon tile, title, one short line, then the content */
@Composable
internal fun HubSection(icon: String, title: String, text: String, c1: Color, c2: Color, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(tc(0xA60F1E50)).border(1.dp, tc(0x4D38BDF8), shape).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) { Text(icon, fontSize = 22.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Ink)
                Text(text, fontSize = 12.sp, color = Muted)
            }
        }
        content()
    }
}

/** four big pills; the open one solid blue */
@Composable
internal fun Tabs(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(16.dp)).background(tc(0xB3081234))
            .border(1.dp, tc(0x3838BDF8), RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(Triple(Tab.CLASS, "🎓", "Class Wise"), Triple(Tab.PAST, "📄", "Past Paper"), Triple(Tab.SUBJECT, "📚", "Subject Wise"), Triple(Tab.WORDS, "🔤", "Word Bank")).forEach { (t, @Suppress("UNUSED_VARIABLE") icon, label) ->
            val on = t == tab
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.weight(1f).heightIn(min = 38.dp).then(if (on) Modifier.shadow(8.dp, shape, ambientColor = Blue2, spotColor = Blue2) else Modifier).clip(shape)
                    .background(if (on) Brush.horizontalGradient(listOf(Blue, Blue2)) else Brush.verticalGradient(listOf(Pill, Pill)))
                    .border(1.dp, if (on) tc(0xFF38BDF8) else tc(0x477DD3FC), shape).clickable { onTab(t) }.padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false, color = if (on) Color.White else tx(0xFFCBD5E1), textAlign = TextAlign.Center)
            }
        }
    }
}

/** Track Your Progress · Improve Your Score · Practice Today… Excel Tomorrow! */
@Composable
internal fun PrepBanner(wide: Boolean) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(shape).background(tc(0xA60F1E50)).border(1.dp, tc(0x4D38BDF8), shape)) {
        val hero: @Composable (Modifier) -> Unit = { m ->
            Row(m.background(Brush.horizontalGradient(listOf(tc(0xFF1D4ED8), tc(0xFF0B2A8A)))).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🎯", fontSize = 34.sp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text("Practice Today…", fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 19.sp, color = tf(Color.White))
                    Text("Excel Tomorrow!", fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = tf(0xFFFFD84D))
                }
                Text("📚", fontSize = 34.sp)
            }
        }
        if (wide) Row(Modifier.height(IntrinsicSize.Min)) {
            BannerPart("📊", "Track Your Progress", "Know Your Strengths", Modifier.weight(1f))
            Box(Modifier.width(2.dp).fillMaxHeight().padding(vertical = 14.dp).background(tc(0x407DD3FC)))
            BannerPart("🏆", "Improve Your Score", "With Smart Practice", Modifier.weight(1f))
            hero(Modifier.weight(1.5f).fillMaxHeight())
        } else {
            Row(Modifier.height(IntrinsicSize.Min)) {
                BannerPart("📊", "Track Your Progress", "Know Your Strengths", Modifier.weight(1f))
                BannerPart("🏆", "Improve Your Score", "With Smart Practice", Modifier.weight(1f))
            }
            hero(Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun BannerPart(icon: String, title: String, sub: String, modifier: Modifier) {
    Row(modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 30.sp)
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = tf(0xFF93C5FD))
            Text(sub, fontStyle = FontStyle.Italic, fontSize = 12.5.sp, color = tf(0xFFBAE6FD))
        }
    }
}

@Composable
internal fun Picker(label: String, options: List<String>, selected: Int, pp: Color, modifier: Modifier = Modifier, fill: Boolean = false, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Column((if (fill) Modifier.fillMaxWidth() else Modifier).clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).clickable { open = true }.padding(horizontal = if (label.isEmpty()) 10.dp else 14.dp, vertical = if (label.isEmpty()) 9.dp else 6.dp)) {
            if (label.isNotEmpty()) Text(label, fontSize = 11.sp, color = tf(0xFFBFDBFE), fontWeight = FontWeight.SemiBold)
            Text((options.getOrNull(selected) ?: "") + "  ▾", fontSize = if (label.isEmpty()) 13.sp else 14.sp, color = Ink, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.widthIn(min = 240.dp).background(MenuBg)) {
            options.forEachIndexed { i, o ->
                DropdownMenuItem(text = { Text(o, color = if (i == selected) tf(0xFF7DD3FC) else Ink, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal) }, onClick = { open = false; onPick(i) })
            }
        }
    }
}
