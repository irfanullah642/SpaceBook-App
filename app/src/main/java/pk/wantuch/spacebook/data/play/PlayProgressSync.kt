package pk.wantuch.spacebook.data.play

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pk.wantuch.spacebook.data.remote.ItemDto
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.adoptRemoteProgress
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton

/** The learner's XP, streak and goal travel as one synced item of the kind "play" (server: app/Domain/Sync/Items.php). */
internal const val PLAY_KIND = "play"
internal const val PLAY_KEY = "state"

/** Receiving: the progress the account holds is merged into this phone's ([adoptRemoteProgress]). Called by the sync after every pull. */
@Singleton
class PlayProgressPull @Inject constructor(private val play: PlayStore, private val json: Json) {
    suspend fun onPulled(uid: Int, items: List<ItemDto>) {
        if (uid <= 0) return
        val item = items.filter { it.kind == PLAY_KIND && it.key == PLAY_KEY }.maxByOrNull { it.at } ?: return
        val remote = runCatching { json.decodeFromJsonElement(PlayState.serializer(), item.value) }.getOrNull() ?: return
        play.update { adoptRemoteProgress(it, remote, uid) }
    }
}

/**
 * Sending: when the progress changed and the learner has stopped for a moment, the whole state goes to the outbox as an `item.put`
 * (the sync sends it when there is a network). Only while an account is signed in on this phone and the owner's sync switch is on, the same
 * rule as the saved items. Progress that belongs to another account is not sent; this account's own comes in with the next pull.
 */
@Singleton
class PlayProgressPush @Inject constructor(
    private val play: PlayStore,
    private val prefs: pk.wantuch.spacebook.domain.repository.PreferencesRepository,
    private val sync: SyncRepository,
    private val json: Json,
) {
    data class Account(val uid: Int?, val device: Boolean, val syncOn: Boolean)

    private var last: JsonObject? = null

    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(play.state, prefs.state.map { Account(it.user?.id, it.device != null, it.syncOn) }.distinctUntilChanged()) { s, a -> s to a }
                .debounce(DEBOUNCE_MS)
                .collect { (s, a) -> runCatching { push(s, a) } }
        }
    }

    internal suspend fun push(s: PlayState, a: Account) {
        val uid = a.uid ?: return
        if (!a.device || !a.syncOn) return
        if (s.owner != 0 && s.owner != uid) return
        if (s.owner == 0) { play.update { if (it.owner == 0) it.copy(owner = uid) else it }; return }   // the state changes, so this runs again
        val value = payload(s)
        if (value == last) return
        sync.emit("item.put", buildJsonObject { put("kind", PLAY_KIND); put("key", PLAY_KEY); put("value", value); put("at", System.currentTimeMillis()) })
        last = value
    }

    /** what the server gets: the state without the phone-only owner and the newer phone-only fields (crowns, day log, reading, challenge); the server's check knows only the older ones */
    fun payload(s: PlayState): JsonObject = JsonObject((json.encodeToJsonElement(PlayState.serializer(), s) as JsonObject) - PHONE_ONLY)

    companion object {
        const val DEBOUNCE_MS = 30_000L
        private val PHONE_ONLY = setOf("owner", "subjectStats", "days", "seenBadges", "challengeDay", "readChapters", "chapterXpDay", "chapterXpToday")
    }
}
