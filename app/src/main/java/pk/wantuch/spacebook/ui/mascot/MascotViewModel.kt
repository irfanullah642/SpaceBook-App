package pk.wantuch.spacebook.ui.mascot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.repository.PlayStore
import javax.inject.Inject

/** The learner's play state for the mascot (null until it is loaded, so loading is never mistaken for an answer). */
@HiltViewModel
class MascotViewModel @Inject constructor(store: PlayStore) : ViewModel() {
    val play: StateFlow<PlayState?> = store.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
