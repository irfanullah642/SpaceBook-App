package pk.wantuch.spacebook.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pk.wantuch.spacebook.domain.repository.CatalogRepository
import pk.wantuch.spacebook.domain.repository.OfflineRepository
import pk.wantuch.spacebook.domain.repository.PrivateFile
import pk.wantuch.spacebook.domain.repository.PrivateFileStore
import java.io.File
import javax.inject.Inject

/** The private downloads (domain PrivateFileStore) and the offline books of each class that are on this phone. */
@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val store: PrivateFileStore,
    private val offline: OfflineRepository,
    catalogRepo: CatalogRepository,
) : ViewModel() {
    /** one class's books kept offline */
    data class BookRow(val classId: String, val name: String, val subjectIds: List<String>, val bytes: Long)

    private val _files = MutableStateFlow<List<PrivateFile>?>(null)
    /** null until the first listing is read */
    val files: StateFlow<List<PrivateFile>?> = _files.asStateFlow()

    val books: StateFlow<List<BookRow>> = combine(offline.revision, catalogRepo.catalog) { _, catalog ->
        val map = offline.map()
        val known = HashMap<String, Boolean>()
        catalog?.classes.orEmpty().mapNotNull { c ->
            val ids = offline.subjectIdsOfClass(map, c.id)
            if (ids.isEmpty()) null else offline.stat(map, ids, known).let { st -> if (st.doneBytes > 0) BookRow(c.id, c.name, ids, st.doneBytes) else null }
        }
    }.catch { emit(emptyList()) }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { reload() }

    fun reload() { viewModelScope.launch { _files.value = withContext(Dispatchers.IO) { runCatching { store.list() }.getOrDefault(emptyList()) } } }
    fun delete(id: String) { viewModelScope.launch { withContext(Dispatchers.IO) { store.delete(id) }; reload() } }
    fun deleteAll() { viewModelScope.launch { withContext(Dispatchers.IO) { store.deleteAll() }; reload() } }
    fun removeBooks(b: BookRow) { viewModelScope.launch { offline.remove(offline.map(), b.subjectIds) } }

    /** the decrypted copy for the viewer, or null when it cannot be read */
    suspend fun openTemp(id: String): File? = withContext(Dispatchers.IO) { store.openTemp(id) }
    fun clearTemp() { store.clearTemp() }
}
