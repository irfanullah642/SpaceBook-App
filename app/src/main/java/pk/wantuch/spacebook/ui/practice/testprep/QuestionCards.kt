package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.CourseMcq
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.platform.PrepText
import pk.wantuch.spacebook.domain.model.PastQuestion
import pk.wantuch.spacebook.domain.model.RestudyItem
import pk.wantuch.spacebook.domain.model.HowToSolve
import pk.wantuch.spacebook.domain.model.SolveItem
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/** a plain card (Restudy, Saved) */
@Composable
internal fun PrepCard(border: Color, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth().fillMaxHeight(), shape = RoundedCornerShape(18.dp), color = tc(0xFF0B1A4A), border = BorderStroke(1.5.dp, border), shadowElevation = 2.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

/** a question card with its coloured head: blue "Practice Question" or orange "Past Paper Question", Q. n / total and ‹ › */
@Composable
internal fun QCard(past: Boolean, nav: DeckNav, i: Int, content: @Composable () -> Unit) {
    val main = if (past) Org else Blue
    val shape = RoundedCornerShape(20.dp)
    Surface(
        Modifier.fillMaxWidth().fillMaxHeight().shadow(12.dp, shape, ambientColor = main, spotColor = main), shape = shape, color = tc(0xFF0B1A4A),
        border = BorderStroke(1.5.dp, if (past) tc(0xBFD946EF) else tc(0xBF38BDF8)),
    ) {
        Column(Modifier.background(if (past) Brush.verticalGradient(listOf(tc(0xEB24104E), tc(0xEB0E0C34))) else Brush.verticalGradient(listOf(tc(0xEB0D1C4E), tc(0xEB081234))))) {
            Row(
                Modifier.fillMaxWidth().background(
                    Brush.horizontalGradient(
                        0f to main.copy(alpha = .6f), .55f to (if (past) Org2 else Blue2).copy(alpha = .2f), 1f to Color.Transparent,
                    )
                ).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp).shadow(4.dp, RoundedCornerShape(8.dp), ambientColor = main, spotColor = main).clip(RoundedCornerShape(9.dp)).background(Brush.verticalGradient(if (past) listOf(tc(0xFFA855F7), tc(0xFF7E22CE)) else listOf(tc(0xFF3B82F6), tc(0xFF1D4ED8)))).border(1.dp, tc(0x59FFFFFF), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                    Icon(if (past) Icons.Filled.Shield else SbIcons.Subjects, null, tint = tf(Color.White), modifier = Modifier.size(16.dp))
                }
                Text(if (past) "Past Paper Question" else "Practice Question", color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 15.sp,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
                Text("Q. ${i + 1} / ${nav.total}", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Ink, modifier = Modifier.padding(end = 6.dp))
                Arrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous question", main, i > 0, bright = false) { nav.prev() }
                Spacer(Modifier.width(6.dp))
                Arrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next question", main, i < nav.total - 1, bright = true) { nav.next() }
            }
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { content() }
        }
    }
}

@Composable
internal fun Arrow(icon: ImageVector, label: String, tint: Color, enabled: Boolean, bright: Boolean = false, onClick: () -> Unit) {
    // round dark buttons; Next is bright (blue on the Practice side, purple on the Past Paper side)
    Box(
        Modifier.size(32.dp).alpha(if (enabled) 1f else .4f).then(if (bright) Modifier.shadow(8.dp, CircleShape, ambientColor = tint, spotColor = tint) else Modifier).clip(CircleShape)
            .background(if (bright) tint else tc(0xE6081234))
            .border(1.5.dp, if (bright) lerp(tint, Color.White, .3f) else tint.copy(alpha = .5f), CircleShape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tf(Color.White), modifier = Modifier.size(20.dp)) }
}

@Composable
internal fun Meta(chip: String, chipBg: Color, chipFg: Color, topic: String, count: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(chip, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = chipFg, maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(chipBg).padding(horizontal = 10.dp, vertical = 3.dp))
        Text(topic, fontSize = 11.5.sp, color = tf(0xFFCBD5E1), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        Text(count, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Options(o: List<String>, a: Int, chosen: Int?, past: Boolean, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        o.forEachIndexed { k, t ->
            val answered = chosen != null
            val state = when { answered && k == a -> 1; answered && k == chosen -> 2; else -> 0 }
            val bg = when (state) { 1 -> tx(0x4016A34A); 2 -> tx(0x38DC2626); else -> Pill }
            val bd = when (state) { 1 -> tx(0xFF22C55E); 2 -> tx(0xFFEF4444); else -> Line }
            val shape = RoundedCornerShape(50)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, bd, shape)
                    .then(if (!answered) Modifier.clickable { onPick(k) } else Modifier).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // letter circles: blue on the Practice side; on the Past Paper side A and C red/pink, B and D purple
                val lb = when { state == 1 -> tx(0xFF16A34A); state == 2 -> tx(0xFFDC2626); !past -> Blue; k % 2 == 0 -> tx(0xFFE11D48); else -> tx(0xFF9333EA) }
                Box(Modifier.size(25.dp).shadow(if (state == 0) 4.dp else 0.dp, CircleShape, ambientColor = lb, spotColor = lb).clip(CircleShape).background(lb), contentAlignment = Alignment.Center) {
                    Text(('A' + k).toString(), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = tf(Color.White))
                }
                QText(t, 14, false, Modifier.padding(start = 10.dp))
            }
        }
    }
}

@Composable
internal fun Feedback(ok: Boolean, answer: String, wrongPrefix: String, explanation: String?, onReset: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (ok) tc(0x3316A34A) else tc(0x33DC2626)).border(1.dp, if (ok) tc(0x7322C55E) else tc(0x73EF4444), RoundedCornerShape(10.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(PrepText.rich(if (ok) "✔ Right!" else "✖ $wrongPrefix$answer"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = if (ok) tx(0xFFBBF7D0) else tx(0xFFFECACA), modifier = Modifier.weight(1f))
            // ↺ answer again (not "Change Question", which loads another question)
            if (onReset != null) Box(
                Modifier.padding(start = 8.dp).size(34.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x737DD3FC), CircleShape).clickable(onClick = onReset),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Refresh, "Clear my answer and answer again", tint = tf(0xFF7DD3FC), modifier = Modifier.size(18.dp)) }
        }
        if (!explanation.isNullOrBlank()) QText(explanation, 12, false, color = tc(0xFFE2E8F0))
    }
}

