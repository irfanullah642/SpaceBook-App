package pk.wantuch.spacebook.ui.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.ui.home.ReadinessLoader
import pk.wantuch.spacebook.ui.home.ReadinessUi
import javax.inject.Inject

/** The Jobs screen shows the learner's readiness for the test they practise, so a job and its test come together. */
@HiltViewModel
class JobsViewModel @Inject constructor(private val loader: ReadinessLoader) : ViewModel() {
    private val _readiness = MutableStateFlow<ReadinessUi?>(null)
    val readiness: StateFlow<ReadinessUi?> = _readiness

    init { viewModelScope.launch { _readiness.value = runCatching { loader.load() }.getOrNull() } }
}
