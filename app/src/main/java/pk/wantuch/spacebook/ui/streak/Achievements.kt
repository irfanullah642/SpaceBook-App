package pk.wantuch.spacebook.ui.streak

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.domain.model.Badge
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.ui.Fx

/** All badges: the earned ones in colour, the others faded with how to earn them. A new badge is cheered once (sound) and then marked as seen. */
@Composable
fun AchievementsScreen(onBack: () -> Unit, nameOf: (String) -> String = { it }, vm: StreakViewModel = hiltViewModel()) {
    val play by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val today = todayNumber()
    val fresh = remember(play.seenBadges.size) { play.newBadges }
    LaunchedEffect(fresh.size) { if (fresh.isNotEmpty()) { Fx.cheer(ctx); vm.badgesSeen() } }
    val got = play.badges.toSet()
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("‹ Back", fontSize = 15.sp) }
        Text("🏆 Achievements", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("${got.size} of ${Badge.values().size} earned", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (fresh.isNotEmpty()) Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Text("🎉 New: " + fresh.joinToString { it.emoji + " " + it.title }, Modifier.fillMaxWidth().padding(12.dp), fontWeight = FontWeight.Bold)
        }
        Badge.values().toList().chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { b ->
                    val has = b in got
                    Surface(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(if (has) 2.dp else 1.dp, if (has) androidx.compose.ui.graphics.Color(0xFFF5C542) else MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(12.dp).alpha(if (has) 1f else .45f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(b.emoji, fontSize = 34.sp)
                            Text(b.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Text(b.hint, fontSize = 11.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (pair.size == 1) Column(Modifier.weight(1f)) {}
            }
        }
        Button(onClick = { ShareCard.share(ctx, play, today) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("Share my progress card", fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = { ParentReport.share(ctx, play, today, nameOf) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("Send weekly report to a parent") }
    }
}