@Composable
internal fun SmallButton(text: String, pp: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (enabled) lerp(pp, Color.White, .55f) else Muted.copy(alpha = .6f),
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (enabled) pp.copy(alpha = .2f) else Pill)
            .border(1.dp, if (enabled) pp.copy(alpha = .55f) else Line, RoundedCornerShape(10.dp))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp))
}

/** a white button with a coloured border (Bookmark, Change Question, View in Book) */
@Composable
internal fun OutlineBtn(text: String, icon: ImageVector, fg: Color, border: Color, enabled: Boolean = true, on: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 36.dp).alpha(if (enabled) 1f else .45f).clip(shape).background(if (on) tc(0x735B21B6) else Pill)
            .border(1.5.dp, if (on) tc(0xFFA78BFA) else border, shape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (on) tx(0xFFD8B4FE) else fg, modifier = Modifier.size(15.dp))
        Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (on) tx(0xFFD8B4FE) else fg, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** "How to solve" under a maths question: green, opens the working step by step (HowToSolveUi.kt) */
@Composable
internal fun SolveBtn(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 36.dp).clip(shape).background(tc(0x6606402E)).border(1.5.dp, tc(0x8C4ADE80), shape).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Calculate, null, tint = tf(0xFF86EFAC), modifier = Modifier.size(18.dp))
        Text("How to solve", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = tf(0xFF86EFAC), modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** a solid gradient button (Next Question, View in Book on the past card, Resume) */
@Composable
internal fun FilledButton(text: String, c1: Color, c2: Color, icon: ImageVector, trailing: Boolean = true, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 40.dp).alpha(if (enabled) 1f else .45f).shadow(if (enabled) 4.dp else 0.dp, shape).clip(shape)
            .background(Brush.verticalGradient(listOf(c2, c1))).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (!trailing) Icon(icon, null, tint = tf(Color.White), modifier = Modifier.size(18.dp).padding(end = 2.dp))
        Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = tf(Color.White), maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
        if (trailing) Icon(icon, null, tint = tf(Color.White), modifier = Modifier.size(18.dp))
    }
}

