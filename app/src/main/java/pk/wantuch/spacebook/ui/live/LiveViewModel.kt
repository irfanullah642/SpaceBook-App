package pk.wantuch.spacebook.ui.live

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.ApiResult
import pk.wantuch.spacebook.domain.model.LivePhase
import pk.wantuch.spacebook.domain.model.LiveState
import pk.wantuch.spacebook.domain.model.classNumber
import pk.wantuch.spacebook.domain.repository.LiveRepository
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import javax.inject.Inject

data class LiveUi(
    val code: String? = null, val state: LiveState? = null, val busy: Boolean = false, val error: String? = null,
    /** when [state] was read, on this phone's clock: the countdown between two polls is worked out from it */
    val readAt: Long = 0L, val reconnecting: Boolean = false,
    /** the choice made on this phone for a question (shown at once, before the server's answer comes back) */
    val localChoice: Pair<Int, Int>? = null,
)

/**
 * Live duels and class rooms. The server's clock decides everything (app/Domain/Live/Live.php); this asks for the state once a second while a
 * game is open and shows it. A right or wrong answer also counts as ordinary practice (XP, streak) once its reveal is shown, once per question.
 */
@HiltViewModel
class LiveViewModel @Inject constructor(
    private val repo: LiveRepository, private val play: PlayStore, private val prefs: PreferencesRepository,
) : ViewModel() {
    private val _ui = MutableStateFlow(LiveUi())
    val ui: StateFlow<LiveUi> = _ui
    private val _cup = MutableStateFlow<pk.wantuch.spacebook.domain.model.CupInfo?>(null)
    val cup: StateFlow<pk.wantuch.spacebook.domain.model.CupInfo?> = _cup
    private val _trophies = MutableStateFlow<List<pk.wantuch.spacebook.domain.model.Trophy>>(emptyList())
    val trophies: StateFlow<List<pk.wantuch.spacebook.domain.model.Trophy>> = _trophies
    private val _cups = MutableStateFlow<pk.wantuch.spacebook.domain.model.LeagueCups?>(null)
    val cups: StateFlow<pk.wantuch.spacebook.domain.model.LeagueCups?> = _cups
    /** the three taste questions of a subject cup that is not open: the subject cup they belong to, and the questions */
    private val _preview = MutableStateFlow<Pair<pk.wantuch.spacebook.domain.model.SubjectCup, List<pk.wantuch.spacebook.domain.model.PreviewQuestion>>?>(null)
    val preview: StateFlow<Pair<pk.wantuch.spacebook.domain.model.SubjectCup, List<pk.wantuch.spacebook.domain.model.PreviewQuestion>>?> = _preview
    /** the subject of the cup being played ("" for the class cup): its answers also count for that subject's crowns */
    private var runSubject = ""
    /** the weakest subject of the class by the learner's own answers: subject id and percent right (at least 5 answers) */
    private val _weak = MutableStateFlow<Pair<String, Int>?>(null)
    val weak: StateFlow<Pair<String, Int>?> = _weak
    private var poll: Job? = null
    private var credited = HashSet<Int>()
    private var misses = 0

    private suspend fun classNo() = classNumber(prefs.state.first().classId).let { if (it > 0) it else 9 }

    /** the weekly cup card and the trophy shelf of the menu */
    fun loadMenu() {
        viewModelScope.launch {
            val cls = classNo()
            _weak.value = play.state.first().subjectStats.filter { it.key.startsWith("cls$cls-") && it.value.answered >= 5 }
                .map { it.key to (100 * it.value.correct / it.value.answered) }.minByOrNull { it.second }?.takeIf { it.second < 80 }
        }
        viewModelScope.launch { (repo.cups(classNo()) as? ApiResult.Success)?.let { _cups.value = it.value; _cup.value = it.value.classCup } }
        viewModelScope.launch { (repo.trophies() as? ApiResult.Success)?.let { _trophies.value = it.value } }
    }

    fun playCup(subject: String? = null) { runSubject = subject.orEmpty(); open { repo.playCup(classNo(), subject) } }

    fun openPreview(cup: pk.wantuch.spacebook.domain.model.SubjectCup) {
        viewModelScope.launch { (repo.preview(classNo(), cup.id) as? ApiResult.Success)?.let { _preview.value = cup to it.value } }
    }
    fun closePreview() { _preview.value = null }
    fun quickDuel() { runSubject = ""; open { repo.duel(classNo()) } }
    fun createRoom(n: Int = 10) { runSubject = ""; open { repo.createRoom(classNo(), n) } }
    fun joinRoom(code: String) { runSubject = ""; open { repo.join(code.trim().uppercase()) } }

    private fun open(call: suspend () -> ApiResult<String>) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Success -> { _ui.update { it.copy(busy = false, code = r.value, state = null) }; credited = HashSet(); startPolling(r.value) }
                is ApiResult.Failure -> _ui.update { it.copy(busy = false, error = r.message) }
            }
        }
    }

    private fun startPolling(code: String) {
        poll?.cancel()
        misses = 0
        poll = viewModelScope.launch {
            while (true) {
                when (val r = repo.state(code)) {
                    is ApiResult.Success -> { misses = 0; onState(r.value) }
                    is ApiResult.Failure -> {
                        misses++
                        if (r.code in 400..499 && r.code != 429) { _ui.update { it.copy(error = r.message, code = null, state = null) }; return@launch }
                        if (misses >= 3) _ui.update { it.copy(reconnecting = true) }
                    }
                }
                val s = _ui.value.state
                if (s?.phase == LivePhase.DONE || s?.phase == LivePhase.EXPIRED) return@launch
                delay(1000)
            }
        }
    }

    private suspend fun onState(s: LiveState) {
        if (s.phase == LivePhase.REVEAL && s.myChoice != null && s.answer != null && credited.add(s.index)) {
            play.answer(s.myChoice == s.answer, runSubject)
        }
        _ui.update { it.copy(state = s, readAt = SystemClock.elapsedRealtime(), reconnecting = false, localChoice = it.localChoice?.takeIf { c -> c.first == s.index }) }
    }

    fun start() { val c = _ui.value.code ?: return; viewModelScope.launch { repo.start(c); refreshNow(c) } }

    fun answer(choice: Int) {
        val s = _ui.value.state ?: return
        val c = _ui.value.code ?: return
        if (s.phase != LivePhase.QUESTION || s.myChoice != null || _ui.value.localChoice?.first == s.index) return
        _ui.update { it.copy(localChoice = s.index to choice) }
        viewModelScope.launch { repo.answer(c, s.index, choice); refreshNow(c) }
    }

    private suspend fun refreshNow(code: String) {
        (repo.state(code) as? ApiResult.Success)?.let { onState(it.value) }
    }

    /** back to the menu; the game on the server is simply left (a waiting room expires by itself) */
    fun leave() { poll?.cancel(); _ui.value = LiveUi() }

    override fun onCleared() { poll?.cancel() }
}
