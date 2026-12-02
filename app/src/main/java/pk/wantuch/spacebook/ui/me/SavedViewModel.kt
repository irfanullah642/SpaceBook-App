package pk.wantuch.spacebook.ui.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.model.SavedItems
import pk.wantuch.spacebook.domain.usecase.GuestItems
import pk.wantuch.spacebook.domain.usecase.ObserveSavedItems
import pk.wantuch.spacebook.domain.usecase.RemoveBookmark
import pk.wantuch.spacebook.domain.usecase.RemoveNote
import javax.inject.Inject

/** The Saved screen's state. It knows only the domain's use-cases, nothing of Room, the sync outbox or the preferences. */
@HiltViewModel
class SavedViewModel @Inject constructor(
    observeSaved: ObserveSavedItems,
    private val removeBookmarkUseCase: RemoveBookmark,
    private val removeNoteUseCase: RemoveNote,
    private val guestItems: GuestItems,
) : ViewModel() {
    val saved: StateFlow<SavedItems> =
        observeSaved().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedItems(emptyList(), emptyList()))

    /** bookmarks, notes and positions made on this phone before anybody signed in (shown only to a signed-in student) */
    private val guest = MutableStateFlow(0)
    val guestCount: StateFlow<Int> = guest.asStateFlow()

    init { viewModelScope.launch { guest.value = guestItems.count() } }

    fun removeBookmark(b: Bookmark) = viewModelScope.launch { removeBookmarkUseCase(b) }
    fun removeNote(n: Note) = viewModelScope.launch { removeNoteUseCase(n) }
    fun addGuestItems() = viewModelScope.launch { guest.value = guestItems.adopt() }
}