/** Bookmark · Change Question · View in Book · Next Question under a practice question */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PracticeActs(vm: PastPrepViewModel, bm: RestudyItem?, canChange: Boolean, onChange: () -> Unit, onBook: (() -> Unit)?, nav: DeckNav, i: Int, solve: SolveItem? = null, bookLocked: Boolean = false) {
    FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // no Bookmark button, and Previous / Next Question are under the cards (NavRow), not in them (Irfan, 2026-11-22)
        OutlineBtn("Change Question", Icons.Filled.Refresh, tc(0xFFBFDBFE), Edge, enabled = canChange, onClick = onChange)
        if (onBook != null) OutlineBtn(if (bookLocked) "🔒 View in Book" else "View in Book", SbIcons.Subjects, tc(0xFFBFDBFE), Edge, onClick = onBook)
        if (solve != null) SolveBtn { vm.openSolve(solve) }   // maths questions only
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CourseCard(vm: PastPrepViewModel, q: PastQuestion, pp: Color, nav: DeckNav, i: Int, onOpenBook: (String, Int) -> Unit) {
    val pk = vm.pick(q)
    QCard(false, nav, i) {
        if (pk == null) {
            Text("🧠 No question on this topic in " + (if (vm.tab == Tab.CLASS) "the Class ${vm.cls} course" else "the course") + " yet. Same-topic practice MCQs for it are being added." +
                if (vm.tab == Tab.CLASS) " Try another class above." else "", fontSize = 13.sp, color = Muted)
            return@QCard
        }
        val it: CourseMcq = pk.item
        val chosen = vm.done["c:" + it.i]
        Meta(if (it.c > 0) "Class ${it.c}" else "Practice", ChipBlue, Color.White, it.t, "${pk.pos + 1} / ${pk.total}")
        if (vm.weak(q, it)) Text("No close match" + (if (vm.tab == Tab.CLASS) " in Class ${vm.cls}" else "") + ": this is the nearest course question",
            fontSize = 12.sp, color = tf(0xFF92400E), modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(tc(0xFFFEF3C7)).padding(horizontal = 8.dp, vertical = 4.dp))
        // the course side speaks the paper's language: an Urdu paper question gets its course question in Urdu, the English on the toggle
        val stem = PrepText.stem(it.q)
        val urMain = if (PastPapers.paperLang(q) == "ur" && !PastPapers.isUrdu(stem)) vm.urduOf(stem, it.ur) else ""
        if (urMain.isNotBlank()) {
            QText(urMain, 15, true)
            EnglishPill(vm, stem, Blue)
        } else {
            QText(stem, 15, true)
            UrduPill(vm, it.q, it.ur, Blue)
        }
        Options(it.o, it.a, chosen, false) { k -> vm.answerCourse(q, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e) { vm.resetCourse(q) }
        PracticeActs(vm, vm.bmCourse(q), pk.total > 1, { vm.change(q) }, if (it.s.isNotBlank()) ({ onOpenBook(it.s, maxOf(0, it.u)) }) else null, nav, i,
            if (HowToSolve.isMath(it.q, it.o, it.s)) SolveItem(it.q, it.o, it.a, it.e) else null, bookLocked = it.s.isNotBlank() && vm.bookLocked(it.s, it.u))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PastCard(vm: PastPrepViewModel, q: PastQuestion, nav: DeckNav, i: Int, onOther: () -> Unit, onOpenBook: (String, Int) -> Unit) {
    val paper = vm.paper ?: return
    val chosen = vm.done["p:${paper.id}:${q.n}"]
    QCard(true, nav, i) {
        Meta("${paper.board} - ${paper.year ?: ""}", tc(0xFFE11D48), Color.White, "${paper.folder} • ${PastPapers.dateText(paper.date, paper.year)}", "")
        QText(q.q, 15, true)
        UrduPill(vm, q.q, q.ur?.takeIf { it != q.q }, Org)
        Options(q.o, q.a, chosen, true) { k -> vm.answerPast(q, k) }
        if (chosen != null && q.a >= 0) Feedback(chosen == q.a, q.o.getOrNull(q.a).orEmpty(), "The answer is ", q.ex) { vm.resetPast(q) }
        if (q.a < 0) Text("The answer to this one is not known yet.", fontSize = 12.sp, color = Muted)
        // no Change Question / View in Book on the past paper side (Irfan, 2026-11-22), as on the website
        if (q.a >= 0 && HowToSolve.isMath(q.q, q.o, null)) SolveBtn(Modifier.fillMaxWidth()) { vm.openSolve(SolveItem(q.q, q.o, q.a, q.ex.orEmpty())) }
    }
}

@Composable
internal fun RestudyCard(vm: PastPrepViewModel, x: RestudyItem, chosen: Int?, pp: Color, onPick: (Int) -> Unit, onBook: () -> Unit) {
    PrepCard(tc(0xBF38BDF8)) {
        Meta(if (x.src == "past") "📜 Past paper" else "🧠 Class ${x.c ?: ""}", if (x.src == "past") tx(0xFFE11D48) else ChipBlue,
            Color.White, x.t, "")
        QText(PrepText.stem(x.q), 15, true)
        UrduPill(vm, x.q, x.ur, Blue)
        Options(x.o, x.a, chosen, x.src == "past") { onPick(it) }
        if (chosen == null) Text(if (x.chosen >= 0) "Your last answer: ${'A' + x.chosen}. Try again." else "Choose an answer.", fontSize = 12.5.sp, color = Muted)
        else Feedback(chosen == x.a, x.o.getOrNull(x.a).orEmpty(), "The answer is ",
            (if (vm.savedMode) (if (chosen == x.a) "" else "Added to Restudy. ") else if (chosen == x.a) "Removed from Restudy. " else "It stays in Restudy. ") + x.e)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!x.s.isNullOrBlank()) SmallButton(if (vm.bookLocked(x.s, x.u ?: 0)) "🔒 View in book" else "📖 View in book", Blue, onClick = onBook)
            if (HowToSolve.isMath(x.q, x.o, x.s)) SmallButton("🧮 How to solve", tc(0xFF047857)) { vm.openSolve(SolveItem(x.q, x.o, x.a, x.e)) }
            if (vm.savedMode) SmallButton(if (vm.isBm(x.key)) "🔖 Remove bookmark" else "🔖 Bookmark again", tc(0xFF6D28D9)) { vm.toggleBm(x) }
        }
    }
}

/** a question, option or explanation as the website draws it (bold, maths), right to left when it is Urdu */
@Composable
internal fun QText(text: String, size: Int, bold: Boolean, modifier: Modifier = Modifier, color: Color = Ink) {
    val rtl = PastPapers.isUrdu(text)
    Text(
        PrepText.rich(text), fontSize = size.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, color = color,
        style = TextStyle(textDirection = if (rtl) TextDirection.Rtl else TextDirection.Content),
        modifier = if (rtl) modifier.fillMaxWidth() else modifier,
    )
}

/** the Urdu pill under a question, and the Urdu meaning while it is on */
@Composable
internal fun UrduPill(vm: PastPrepViewModel, text: String, given: String?, pp: Color) {
    if (PastPapers.isUrdu(text)) return
    Text(
        "اردو " + if (vm.urOn) "ⓧ" else "＋", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (vm.urOn) Color.White else tx(0xFFC7D2FE),
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (vm.urOn) tc(0xFF4F46E5) else Pill)
            .border(1.dp, tc(0x73A5B4FC), RoundedCornerShape(50)).clickable { vm.toggleUrdu() }.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    if (vm.urOn) {
        val u = vm.urduOf(text, given)
        val shown = u.ifBlank { if (vm.urMap == null) "اردو ترجمہ لوڈ ہو رہا ہے…" else "اس سوال کا اردو ترجمہ جلد شامل کیا جائے گا۔" }
        Text(
            PrepText.rich(shown), fontSize = if (u.isBlank()) 13.sp else 15.sp, color = if (u.isBlank()) Muted else Color.White, textAlign = TextAlign.Right,
            style = TextStyle(textDirection = TextDirection.Rtl), lineHeight = 24.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tc(0x0FFFFFFF)).padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** "English ＋/ⓧ" under a course question shown in Urdu: the original English (the same on/off setting as the اردو pill) */
@Composable
internal fun EnglishPill(vm: PastPrepViewModel, english: String, pp: Color) {
    Text(
        "English " + if (vm.urOn) "\u24E7" else "\uFF0B", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (vm.urOn) Color.White else tx(0xFFC7D2FE),
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (vm.urOn) tc(0xFF4F46E5) else Pill)
            .border(1.dp, tc(0x73A5B4FC), RoundedCornerShape(50)).clickable { vm.toggleUrdu() }.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    if (vm.urOn) QText(english, 14, false, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tc(0x0FFFFFFF)).padding(horizontal = 10.dp, vertical = 6.dp), tc(0xFFE2E8F0))
}
