package pk.wantuch.spacebook.domain.repository

import kotlinx.coroutines.flow.StateFlow
import pk.wantuch.spacebook.domain.model.DownloadItem
import pk.wantuch.spacebook.domain.model.DownloadProgress
import pk.wantuch.spacebook.domain.model.OfflineMap
import pk.wantuch.spacebook.domain.model.OfflineStat

/** The books kept on this phone: what is stored, what is missing, downloading and removing. The data layer implements it (data.offline.OfflineRepositoryImpl); screens and use-cases depend on this interface only. */
interface OfflineRepository {
    val progress: StateFlow<DownloadProgress?>
    fun report(p: DownloadProgress?)
    val revision: StateFlow<Int>
    fun touch()
    suspend fun map(refresh: Boolean = false): OfflineMap
    fun items(map: OfflineMap, subjectIds: Collection<String>): List<DownloadItem>
    fun chapterItems(map: OfflineMap, subjectId: String, chapter: Int): List<DownloadItem>
    fun chapterMissingBytes(map: OfflineMap, subjectId: String, chapter: Int): Long
    fun subjectIdsOfClass(map: OfflineMap, classId: String): List<String>
    fun allSubjectIds(map: OfflineMap): List<String>
    fun stat(map: OfflineMap, subjectIds: Collection<String>, known: MutableMap<String, Boolean>? = null): OfflineStat
    suspend fun remove(map: OfflineMap, subjectIds: Collection<String>)
    fun start(subjectIds: Collection<String>, label: String, chapter: Int = -1)
    fun cancel()
    fun usedBytes(): Long
}
