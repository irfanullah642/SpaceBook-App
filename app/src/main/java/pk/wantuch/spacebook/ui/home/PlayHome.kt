package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.GOAL_CHOICES
import pk.wantuch.spacebook.domain.model.LEVEL_XP
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.ui.components.Mascot

private val Green = Color(0xFF3FB950)
private val Flame = Color(0xFFFF9F1A)
private val Gold = Color(0xFFF5C542)
private val Blue = Color(0xFF4C9AFF)

/**
 * Home's learning section (SpaceBook 2.0): the level and streak, the mascot with the one next step, today's goal and the three daily
 * quests. Everything comes from [PlayState], which every answer in the app feeds (see data/play/PlayStore.kt), so Home always shows the
 * same streak as the rest of the app. It has no view model of its own: the screen passes the state in and the actions out.
 */
@Composable
fun PlayHomeSection(
    play: PlayState,
    today: Int,
    name: String,
    coins: Int,
    continueSub: String,
    onContinue: () -> Unit,
    onChest: () -> Unit,
    onGoal: () -> Unit,
    onStreak: () -> Unit = {},
    /** words the learner learnt today (the Word Bank), and the way to open it; the row is left out without a way to open it */
    wordsToday: Int = 0,
    onWords: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val streak = play.streakAt(today)
    val xpToNext = LEVEL_XP - play.xp % LEVEL_XP
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // level, streak and coins
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Level ${play.level}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text("$xpToNext XP to Level ${play.level + 1}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LinearProgressIndicator(
                    progress = { play.levelProgress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 6.dp),
                    color = Blue, trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
            Text("🔥 $streak", Modifier.clickable(role = Role.Button, onClickLabel = "Open your streak", onClick = onStreak).heightIn(min = 40.dp).padding(horizontal = 4.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Flame)
            if (coins > 0) Text("🪙 $coins", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Gold)
        }

        // the mascot and the next step
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Mascot(diameter = 64.dp, mood = playMood(play, today))
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(playGreeting(play, today, name), Modifier.padding(horizontal = 10.dp, vertical = 8.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Button(
                    onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF06240F)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Continue", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        if (continueSub.isNotBlank()) Text(continueSub, fontSize = 12.sp)
                    }
                }
            }
        }

        // today's goal
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Today's goal", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("${minOf(play.answeredAt(today), play.dailyGoal)} / ${play.dailyGoal}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LinearProgressIndicator(
                    progress = { (play.answeredAt(today) / play.dailyGoal.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).heightIn(min = 8.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                TextButton(onClick = onGoal, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("${goalName(play.dailyGoal)} goal · change", fontSize = 12.sp, color = Blue)
                }
            }
        }

        // the three daily quests
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Daily quests", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                QuestRow("🎯", "Answer ${play.dailyGoal} questions", if (play.answersDone(today)) "Done" else "${play.answeredAt(today)}/${play.dailyGoal}", play.answersDone(today), if (play.answersDone(today)) null else onContinue)
                QuestRow("📖", "Finish 1 lesson", if (play.lessonDone(today)) "Done" else "0/1", play.lessonDone(today), if (play.lessonDone(today)) null else onContinue)
                if (onWords != null) QuestRow("📝", "Learn new words", if (wordsToday > 0) "$wordsToday today" else "Open", wordsToday > 0, onWords)
                QuestRow("🎁", "Open the daily chest", if (play.chestDone(today)) "Done" else "Ready", play.chestDone(today), if (play.chestReady(today)) onChest else null)
            }
        }
    }
}

@Composable
private fun QuestRow(icon: String, label: String, status: String, done: Boolean, onClick: (() -> Unit)?) {
    val rowMod = Modifier.fillMaxWidth().heightIn(min = 40.dp).let { if (onClick != null) it.clickable(role = Role.Button, onClickLabel = label, onClick = onClick) else it }
    Row(rowMod, verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        Text(label, Modifier.weight(1f), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(status, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (done) Green else if (onClick != null) Gold else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The daily goal the learner picks: Casual, Regular or Serious (domain.model.GOAL_CHOICES). */
@Composable
fun GoalDialog(current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("How many questions do you want to answer each day?", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GOAL_CHOICES.forEach { g ->
                    val on = g == current
                    OutlinedButton(
                        onClick = { onPick(g) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (on) 2.dp else 1.dp, if (on) Green else MaterialTheme.colorScheme.outline),
                    ) { Text("${goalName(g)} · $g questions${if (on) "  ✓" else ""}", fontWeight = if (on) FontWeight.Bold else FontWeight.Normal) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** What opening the daily chest gave. */
@Composable
fun ChestDialog(xp: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎁 Chest opened") },
        text = { Text(if (xp > 0) "+$xp XP. Come back tomorrow for the next one." else "Today's chest is already open. Come back tomorrow.") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Great") } },
    )
}
