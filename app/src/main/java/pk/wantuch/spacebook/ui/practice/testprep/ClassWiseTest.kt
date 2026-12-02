package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.CoroutineScope
import pk.wantuch.spacebook.platform.ClassTests
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.platform.PrepText
import pk.wantuch.spacebook.domain.model.HowToSolve
import pk.wantuch.spacebook.domain.model.SolveItem

/** The Subject wise test (the website's ct* functions): Class and Book pickers, Download / Print, then the book's paper one MCQ at a time */
internal fun LazyListScope.classWise(
    vm: PastPrepViewModel, pp: Color, scope: CoroutineScope, list: LazyListState, nav: DeckNav,
    onOpenBook: (String, Int) -> Unit, secs: Int, onPause: () -> Unit, inline: Boolean, onFocus: () -> Unit, rng: RangeSel?, onDownload: (Boolean) -> Unit,
) {
    val b = vm.ctBook
    when {
        vm.loading -> item(key = "ct-wait") {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = pp) }
        }
        vm.ctBooks.isEmpty() -> item(key = "ct-none") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Empty("Class ${vm.cls} papers are being added.\nTry another class above.") }
        }
        b == null || vm.failed -> item(key = "ct-fail") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Empty("This paper could not be opened. A paper downloads the first time you open it (then it works offline): check your internet and try again.")
                SmallButton("Try again", pp) { vm.retry() }
            }
        }
        b.qs.isEmpty() -> item(key = "ct-empty") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Empty("${b.name} has no exam-style MCQs yet. They are being added.") }
        }
        else -> {
            val total = b.qs.size
            val pages = ClassTests.pages(total)
            val page = vm.page.coerceIn(0, pages - 1)
            item(key = "ct-head") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📚 Class ${b.cls} · ${b.name} · $total MCQs", fontSize = 10.sp, color = Muted, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (total < ClassTests.FULL) Text(
                        "This book has $total exam-style MCQs so far; more are being added to make ${ClassTests.FULL}.",
                        fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tf(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tc(0xFFFEF3C7))
                            .border(1.dp, tc(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            if (inline) deckItem("ct-deck-${b.s}", nav) { i -> CtCard(vm, i + 1, nav, onOpenBook) }
            else item(key = "ct-go") { StartPractice("Subject Wise · ${b.name}", nav, onFocus) }
            if (inline && pages > 1) item(key = "ct-pager") {
                Pager(pages, page, total, Blue) { i -> vm.selectPage(i); nav.go(i * PER_PAGE) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CtBar(vm: PastPrepViewModel, pp: Color, secs: Int, onPause: () -> Unit, rng: RangeSel?, onDownload: () -> Unit) {
    // one tidy block (Irfan, 2026-11-24): time · Download / Print · pause, then the class and book pickers side by side
    val books = vm.ctBooks
    ControlsTop(secs, onPause) { if (books.isNotEmpty()) SmallButton("⬇️ Download / Print", pp, enabled = vm.ctBook != null, onClick = onDownload) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rng != null) {   // one subject, class to class: only the classes of the range, the subject is fixed
            Picker("", rng.classes.map { "Class $it" }, rng.classes.indexOf(vm.cls).coerceAtLeast(0), pp, Modifier.weight(.4f), fill = true) { i ->
                val c = rng.classes[i]; vm.selectClass(c); vm.selectBook("cls$c-${rng.key}")
            }
            Text("📚 " + rng.name, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(.6f).clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp))
        } else {
        Picker("", (1..12).map { "Class $it" }, vm.cls - 1, pp, Modifier.weight(.36f), fill = true) { vm.selectClass(it + 1) }
        if (books.isNotEmpty()) Picker("", books.map { "${it.name} · ${it.n} MCQs" }, books.indexOfFirst { it.s == vm.ctBookId }, pp, Modifier.weight(.64f), fill = true) { vm.selectBook(books[it].s) }
        }
    }
    Hint("One paper per book · 🔄 Change question gives up to 10 more from the same chapter")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CtCard(vm: PastPrepViewModel, n: Int, nav: DeckNav, onOpenBook: (String, Int) -> Unit) {
    val b = vm.ctBook ?: return
    val pk = vm.ctPick(n) ?: return
    val it = pk.item
    val chosen = vm.ctChosen(pk)
    QCard(false, nav, n - 1) {
        Meta("Class ${b.cls}", ChipBlue, Color.White, it.t.orEmpty(), if (pk.total > 1) "${pk.pos + 1} / ${pk.total}" else "")
        val stem = PrepText.stem(it.q)
        QText(stem, 15, true)
        UrduPill(vm, stem, it.ur, Blue)
        Options(it.o, it.a, chosen, false) { k -> vm.ctAnswer(n, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e) { vm.ctReset(n) }
        PracticeActs(vm, vm.bmCt(n), pk.total > 1, { vm.ctChange(n) }, { onOpenBook(b.s, maxOf(0, it.u)) }, nav, n - 1,
            if (HowToSolve.isMath(it.q, it.o, b.s)) SolveItem(it.q, it.o, it.a, it.e.orEmpty()) else null, bookLocked = vm.bookLocked(b.s, it.u))
    }
}

/** The Class wise Test (the website's cw* functions): one paper per class from all its books, only the MCQs that fit this test. Class N has
 *  N x 100 MCQs and each can be changed N-1 times; one at a time, with a short pager (Class 12 has up to 120 blocks of ten). */
internal fun LazyListScope.wholeClass(
    vm: PastPrepViewModel, track: TestTrack, pp: Color, scope: CoroutineScope, list: LazyListState, nav: DeckNav,
    onOpenBook: (String, Int) -> Unit, secs: Int, onPause: () -> Unit, inline: Boolean, onFocus: () -> Unit, onDownload: (Boolean) -> Unit,
) {
    val c = vm.cw
    when {
        vm.loading -> item(key = "cw-wait") {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = pp) }
        }
        vm.failed -> item(key = "cw-fail") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Empty("This test could not be opened. A test downloads the first time you open it (then it works offline): check your internet and try again.")
                SmallButton("Try again", pp) { vm.retry() }
            }
        }
        c == null || c.n == 0 -> item(key = "cw-none") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Empty("No Class ${vm.cls} MCQs fit ${track.title} yet.\nThey are being added. Try another class above.") }
        }
        else -> {
            val total = c.n
            val pages = ClassTests.pages(total)
            val page = vm.page.coerceIn(0, pages - 1)
            val onPage: (Int) -> Unit = { i -> val p = i.coerceIn(0, pages - 1); vm.selectPage(p); nav.go(p * PER_PAGE) }
            item(key = "cw-head") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏫 Class ${vm.cls} · all books · $total MCQs for ${track.title} · " +
                        (if (c.ch > 0) "up to ${c.ch} change${if (c.ch == 1) "" else "s"} per question" else "no changes in Class 1"),
                        fontSize = 10.sp, color = Muted, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (total < c.target) Text(
                        "Class ${vm.cls} has $total MCQs that fit ${track.title} so far, out of ${c.target}. More are being added; no unrelated questions are used to fill the gap.",
                        fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tf(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tc(0xFFFEF3C7))
                            .border(1.dp, tc(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            if (inline) deckItem("cw-deck-${vm.cls}", nav) { i -> CwCard(vm, i + 1, nav, onOpenBook) }
            else item(key = "cw-go") { StartPractice("Class Wise · Class ${vm.cls} · ${track.title}", nav, onFocus) }
            if (inline && pages > 1) item(key = "cw-pager") { Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { ShortPager(pages, page, total, Blue, onPage) } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CwBar(vm: PastPrepViewModel, track: TestTrack, pp: Color, secs: Int, onPause: () -> Unit, onDownload: () -> Unit) {
    // one tidy block (Irfan, 2026-11-24): time · Download / Print · pause, then the class picker
    val c = vm.cw
    ControlsTop(secs, onPause) { if (c != null && c.n > 0) SmallButton("⬇️ Download / Print", pp, onClick = onDownload) }
    Picker("", (1..12).map { "Class $it · ${ClassTests.cwTarget(it)} MCQs" }, vm.cls - 1, pp, Modifier.fillMaxWidth().padding(top = 8.dp), fill = true) { vm.selectClass(it + 1) }
    val ch = ClassTests.cwChanges(vm.cls)
    Hint("All the books of Class ${vm.cls}, only MCQs that fit ${track.title} · " +
        (if (ch > 0) "🔄 each question can be changed $ch time${if (ch == 1) "" else "s"}" else "Class 1 questions cannot be changed"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CwCard(vm: PastPrepViewModel, n: Int, nav: DeckNav, onOpenBook: (String, Int) -> Unit) {
    val pk = vm.cwPick(n) ?: return
    val it = pk.ref.item
    val chosen = vm.cwChosen(pk)
    QCard(false, nav, n - 1) {
        Meta("Class ${vm.cls}", ChipBlue, Color.White, it.t.orEmpty(), if (pk.total > 1) "${pk.pos + 1} / ${pk.total}" else "")
        val stem = PrepText.stem(it.q)
        QText(stem, 15, true)
        UrduPill(vm, stem, it.ur, Blue)
        Options(it.o, it.a, chosen, false) { k -> vm.cwAnswer(n, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e) { vm.cwReset(n) }
        if (pk.total < 2 && vm.cls == 1) Text("Class 1 questions cannot be changed.", fontSize = 11.5.sp, color = Muted)
        PracticeActs(vm, vm.bmCw(n), pk.total > 1, { vm.cwChange(n) }, { onOpenBook(pk.ref.s, maxOf(0, it.u)) }, nav, n - 1,
            if (HowToSolve.isMath(it.q, it.o, pk.ref.s)) SolveItem(it.q, it.o, it.a, it.e.orEmpty()) else null, bookLocked = vm.bookLocked(pk.ref.s, it.u))
    }
}
