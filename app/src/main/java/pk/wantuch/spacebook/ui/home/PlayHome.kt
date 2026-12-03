package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.GOAL_CHOICES

private val Green = Color(0xFF3FB950)

/* The daily-goal and chest dialogs of Home (the Home screen itself is HomeV3.kt). */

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
