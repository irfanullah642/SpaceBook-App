package pk.wantuch.spacebook.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.repository.PrepReader
import pk.wantuch.spacebook.domain.model.PrepSnapshot
import javax.inject.Inject

/** Home shows what the student has started: Test Preps (PST, CT, SST ...) and Study Plans, with practice and statistics. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val reader: PrepReader,
    private val prefs: PreferencesRepository,
    private val play: PlayStore,
    private val loader: ReadinessLoader,
) : ViewModel() {

    /** how ready the learner is for the test they used last; null until they have started one */
    private val _readiness = MutableStateFlow<ReadinessUi?>(null)
    val readiness: StateFlow<ReadinessUi?> = _readiness

    /** the learner's XP, streak, goal and quests (domain.model.PlayState), the same state every answer in the app feeds */
    val playState: StateFlow<PlayState> = play.state.stateIn(viewModelScope, SharingStarted.Eagerly, PlayState())

    /** @return the XP the daily chest held (0 when it was already open today) */
    suspend fun openChest(): Int = play.openChest()

    fun setGoal(answers: Int) { viewModelScope.launch { play.setGoal(answers) } }

    /** null until the first read has finished */
    private val _prep = MutableStateFlow<PrepSnapshot?>(null)
    val prep: StateFlow<PrepSnapshot?> = _prep

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    init { refresh() }

    /** read the website's records again: on every return to Home, after practising, and on pull-to-refresh */
    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            val user = prefs.state.first().user
            val hints = listOfNotNull(user?.id?.toString(), user?.name?.takeIf { it.isNotBlank() })
            reader.read(hints)?.let { _prep.value = it }
            if (_prep.value == null) _prep.value = PrepSnapshot()       // unreadable: show the empty Home rather than a spinner for ever
            _prep.value?.let { _readiness.value = runCatching { loader.fromPrep(it) }.getOrNull() }
            _refreshing.value = false
        }
    }
}
