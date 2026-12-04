package pk.wantuch.spacebook.ui.live

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.domain.model.LivePhase
import pk.wantuch.spacebook.domain.model.LivePlayer
import pk.wantuch.spacebook.domain.model.LiveState
import pk.wantuch.spacebook.ui.Fx
import pk.wantuch.spacebook.ui.play.OptionButton
import pk.wantuch.spacebook.ui.play.OptionState

/** Live play: a quick duel, or a class room with a 4-letter code. Free, nicknames only, no chat. */
@Composable
fun LiveScreen(onBack: () -> Unit, links: LeagueLinks = LeagueLinks(), nameOf: (String) -> String = { it }, vm: LiveViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s = ui.state
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = { if (ui.code != null) vm.leave() else onBack() }) { Text(if (ui.code != null) "‹ Leave" else "‹ Back", fontSize = 15.sp) }
        if (ui.reconnecting) Text("Reconnecting…", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        when {
            ui.code == null -> Lobby(ui.busy, ui.error, vm, links, nameOf)
            s != null && s.kind == "cup" && s.phase == LivePhase.DONE -> CupResult(s, vm, links)
            s == null -> Text("Connecting…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Game(s, ui.readAt, ui.localChoice, vm)
        }
    }
}

@Composable
private fun Lobby(busy: Boolean, error: String?, vm: LiveViewModel, links: LeagueLinks, nameOf: (String) -> String) {
    var code by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.loadMenu() }
    val cup by vm.cup.collectAsStateWithLifecycle()
    val trophies by vm.trophies.collectAsStateWithLifecycle()
    val cups by vm.cups.collectAsStateWithLifecycle()
    val weak by vm.weak.collectAsStateWithLifecycle()
    val taste by vm.preview.collectAsStateWithLifecycle()
    Hero(cups?.classNo ?: 0, cups?.level)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) }
    cups?.let { LevelAndPlan(it, links) }
    cup?.let { CupCard(it, cups?.level?.questions ?: 10, busy) { vm.playCup() } }
    cups?.let { c -> SubjectCups(c, busy, onPlay = { vm.playCup(it.id) }, onTaste = { vm.openPreview(it) }) }
    cups?.let { TipsCard(it.perks, weak, nameOf, links) }
    taste?.let { (cupOf, qs) -> TasteDialog(cupOf, qs, links) { vm.closePreview() } }
    if (trophies.isNotEmpty()) GradientCard(listOf(androidx.compose.ui.graphics.Color(0xFF37474F), androidx.compose.ui.graphics.Color(0xFF263238))) {
        Text("🏆 Your trophy shelf", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { trophies.take(5).forEach { Chip("${it.medal} ${weekLabel(it.week)}") } }
    }
    Text("⚔️ Play now", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.padding(top = 6.dp))
    ArenaButton("⚡", "Quick duel", "1 vs 1 on your class questions. A practice bot plays if nobody comes.", listOf(LeagueColors.pink, LeagueColors.orange), !busy) { vm.quickDuel() }
    ArenaButton("🏫", "Class room", "Make a 4-letter code. Friends or a whole class race together.", listOf(LeagueColors.green, LeagueColors.teal), !busy) { vm.createRoom(10) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            code, { code = it.filter { c -> c.isLetter() }.take(4).uppercase() }, Modifier.weight(1f), singleLine = true, label = { Text("Room code") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        Button(onClick = { vm.joinRoom(code) }, enabled = !busy && code.length == 4, modifier = Modifier.heightIn(min = 56.dp), shape = RoundedCornerShape(14.dp)) { Text("Join") }
    }
}

@Composable
private fun Game(s: LiveState, readAt: Long, localChoice: Pair<Int, Int>?, vm: LiveViewModel) {
    val ctx = LocalContext.current
    // the countdown between two polls runs on this phone's clock
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(readAt) { while (true) { now = SystemClock.elapsedRealtime(); kotlinx.coroutines.delay(100) } }
    val left = (s.remainingMs - (now - readAt)).coerceAtLeast(0)
    LaunchedEffect(s.phase, s.index) {
        when (s.phase) {
            LivePhase.REVEAL -> if (s.myChoice != null) { if (s.myChoice == s.answer) Fx.right(ctx) else Fx.wrong(ctx) }
            LivePhase.DONE -> if (s.me?.rank == 1 && s.players.size > 1) Fx.cheer(ctx)
            else -> {}
        }
    }
    when (s.phase) {
        LivePhase.WAITING -> Waiting(s, vm)
        LivePhase.COUNTDOWN -> {
            Text(if (s.isDuel) "⚔️ ${s.me?.nickname} vs ${s.rival?.nickname}" else "🏫 Room ${s.code}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Get ready…", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(left + 999) / 1000}", fontSize = 90.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Board(s)
        }
        LivePhase.QUESTION, LivePhase.REVEAL -> Question(s, left, localChoice, vm)
        LivePhase.DONE -> Result(s, vm)
        LivePhase.EXPIRED -> {
            Text("Nobody joined. Try again.", fontSize = 16.sp)
            Button(onClick = { vm.leave() }) { Text("Back") }
        }
    }
}

@Composable
private fun Waiting(s: LiveState, vm: LiveViewModel) {
    if (s.isDuel) {
        Text("⚡ Looking for an opponent…", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("A learner of your class may join any second. If nobody comes, a practice bot will play with you.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Text("🏫 Class room", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Code", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(s.code, fontSize = 56.sp, fontWeight = FontWeight.Bold, letterSpacing = 8.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(if (s.host) "Tell your friends this code. Start when everybody is in." else "Waiting for the host to start…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (s.host) Button(onClick = { vm.start() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) { Text("Start the game", fontWeight = FontWeight.Bold) }
    }
    Text("In the room (${s.players.size})", fontWeight = FontWeight.SemiBold)
    s.players.forEach { Text("• ${it.nickname}" + if (it.me) " (you)" else "", fontSize = 15.sp) }
}

@Composable
private fun Question(s: LiveState, left: Long, localChoice: Pair<Int, Int>?, vm: LiveViewModel) {
    val q = s.question ?: return
    val reveal = s.phase == LivePhase.REVEAL
    val mine = s.myChoice ?: localChoice?.takeIf { it.first == s.index }?.second
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Question ${s.index + 1} of ${s.nQ}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(q.subject, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val frac = (left.toFloat() / s.qMs).coerceIn(0f, 1f)
    val barColor = when { frac > 0.5f -> LeagueColors.green; frac > 0.25f -> LeagueColors.orange; else -> LeagueColors.red }
    if (!reveal) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LinearProgressIndicator(progress = { frac }, modifier = Modifier.weight(1f).heightIn(min = 10.dp), color = barColor, trackColor = barColor.copy(alpha = 0.2f))
            Text("${(left + 999) / 1000}s", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = barColor, modifier = Modifier.scale(if (frac < 0.25f) pulse(0.9f, 1.15f, 400) else 1f))
        }
    } else Text("Next question in ${(left + 999) / 1000}…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    GradientCard(listOf(androidx.compose.ui.graphics.Color(0xFF3949AB), androidx.compose.ui.graphics.Color(0xFF5E35B1))) {
        Text(q.q, color = androidx.compose.ui.graphics.Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
    if (q.urdu.isNotBlank()) Text(q.urdu, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    q.options.forEachIndexed { i, text ->
        val st = when {
            !reveal -> OptionState.Idle
            i == s.answer && i == mine -> OptionState.Right
            i == mine -> OptionState.Wrong
            i == s.answer -> OptionState.Missed
            else -> OptionState.Dimmed
        }
        OptionButton(i, (if (!reveal && mine == i) "✔ " else "") + text, st, rtl = q.rtl, onClick = { vm.answer(i) })
    }
    if (!reveal && mine != null) Text("Answer sent. Waiting for the others…", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (reveal) {
        val ok = mine != null && mine == s.answer
        GradientCard(if (mine == null) listOf(LeagueColors.orange, LeagueColors.gold1) else if (ok) listOf(LeagueColors.green, androidx.compose.ui.graphics.Color(0xFF64DD17)) else listOf(LeagueColors.red, LeagueColors.pink)) {
            Text(if (mine == null) "⏱ Time is up!" else if (ok) "🎉 Correct! Great job" else "💪 Not this time, next one!", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        if (s.explanation.isNotBlank()) Text(s.explanation, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else if (s.explanationLocked) Text("🔒 The explanation of this answer opens with a plan for your class.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Board(s)
}

/** the live scoreboard: rank, nickname, score, and a dot for who has already answered this question */
@Composable
private fun Board(s: LiveState) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            s.players.take(8).forEach { p -> PlayerRow(p, s.phase == LivePhase.QUESTION) }
            if (s.players.size > 8) Text("+${s.players.size - 8} more", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlayerRow(p: LivePlayer, showDot: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("${p.rank}", Modifier.padding(end = 10.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text((if (p.bot) "🤖 " else "") + p.nickname + if (p.me) " (you)" else "", Modifier.weight(1f), fontWeight = if (p.me) FontWeight.Bold else FontWeight.Normal)
        if (showDot) Text(if (p.answered) "✔" else "…", Modifier.padding(end = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${p.score}", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Result(s: LiveState, vm: LiveViewModel) {
    val me = s.me
    val won = me?.rank == 1 && s.players.size > 1
    Text(if (won) "🏆" else "🎮", fontSize = 72.sp, modifier = Modifier.fillMaxWidth().scale(pulse(0.9f, 1.12f, 700)), textAlign = TextAlign.Center)
    Text(if (won) "You won!" else if (s.isDuel) "Good game!" else "Game over", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Text(if (me != null) "You finished #${me.rank} with ${me.score} points, ${me.right} of ${s.nQ} right." else "", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { s.players.forEach { PlayerRow(it, false) } }
    }
    Button(onClick = { vm.leave(); if (s.isDuel) vm.quickDuel() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) {
        Text(if (s.isDuel) "Play another duel" else "Back", fontWeight = FontWeight.Bold)
    }
    if (s.isDuel) OutlinedButton(onClick = { vm.leave() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) { Text("Back to Live") }
}

/** 20261130 -> "30 Nov" */
private fun weekLabel(week: Int): String {
    val m = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return "${week % 100} ${m.getOrElse((week / 100) % 100 - 1) { "" }}"
}

private fun daysLeftText(endsAt: String): String {
    val end = runCatching { java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).parse(endsAt)?.time }.getOrNull() ?: return ""
    val d = ((end - System.currentTimeMillis()) / 86_400_000L).toInt()
    return if (d < 1) "ends today" else "$d days left"
}

/** this week's cup: everybody of the class gets the same ten questions, one try, a table, and a trophy for the top three */
@Composable
private fun CupCard(c: pk.wantuch.spacebook.domain.model.CupInfo, questions: Int, busy: Boolean, onPlay: () -> Unit) {
    GradientCard(listOf(LeagueColors.gold1, LeagueColors.gold2)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🏆", fontSize = 40.sp, modifier = Modifier.scale(pulse(0.95f, 1.1f, 1100)).padding(end = 10.dp))
            Column {
                Text("Weekly Cup · Class ${c.classNo}", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Text("Same $questions questions for everyone. One try. Top 3 win a trophy.", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.95f), fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Chip(daysLeftText(c.endsAt)); Chip("${c.participants} played") }
        c.top.take(5).forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(when (r.rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "${r.rank}" }, Modifier.padding(end = 10.dp), fontSize = 18.sp)
                Text(r.nickname + if (r.me) " (you)" else "", Modifier.weight(1f), color = androidx.compose.ui.graphics.Color.White, fontWeight = if (r.me) FontWeight.ExtraBold else FontWeight.Medium)
                Text("${r.points}", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (c.played && c.myRank > 5) Text("You are #${c.myRank} with ${c.myPoints} points", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.White)
        Button(
            onClick = onPlay, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color.White, contentColor = LeagueColors.gold2),
        ) { Text(if (c.played) "See my run" else "Play the cup ▶", fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun CupResult(s: LiveState, vm: LiveViewModel, links: LeagueLinks) {
    val me = s.me
    val perks = vm.cups.collectAsStateWithLifecycle().value?.perks
    var dialog by remember(perks) { mutableStateOf(perks != null && !perks.detail) }
    val allowed = rememberUpsellOnce(dialog)
    if (dialog && allowed) UpsellDialog("Why did you miss some?", listOf("A plan for your class shows the explanation after every question.", "It also opens the subject cups of your class and tells you your weakest subject.", "League itself stays free for you either way."), links) { dialog = false }
    Text("🏆", fontSize = 72.sp, modifier = Modifier.fillMaxWidth().scale(pulse(0.9f, 1.12f, 700)), textAlign = TextAlign.Center)
    Text("Cup run finished!", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Text(if (me != null) "${me.score} points, ${me.right} of ${s.nQ} right." else "", fontSize = 16.sp)
    Text("The table updates as others play. Top 3 of the week win a trophy when the week ends.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Button(onClick = { vm.leave() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("See the table", fontWeight = FontWeight.Bold) }
}
