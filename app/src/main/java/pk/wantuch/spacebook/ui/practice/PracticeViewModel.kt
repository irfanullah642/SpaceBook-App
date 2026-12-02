package pk.wantuch.spacebook.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.repository.PrepReader
import pk.wantuch.spacebook.domain.model.PrepSnapshot
import javax.inject.Inject

/** Practice tab state: whether test preps or study plans have been started. */
@HiltViewModel
class PracticeViewModel @Inject constructor(
    private val reader: PrepReader,
    private val prefs: PreferencesRepository,
) : ViewModel() {

    private val _prep = MutableStateFlow<PrepSnapshot?>(null)
    val prep: StateFlow<PrepSnapshot?> = _prep

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            val user = prefs.state.first().user
            val hints = listOfNotNull(user?.id?.toString(), user?.name?.takeIf { it.isNotBlank() })
            reader.read(hints)?.let { _prep.value = it }
            if (_prep.value == null) _prep.value = PrepSnapshot()
            _refreshing.value = false
        }
    }
}
