package pk.wantuch.spacebook.ui.plans

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.daysText
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.ui.AppViewModel
import javax.inject.Inject

@HiltViewModel
class AskParentViewModel @Inject constructor(play: PlayStore) : ViewModel() {
    val state: StateFlow<PlayState> = play.state.stateIn(viewModelScope, SharingStarted.Eagerly, PlayState())
}

/**
 * The WhatsApp message a young learner sends a parent to ask for a plan. It carries the learner's progress (what a parent wants to see) and
 * NO link and no payment details: Google Play allows payment only inside the app, so the parent comes to the learner's phone and taps Unlock,
 * where the parental gate and Google's own approval follow. See [parentMessage].
 */
@Composable
fun AskParentScreen(app: AppViewModel, onBack: () -> Unit, vm: AskParentViewModel = hiltViewModel()) {
    val play by vm.state.collectAsStateWithLifecycle()
    val state by app.state.collectAsStateWithLifecycle()
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val className = catalog?.cls(state.classId)?.name.orEmpty()
    val today = todayNumber()
    val message = parentMessage(play, today, className)
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("‹ Back", fontSize = 15.sp) }
        Text("Ask a parent", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
        Text("This message goes to your parent on WhatsApp.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1F4D36)) {
            Text(message, Modifier.padding(14.dp), fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFFD6F5E0))
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("What your parent can see", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Fact("Streak", daysText(play.streakAt(today)))
                Fact("Level", "${play.level}")
                Fact("Questions answered", "${play.totalAnswered}")
                Fact("Answered right", if (play.totalAnswered > 0) "${Math.round(100f * play.totalCorrect / play.totalAnswered)}%" else "-")
            }
        }
        Text("Your parent buys the plan inside the SpaceBook app, with their own Google Play account. Google Play shows the price and asks for their approval.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(
            onClick = { sendWhatsApp(context, message) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color(0xFF04230F)),
        ) { Text("Send on WhatsApp", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** the text of the message (pure, so it is tested): progress first, then what to do; never a link or a price */
fun parentMessage(play: PlayState, today: Int, className: String): String {
    val streak = play.streakAt(today)
    val progress = if (streak > 0) "I have a $streak-day streak (level ${play.level})." else "I am on level ${play.level}."
    val what = if (className.isNotBlank()) "the next chapters of $className" else "the next chapters"
    return "Assalam o Alaikum. I am learning on SpaceBook. $progress To open $what I need a plan. Please buy it for me in the SpaceBook app on Google Play: on my phone tap Unlock, or open SpaceBook on your phone and sign in with my account. Google Play asks for your approval, and the plan starts at once."
}

private fun sendWhatsApp(context: android.content.Context, text: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=" + Uri.encode(text))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        // WhatsApp is not there: the phone's own share sheet
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        runCatching { context.startActivity(Intent.createChooser(send, "Send to a parent").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
