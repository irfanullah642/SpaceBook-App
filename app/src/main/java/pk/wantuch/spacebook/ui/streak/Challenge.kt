package pk.wantuch.spacebook.ui.streak

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.Mcq
import pk.wantuch.spacebook.domain.model.XP_CHALLENGE
import pk.wantuch.spacebook.domain.model.classNumber
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.repository.McqBankSource
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.ui.Fx
import pk.wantuch.spacebook.ui.play.OptionButton
import pk.wantuch.spacebook.ui.play.OptionState
import javax.inject.Inject

data class ChallengeUi(val question: Mcq? = null, val picked: Int? = null, val doneEarlier: Boolean = false, val loading: Boolean = true)

/** One question a day, the same for everybody of a class (picked by the date), worth a few extra XP. Counts once per day and into the streak. */
@HiltViewModel
class ChallengeViewModel @Inject constructor(
    private val source: McqBankSource, private val prefs: PreferencesRepository, private val play: PlayStore,
) : ViewModel() {
    private val _ui = MutableStateFlow(ChallengeUi())
    val ui: StateFlow<ChallengeUi> = _ui

    init {
        viewModelScope.launch {
            val today = todayNumber()
            val cls = classNumber(prefs.state.first().classId).let { if (it > 0) it else 6 }
            val list = source.bank().forClass(cls)
            val q = if (list.isEmpty()) null else list[Math.floorMod(today.toLong() * 7919L, list.size.toLong()).toInt()]
            _ui.value = ChallengeUi(q, null, play.state.first().challengeDone(today), false)
        }
    }

    fun pick(option: Int) {
        val q = _ui.value.question ?: return
        if (_ui.value.picked != null) return
        _ui.value = _ui.value.copy(picked = option)
        viewModelScope.launch { play.dailyChallenge(option == q.answer, q.subjectId) }
    }
}

@Composable
fun ChallengeScreen(onBack: () -> Unit, vm: ChallengeViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("‹ Back", fontSize = 15.sp) }
        Text("🧩 Daily challenge", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        val q = ui.question
        when {
            ui.loading -> Text("Loading…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            q == null -> Text("No question today. Come back tomorrow.")
            ui.doneEarlier && ui.picked == null -> {
                Text("✅ You did today's challenge. A new one comes tomorrow.", fontSize = 16.sp)
                Text("Meanwhile, a quick quiz keeps your streak growing.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                Text("Get it right for +$XP_CHALLENGE XP. One try a day.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(q.q, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                q.options.forEachIndexed { i, text ->
                    val st = when {
                        ui.picked == null -> OptionState.Idle
                        i == q.answer && i == ui.picked -> OptionState.Right
                        i == ui.picked -> OptionState.Wrong
                        i == q.answer -> OptionState.Missed
                        else -> OptionState.Dimmed
                    }
                    OptionButton(i, text, st, rtl = q.rtl, onClick = { if (ui.picked == null) { if (i == q.answer) Fx.cheer(ctx) else Fx.wrong(ctx); vm.pick(i) } })
                }
                if (ui.picked != null) {
                    Text(if (ui.picked == q.answer) "🎉 Correct! +$XP_CHALLENGE XP" else "Not this time. Right answer: ${q.options[q.answer]}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (q.explanation.isNotBlank()) Text(q.explanation, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("Done") }
                }
            }
        }
    }
}
