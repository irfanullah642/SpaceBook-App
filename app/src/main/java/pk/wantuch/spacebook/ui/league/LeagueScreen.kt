package pk.wantuch.spacebook.ui.league

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.LeagueStanding
import pk.wantuch.spacebook.domain.repository.AppTuningSource
import pk.wantuch.spacebook.domain.repository.LeagueRepository
import pk.wantuch.spacebook.ui.AppViewModel
import javax.inject.Inject

/** What the League screen shows. */
sealed interface LeagueUi {
    data object Loading : LeagueUi
    /** the server has switched the league off for now (AppTuning feature "league") */
    data object Off : LeagueUi
    data class Failed(val message: String) : LeagueUi
    data class Ready(val league: LeagueStanding) : LeagueUi
}

@HiltViewModel
class LeagueViewModel @Inject constructor(
    private val repo: LeagueRepository,
    private val tuning: AppTuningSource,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {
    private val saved = context.getSharedPreferences("spacebook_store", android.content.Context.MODE_PRIVATE)
    /** the group as it was at the last look (kept on the phone), the baseline the moves are measured from for this visit */
    private var baseline: Pair<Int, List<String>>? = saved.getString("league_snap", null)?.split(";")?.takeIf { it.size == 2 }?.let { (it[0].toIntOrNull() ?: 0) to it[1].split(",").filter { n -> n.isNotBlank() } }
    private val _move = MutableStateFlow<pk.wantuch.spacebook.domain.model.LeagueMove?>(null)
    val move: StateFlow<pk.wantuch.spacebook.domain.model.LeagueMove?> = _move
    private val _ui = MutableStateFlow<LeagueUi>(LeagueUi.Loading)
    val ui: StateFlow<LeagueUi> = _ui

    fun refresh() {
        viewModelScope.launch {
            if (!tuning.current.feature("league", default = true)) { _ui.value = LeagueUi.Off; return@launch }
            if (_ui.value !is LeagueUi.Ready) _ui.value = LeagueUi.Loading
            val standing = repo.standing()
            if (standing != null) {
                val b = baseline
                val m = if (b != null) pk.wantuch.spacebook.domain.model.LeagueMove.between(b.second, b.first, standing) else null
                if (m != null && m.any) _move.value = m
                if (b == null || b.first != standing.week) baseline = standing.week to standing.members.sortedBy { it.rank }.map { it.nickname }
                saved.edit().putString("league_snap", "${standing.week};" + standing.members.sortedBy { it.rank }.joinToString(",") { it.nickname }).apply()
            }
            _ui.value = if (standing != null) LeagueUi.Ready(standing) else LeagueUi.Failed("Could not load the league. Check your internet connection and try again.")
        }
    }
}

private val Green = Color(0xFF3FB950)
private val Red = Color(0xFFF85149)
private val Gold = Color(0xFFF5C542)
private val Blue = Color(0xFF4C9AFF)

/**
 * The weekly league (SpaceBook 2.0): a group of up to 30 learners in a tier (Bronze to Diamond), ranked by the XP earned this week.
 * Only made-up nicknames are shown, there is no chat, and the XP is counted by the server from the learner's synced progress.
 */
@Composable
fun LeagueScreen(app: AppViewModel, onSignIn: () -> Unit, onLive: () -> Unit = {}, vm: LeagueViewModel = hiltViewModel()) {
    val state by app.state.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) { vm.refresh(); while (true) { kotlinx.coroutines.delay(20_000); vm.refresh() } } }   // live: the table is read again every 20 seconds while this screen is open
    val move by vm.move.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        when {
            !state.signedIn -> Message("Join the weekly league", "Sign in to compete with other learners this week. You only ever appear with a made-up nickname.", "Sign in", onSignIn)
            else -> when (val u = ui) {
                LeagueUi.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                LeagueUi.Off -> Message("The league is resting", "It is switched off for now. Keep learning: your XP still counts.", null, {})
                is LeagueUi.Failed -> Message("Something went wrong", u.message, "Try again") { vm.refresh() }
                is LeagueUi.Ready -> Board(u.league, move, onLive)
            }
        }
    }
}

