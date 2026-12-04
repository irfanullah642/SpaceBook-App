package pk.wantuch.spacebook.ui.streak

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.DayState
import pk.wantuch.spacebook.domain.model.GOAL_CHOICES
import pk.wantuch.spacebook.domain.model.MAX_FREEZES
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.daysText
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.model.weekView
import pk.wantuch.spacebook.domain.model.weekdayLetter
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.ui.home.goalName
import javax.inject.Inject

@HiltViewModel
class StreakViewModel @Inject constructor(private val play: PlayStore) : ViewModel() {
    val state: StateFlow<PlayState> = play.state.stateIn(viewModelScope, SharingStarted.Eagerly, PlayState())
    fun setGoal(answers: Int) { viewModelScope.launch { play.setGoal(answers) } }
    fun badgesSeen() { viewModelScope.launch { play.markBadgesSeen() } }
}

private val Flame = Color(0xFFFF9F1A)
private val Green = Color(0xFF3FB950)
private val Ice = Color(0xFF4C9AFF)

/**
 * The streak screen: the streak and the best one, the last seven days, the streak freezes in hand, and the daily goal. A freeze is earned
 * every 7 days of streak and keeps the streak alive over one missed day (domain.model.PlayState). Nothing here can be bought.
 */
@Composable
fun StreakScreen(onBack: () -> Unit, onAchievements: () -> Unit = {}, vm: StreakViewModel = hiltViewModel()) {
    val play by vm.state.collectAsStateWithLifecycle()
    val today = todayNumber()
    val streak = play.streakAt(today)
    val accuracy = if (play.totalAnswered > 0) Math.round(100f * play.totalCorrect / play.totalAnswered) else 0
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", fontSize = 15.sp) }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔥", fontSize = 54.sp)
            Text("$streak", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Flame)
            Text(if (streak == 1) "day streak" else "day streak", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Best: ${daysText(play.bestStreak)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }

        Card {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                weekView(play, today).forEach { dot ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(weekdayLetter(dot.day), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.size(4.dp))
                        val (bg, mark) = when (dot.state) {
                            DayState.LEARNED -> Flame to "✓"
                            DayState.TODAY -> MaterialTheme.colorScheme.surfaceVariant to "•"
                            else -> MaterialTheme.colorScheme.surfaceVariant to ""
                        }
                        Box(Modifier.size(32.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                            Text(mark, fontWeight = FontWeight.Bold, color = if (dot.state == DayState.LEARNED) Color(0xFF3A2200) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Card {
            Text("❄️ Streak freezes: ${play.freezes} of $MAX_FREEZES", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Ice)
            Text(
                "A freeze keeps your streak alive over one day you miss. You earn one every 7 days of streak, and you can keep $MAX_FREEZES.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
            )
            if (play.freezesNeeded(today) > 0) {
                Text("A freeze is protecting your streak right now. Learn today to keep it.", fontSize = 13.sp, color = Ice, modifier = Modifier.padding(top = 6.dp))
            }
        }

        Card {
            Text("Daily goal", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GOAL_CHOICES.forEach { g ->
                    val on = g == play.dailyGoal
                    OutlinedButton(
                        onClick = { vm.setGoal(g) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (on) 2.dp else 1.dp, if (on) Green else MaterialTheme.colorScheme.outline),
                    ) { Text("${goalName(g)}\n$g", fontSize = 12.sp, textAlign = TextAlign.Center, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Text("${play.answeredAt(today)} of ${play.dailyGoal} answered today", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }

        Card {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("Level", "${play.level}")
                Stat("Answered", "${play.totalAnswered}")
                Stat("Accuracy", "$accuracy%")
            }
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        Button(onClick = { shareStreak(context, streak, play.level) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) {
            Text("Share my streak", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onAchievements, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("🏆 Achievements (${play.badges.size})", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(1.dp))
    }
}

/** A short text through the phone's share sheet (WhatsApp, SMS ...). It names no payment and no store: only the site. */
private fun shareStreak(context: android.content.Context, streak: Int, level: Int) {
    val text = if (streak > 0) "I am on a $streak-day streak on SpaceBook (level $level). Learn with me: https://spacebook.pk" else "I am learning on SpaceBook (level $level). Learn with me: https://spacebook.pk"
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(android.content.Intent.createChooser(send, "Share your streak").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) { content() }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
