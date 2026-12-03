package pk.wantuch.spacebook.ui.mascot

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import pk.wantuch.spacebook.domain.mascot.MascotEvent
import pk.wantuch.spacebook.domain.mascot.MascotEvents
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotFacts
import pk.wantuch.spacebook.domain.mascot.MascotLine
import pk.wantuch.spacebook.domain.mascot.MascotLines
import pk.wantuch.spacebook.domain.mascot.MascotPacing
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.domain.model.PlayState
import kotlin.random.Random

/** A face Spaco makes for a moment after something happened; [token] makes two equal faces in a row still count as new. */
data class MascotReaction(val face: MascotFace, val token: Long)

/**
 * The one place that holds what the mascot knows and says right now: the screen, the learner's facts, the speech bubble, the last reaction,
 * and the "chatter" setting. The rules are in domain/mascot (pure and tested); this object only keeps the clock and the history.
 * Everything here runs on the main thread. Screens do not talk to it directly, they use [MascotScreenHint], [MascotHub.event] and the composables
 * in MascotUi.kt (see docs/MASCOT.md).
 */
object MascotHub {
    private const val FILE = "sb_mascot"
    private const val KEY_CHATTER = "chatter"

    var facts by mutableStateOf(MascotFacts())
        private set
    var bubble by mutableStateOf<MascotLine?>(null)
        private set
    var reaction by mutableStateOf<MascotReaction?>(null)
        private set
    /** the Settings switch "Mascot chatter": off = no speech bubbles at all (faces still move) */
    var chatter by mutableStateOf(true)
        private set

    private var app: Context? = null
    private val spokenAt = ArrayList<Long>()
    private val recent = ArrayList<String>()
    private val random = Random(System.nanoTime())
    private var play: PlayState? = null
    private var token = 0L

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        chatter = app!!.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_CHATTER, true)
    }

    fun turnChatter(on: Boolean) {
        chatter = on
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putBoolean(KEY_CHATTER, on)?.apply()
        if (!on) bubble = null
    }

    /** the system "remove animations" setting (animator scale 0): Spaco then never walks and almost never redraws */
    fun reducedMotion(context: Context): Boolean = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (_: Exception) { false }

    fun setScreen(screen: MascotScreen, score: Int? = null) {
        if (facts.screen != screen || facts.scorePercent != score) facts = facts.copy(screen = screen, scorePercent = score)
    }

    fun update(change: (MascotFacts) -> MascotFacts) { facts = change(facts) }

    /** the play state changed (every answer): refresh the facts and react to what just happened */
    fun onPlay(state: PlayState, today: Int) {
        val old = play
        play = state
        facts = MascotEvents.facts(facts, state, today)
        if (old != null) MascotEvents.diff(old, state, today).firstOrNull()?.let { event(it) }
    }

    fun setOffline(offline: Boolean) {
        if (facts.offline == offline) return
        facts = facts.copy(offline = offline)
        event(if (offline) MascotEvent.WENT_OFFLINE else MascotEvent.BACK_ONLINE)
    }

    /** Something happened: Spaco always makes the face; it speaks only when the pacing rules allow. Call this from any screen. */
    fun event(e: MascotEvent) {
        val now = System.currentTimeMillis()
        val line = MascotLines.forEvent(e, recent, random)
        reaction = MascotReaction(line.face, ++token)
        if (MascotPacing.canReact(e, now, spokenAt, chatter)) say(line, now)
    }

    /** a line for this screen, if the 45-second gap and the hourly cap allow; true when something was said */
    fun tryChatter(): Boolean {
        val now = System.currentTimeMillis()
        if (bubble != null || !MascotPacing.canChatter(now, spokenAt, chatter)) return false
        say(MascotLines.forScreen(facts, recent, random), now)
        return true
    }

    private fun say(line: MascotLine, now: Long) {
        spokenAt += now
        val kept = MascotPacing.trim(spokenAt, now); spokenAt.clear(); spokenAt.addAll(kept)
        recent += line.text
        while (recent.size > 12) recent.removeAt(0)
        bubble = line
    }

    fun clearBubble(line: MascotLine) { if (bubble === line) bubble = null }
}