@Composable
private fun Message(title: String, text: String, button: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🏆", fontSize = 48.sp)
        Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
        Text(text, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
        if (button != null) Button(onClick = onClick, shape = RoundedCornerShape(14.dp), modifier = Modifier.heightIn(min = 48.dp)) { Text(button) }
    }
}

@Composable
private fun Board(l: LeagueStanding, move: pk.wantuch.spacebook.domain.model.LeagueMove?, onLive: () -> Unit) {
    val days = daysLeft(l.endsAt)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🏆 ${l.tierName} league", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "You are ${ordinal(l.rank)} of ${l.size}" + if (days != null) " · ${if (days <= 1) "ends today" else "$days days left"}" else "",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (l.promoteTop > 0) Text("Top ${l.promoteTop} move up next week", fontSize = 12.sp, color = Green, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (move != null && move.any) item {
            Surface(shape = RoundedCornerShape(14.dp), color = (if (move.places >= 0) Green else Red).copy(alpha = .16f)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    if (move.places != 0) Text(if (move.places > 0) "▲ Up ${move.places} ${if (move.places == 1) "place" else "places"} since you last looked" else "▼ Down ${-move.places} ${if (move.places == -1) "place" else "places"}", fontWeight = FontWeight.Bold)
                    if (move.passed.isNotEmpty()) Text("You passed " + move.passed.take(3).joinToString(), fontSize = 13.sp)
                    if (move.passedBy.isNotEmpty()) Text(move.passedBy.take(3).joinToString() + " passed you. Learn a little to get back up!", fontSize = 13.sp)
                }
            }
        }
        item {
            Button(onClick = onLive, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("⚔️ Live duel and class rooms", fontWeight = FontWeight.Bold) }
        }
        items(l.members, key = { it.rank }) { m ->
            val demote = l.demoteBottom > 0 && m.rank > l.size - l.demoteBottom
            val promote = l.promoteTop > 0 && m.rank <= l.promoteTop
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (m.me) Blue.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (m.me) 2.dp else 1.dp, if (m.me) Blue else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${m.rank}", Modifier.width(28.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        color = when (m.rank) { 1 -> Gold; 2 -> Color(0xFFC0C6D4); 3 -> Color(0xFFCD8A52); else -> MaterialTheme.colorScheme.onSurfaceVariant },
                    )
                    Box(Modifier.size(32.dp).clip(CircleShape).background(avatar(m.nickname)), contentAlignment = Alignment.Center) {
                        Text(m.nickname.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text(
                        if (m.me) "${m.nickname} (you)" else m.nickname, Modifier.weight(1f).padding(horizontal = 10.dp),
                        fontWeight = if (m.me) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text("${m.xp} XP", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (promote) Green else if (demote) Red else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Text(
                "Nicknames only. No real names, no chat. XP updates a few minutes after you learn.", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
        }
    }
}

/** a colour for a nickname's round badge, the same every time */
private fun avatar(nick: String): Color {
    val palette = listOf(0xFF6B4FBB, 0xFF2F7A5B, 0xFFB4513C, 0xFF3B6FB4, 0xFF8A6D1F, 0xFF555C6E, 0xFF2A8FA0, 0xFF9B3F73)
    return Color(palette[(nick.hashCode() and 0x7fffffff) % palette.size])
}

internal fun ordinal(n: Int): String = when {
    n % 100 in 11..13 -> "${n}th"
    n % 10 == 1 -> "${n}st"
    n % 10 == 2 -> "${n}nd"
    n % 10 == 3 -> "${n}rd"
    else -> "${n}th"
}

/** whole days until the week ends (rounded up); null when the time could not be read */
internal fun daysLeft(endsAt: String, now: Long = System.currentTimeMillis()): Int? {
    if (endsAt.isBlank()) return null
    val end = runCatching { java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).parse(endsAt)?.time }.getOrNull() ?: return null
    val left = end - now
    return if (left <= 0) 0 else ((left + 86_399_999L) / 86_400_000L).toInt()
}
