package pk.wantuch.spacebook.ui.live

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.LeagueCups
import pk.wantuch.spacebook.domain.model.LeagueLevel
import pk.wantuch.spacebook.domain.model.LeaguePerks
import pk.wantuch.spacebook.domain.model.PreviewQuestion
import pk.wantuch.spacebook.domain.model.SubjectCup
import pk.wantuch.spacebook.ui.play.OptionButton
import pk.wantuch.spacebook.ui.play.OptionState

/** Where the League screens can send the learner (set by AppNav). */
data class LeagueLinks(
    val onPlans: () -> Unit = {}, val onParent: () -> Unit = {}, val onManifest: () -> Unit = {},
    val onSubject: (String) -> Unit = {}, val onPrep: () -> Unit = {},
)

/** "Board level · 15 questions · 12 s each": how hard the cups are for this class, in words a learner understands */
fun levelLine(l: LeagueLevel) = "${l.name} level · ${l.questions} questions · ${l.seconds} s each" + if (l.speedBonus >= 150) " · speed counts a lot" else if (l.speedBonus >= 100) " · speed counts" else ""

/** at most one upsell dialog a day: true the first time it is asked on a day (and remembers it) */
fun upsellAllowedToday(ctx: Context): Boolean {
    val p = ctx.getSharedPreferences("spacebook_store", Context.MODE_PRIVATE)
    val today = (System.currentTimeMillis() / 86_400_000L).toInt()
    if (p.getInt("league_upsell_day", -1) == today) return false
    p.edit().putInt("league_upsell_day", today).apply()
    return true
}

@Composable
fun LevelAndPlan(c: LeagueCups, links: LeagueLinks) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).clickable(onClick = links.onManifest).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (c.perks.paid) "🎫" else "🎁", fontSize = 24.sp, modifier = Modifier.padding(end = 10.dp))
        Column(Modifier.weight(1f)) {
            Text(if (c.perks.paid) "Your plan: ${c.perks.planLabel}" else "League is free for you", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(if (c.perks.paid) "Explanations, subject cups and study tips are on." else "A plan adds explanations, subject cups and study tips.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("What do I get? ›", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** the weekly cups of the subjects of the class as colourful tiles: open ones are played, the others give a three-question taste */
@Composable
fun SubjectCups(c: LeagueCups, busy: Boolean, onPlay: (SubjectCup) -> Unit, onTaste: (SubjectCup) -> Unit) {
    if (c.subjects.isEmpty()) return
    Text("📚 Subject cups", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.padding(top = 6.dp))
    Text("A new cup every week for each book. Same questions for the whole class.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    c.subjects.chunked(2).forEachIndexed { row, pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEachIndexed { k, s ->
                val colors = LeagueColors.tiles[(row * 2 + k) % LeagueColors.tiles.size].let { if (s.open) it else it.map { c2 -> c2.copy(alpha = 0.55f) } }
                GradientCard(colors, Modifier.weight(1f), onClick = { if (s.open) { if (!busy) onPlay(s) } else onTaste(s) }) {
                    Text(subjectEmoji(s.name), fontSize = 34.sp)
                    Text(s.name, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 2)
                    Chip(
                        when {
                            !s.open -> "🔒 Try 3 free"
                            s.played -> "#${s.myRank} · ${s.myPoints} pts"
                            else -> "▶ Play now"
                        },
                    )
                    Text("${s.participants} played", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                }
            }
            if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        }
    }
}

/** the learner's weakest subject (from their own answers) with a way to practise it, or an honest note about what a plan adds */
@Composable
fun TipsCard(perks: LeaguePerks, weak: Pair<String, Int>?, nameOf: (String) -> String, links: LeagueLinks) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("💡 Study tip", fontWeight = FontWeight.Bold)
            if (perks.tips) {
                if (weak != null) {
                    Text("${nameOf(weak.first)} is your weakest subject: ${weak.second}% right so far. Read its chapters, then play its cup again.", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { links.onSubject(weak.first) }, shape = RoundedCornerShape(12.dp)) { Text("Open ${nameOf(weak.first)}", maxLines = 1) }
                        if (perks.prep) OutlinedButton(onClick = links.onPrep, shape = RoundedCornerShape(12.dp)) { Text("Tests Prep") }
                    }
                } else Text("Answer a few more questions and SpaceBook will show which subject needs your time.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("With a plan for your class, SpaceBook tells you your weakest subject after the cup and opens its chapters for you.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = links.onManifest, shape = RoundedCornerShape(12.dp)) { Text("See what a plan gives") }
            }
        }
    }
}

/** Honest benefits and a clear way out. "Ask a parent" is for young learners who cannot pay themselves. */
@Composable
fun UpsellDialog(title: String, lines: List<String>, links: LeagueLinks, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { lines.forEach { Text("• $it", fontSize = 14.sp) } } },
        confirmButton = { Button(onClick = { onDismiss(); links.onPlans() }) { Text("See plans") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onDismiss(); links.onParent() }) { Text("Ask a parent") }
                TextButton(onClick = onDismiss) { Text("Not now") }
            }
        },
    )
}

/** three questions of a subject whose cup is not open: checked on the phone, nothing is scored */
@Composable
fun TasteDialog(cup: SubjectCup, questions: List<PreviewQuestion>, links: LeagueLinks, onDismiss: () -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    var right by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    val q = questions.getOrNull(i)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(cup.name + " · taste", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (q != null) {
                    Text("Question ${i + 1} of ${questions.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(q.q, fontWeight = FontWeight.SemiBold)
                    q.options.forEachIndexed { k, t ->
                        val st = when {
                            picked == null -> OptionState.Idle
                            k == q.answer && k == picked -> OptionState.Right
                            k == picked -> OptionState.Wrong
                            k == q.answer -> OptionState.Missed
                            else -> OptionState.Dimmed
                        }
                        OptionButton(k, t, st, rtl = q.rtl, onClick = { if (picked == null) { picked = k; if (k == q.answer) right++ } })
                    }
                } else {
                    Text("You got $right of ${questions.size}.", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("The full ${cup.name} cup has ${cup.questions} questions in its bank, a table for your class and an explanation after every question. It opens with a plan for your class or for this subject.", fontSize = 14.sp)
                }
            }
        },
        confirmButton = {
            if (q != null) Button(onClick = { i++; picked = null }, enabled = picked != null) { Text(if (i + 1 < questions.size) "Next" else "Finish") }
            else Button(onClick = { onDismiss(); links.onPlans() }) { Text("See plans") }
        },
        dismissButton = {
            Row {
                if (q == null) TextButton(onClick = { onDismiss(); links.onParent() }) { Text("Ask a parent") }
                TextButton(onClick = onDismiss) { Text(if (q == null) "Not now" else "Close") }
            }
        },
    )
}

@Composable
fun rememberUpsellOnce(show: Boolean): Boolean {
    val ctx = LocalContext.current
    return remember(show) { show && upsellAllowedToday(ctx) }
}
