package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.ti
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pk.wantuch.spacebook.domain.model.HowToSolve
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.platform.PrepText
import pk.wantuch.spacebook.domain.model.SolveItem
import pk.wantuch.spacebook.domain.model.SolveStep

/*
 * "How to solve" (Irfan, 2026-11-22): the window a maths question's button opens, like "View in Book" on the website (public/sb-pastprep.js
 * openSolve): the question with its answer marked, the steps (HowToSolve.steps: a sum worked out, or the explanation step by step), the answer,
 * then SpaceBook AI's detailed solution from the server (hidden when the AI is switched off).
 */
private val HsInk: Color get() = ti(0xFF0F172A)
private val HsNavy: Color get() = ti(0xFF0B3B8C)
private val HsMuted = Color(0xFF64748B)
private val HsGreen: Color get() = ti(0xFF047857)

@Composable
internal fun HowToSolveDialog(vm: PastPrepViewModel, item: SolveItem) {
    val local = remember(item) { HowToSolve.steps(item) }
    Dialog(onDismissRequest = { vm.closeSolve() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
            val phone = maxWidth < 600.dp
            val shape = RoundedCornerShape(if (phone) 0.dp else 16.dp)
            Surface(
                Modifier.then(if (phone) Modifier.fillMaxSize() else Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(16.dp).heightIn(max = maxHeight * .92f)),
                shape = shape, color = Color.White, shadowElevation = 12.dp,
            ) {
                Column {
                    // the head, as the "View in Book" window: title, a line under it, the round ✕
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🧮 How to solve", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = HsInk)
                            Text("Follow each step, then try a question like it yourself.", fontSize = 12.sp, color = HsMuted)
                        }
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFF1F5F9)).clickable { vm.closeSolve() },
                            contentAlignment = Alignment.Center,
                        ) { Text("✕", fontSize = 17.sp, color = HsInk) }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(ti(0xFFE2E8F0)))
                    Column(
                        Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuestionBox(item)
                        Heading("📝 Steps", null)
                        Steps(local.steps, purple = false)
                        AnswerBox("✔ Answer: " + local.answer)
                        AiPart(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionBox(item: SolveItem) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ti(0xFFF8FAFC)).border(1.dp, ti(0xFFE2E8F0), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MathText(PrepText.stem(item.q), 16, FontWeight.Bold)
        item.o.forEachIndexed { k, t ->
            val ok = k == item.a
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (ok) Color(0xFFECFDF5) else Color.White)
                    .border(1.dp, if (ok) ti(0xFF10B981) else ti(0xFFE2E8F0), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(if (ok) Color(0xFF10B981) else Color(0xFFE0EDFF)), contentAlignment = Alignment.Center) {
                    Text(('A' + k).toString(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (ok) Color.White else Color(0xFF0B63CE))
                }
                Spacer(Modifier.width(8.dp))
                MathText(t, 15, FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun Heading(text: String, small: String?) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = HsNavy)
        if (small != null) Text("  $small", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = HsMuted)
    }
}

/** numbered steps on a dashed line: blue for the book's steps, purple for SpaceBook AI's */
@Composable
private fun Steps(steps: List<SolveStep>, purple: Boolean) {
    val c1 = if (purple) Color(0xFFA78BFA) else Color(0xFF1D8BF0)
    val c2 = if (purple) Color(0xFF7C3AED) else Color(0xFF0B63CE)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, st ->
            Row {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(ti(0xFFFFFFFF)).border(1.dp, Color(0xFFDBE6F5), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (st.title.isNotBlank()) MathText(st.title, 13, FontWeight.Bold, Color(0xFF1E3A8A))
                    if (st.work.isNotBlank()) MathText(st.work, 15, FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun AnswerBox(text: String) {
    Text(
        PrepText.rich(text), fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = ti(0xFF065F46),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFECFDF5)).border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** SpaceBook AI's detailed solution: loading, the steps, or why it is not there (with Try again) */
@Composable
private fun AiPart(vm: PastPrepViewModel) {
    val r = vm.aiSolution
    if (!vm.aiLoading && (r == null || r.ai == false)) return
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(2.dp).background(Color(0xFFF1F5F9)))
    Heading("🤖 Detailed solution", "SpaceBook AI")
    when {
        vm.aiLoading -> Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF8FAFC)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), color = Color(0xFF4F46E5), strokeWidth = 2.dp)
            Text("  Working out each step…", color = HsMuted, fontSize = 14.sp)
        }
        r != null && r.ok && r.steps.isNotEmpty() -> {
            Steps(r.steps.map { SolveStep(it.title, it.work) }, purple = true)
            if (r.answer.isNotBlank()) AnswerBox("✔ " + r.answer)
        }
        r != null -> Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ti(0xFFF8FAFC)).border(1.dp, ti(0xFFCBD5E1), RoundedCornerShape(12.dp)).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(r.error ?: "The detailed solution could not be opened.", color = HsMuted, fontSize = 14.sp)
            if (!r.limit) Text(
                "Try again", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0B63CE),
                modifier = Modifier.clip(RoundedCornerShape(50)).border(1.5.dp, Color(0xFF0B63CE), RoundedCornerShape(50)).clickable { vm.retrySolve() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** text with $maths$ (as the question cards draw it), right to left when it is Urdu */
@Composable
private fun MathText(text: String, size: Int, weight: FontWeight, color: Color = HsInk) {
    val rtl = PastPapers.isUrdu(text)
    Text(
        PrepText.rich(text), fontSize = size.sp, fontWeight = weight, color = color, lineHeight = (size * 1.5f).sp,
        style = TextStyle(textDirection = if (rtl) TextDirection.Rtl else TextDirection.Content),
        modifier = if (rtl) Modifier.fillMaxWidth() else Modifier,
    )
}
