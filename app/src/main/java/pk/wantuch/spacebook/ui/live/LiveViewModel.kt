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
    private var poll: Job? = null
    private var credited = HashSet<Int>()
    private var misses = 0

    private suspend fun classNo() = classNumber(prefs.state.first().classId).let { if (it > 0) it else 9 }

    /** the weekly cup card and the trophy shelf of the menu */
    fun loadMenu() {
        viewModelScope.launch { (repo.cup(classNo()) as? ApiResult.Success)?.let { _cup.value = it.value } }
        viewModelScope.launch { (repo.trophies() as? ApiResult.Success)?.let { _trophies.value = it.value } }
    }

    fun playCup() = open { repo.playCup(classNo()) }
    fun quickDuel() = open { repo.duel(classNo()) }
    fun createRoom(n: Int = 10) = open { repo.createRoom(classNo(), n) }
    fun joinRoom(code: String) = open { repo.join(code.trim().uppercase()) }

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
            play.answer(s.myChoice == s.answer, "")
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
