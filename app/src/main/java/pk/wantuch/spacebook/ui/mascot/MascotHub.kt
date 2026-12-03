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

/** A face Spaco makes for a moment after something happened; [token] makes two equal faces in a row still count as new. [event] is what happened (the living Spaco plays its dance or jump for it). */
data class MascotReaction(val face: MascotFace, val token: Long, val event: MascotEvent? = null)

/**
 * The one place that holds what the mascot knows and says right now: the screen, the learner's facts, the speech bubble, the last reaction,
 * the "Spaco talks" setting and which guide steps the learner has already seen. The rules are in domain/mascot (pure and tested); this object
 * only keeps the clock and the history. Everything here runs on the main thread. Screens do not talk to it directly, they use
 * [MascotScreenHint], [MascotHub.event] and the composables in MascotUi.kt (see docs/MASCOT.md).
 */
object MascotHub {
    private const val FILE = "sb_mascot"
    private const val KEY_CHATTER = "chatter"
    private const val KEY_GUIDE_SEEN = "guide_seen"
    private const val KEY_LAST_OPEN = "last_open"
    private const val COMBO_EVERY = 5
    private const val COMEBACK_AFTER_DAYS = 3
    private const val EVENING_HOUR = 18
    private const val EXAM_SOON_DAYS = 7

    var facts by mutableStateOf(MascotFacts())
        private set
    var bubble by mutableStateOf<MascotLine?>(null)
        private set
    var reaction by mutableStateOf<MascotReaction?>(null)
        private set
    /** the Settings switch "Spaco talks": off = no speech bubbles and no guide at all (faces and movement stay) */
    var chatter by mutableStateOf(true)
        private set

    private var app: Context? = null
    private val spokenAt = ArrayList<Long>()
    private val recent = ArrayList<String>()
    private val random = Random(System.nanoTime())
    private var play: PlayState? = null
    private var token = 0L
    private var run = 0
    private var seen: MutableSet<String> = HashSet()

    private fun prefs() = app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        val p = prefs()!!
        chatter = p.getBoolean(KEY_CHATTER, true)
        seen = HashSet(p.getStringSet(KEY_GUIDE_SEEN, emptySet()) ?: emptySet())
    }

    fun turnChatter(on: Boolean) {
        chatter = on
        prefs()?.edit()?.putBoolean(KEY_CHATTER, on)?.apply()
        if (!on) bubble = null
    }

    /** the system "remove animations" setting (animator scale 0): Spaco then only changes faces and blinks a little */
    fun reducedMotion(context: Context): Boolean = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (_: Exception) { false }

    // ------------------------------------------------------------------------------------------ the guide (each step once per learner)

    /** the guide ids this learner has already been shown */
    fun guideSeen(): Set<String> = seen

    fun markGuideSeen(id: String) {
        if (!seen.add(id)) return
        prefs()?.edit()?.putStringSet(KEY_GUIDE_SEEN, HashSet(seen))?.apply()
    }

    // ------------------------------------------------------------------------------------------ screen, play state, events

    fun setScreen(screen: MascotScreen, score: Int? = null) {
        val was = facts.screen
        if (facts.screen != screen || facts.scorePercent != score) facts = facts.copy(screen = screen, scorePercent = score)
        if (screen == MascotScreen.QUIZ_RESULT && was != MascotScreen.QUIZ_RESULT) event(MascotEvent.LESSON_DONE)
    }

    fun update(change: (MascotFacts) -> MascotFacts) { facts = change(facts) }

    /** the play state changed (every answer): refresh the facts and react to what just happened (every fifth right answer in a row is a combo) */
    fun onPlay(state: PlayState, today: Int) {
        val old = play
        play = state
        facts = MascotEvents.facts(facts, state, today)
        if (old == null) return
        val e = MascotEvents.diff(old, state, today).firstOrNull() ?: return
        when (e) {
            MascotEvent.RIGHT_ANSWER -> { run++; event(if (run % COMBO_EVERY == 0) MascotEvent.COMBO else e) }
            MascotEvent.WRONG_ANSWER -> { run = 0; event(e) }
            else -> event(e)
        }
    }

    /**
     * The three once-a-day moments: a wave when the learner comes back after a few days away, a worried face on a streak that is still
     * waiting in the evening, a determined one when the exam is close. Called when the app opens or the play state changes; each fires at most once a day.
     */
    fun checkDaily(today: Int, hour: Int) {
        val p = prefs() ?: return
        val last = p.getInt(KEY_LAST_OPEN, -1)
        if (last >= 0 && today - last >= COMEBACK_AFTER_DAYS) once(MascotEvent.COMEBACK, today)
        if (last != today) p.edit().putInt(KEY_LAST_OPEN, today).apply()
        val f = facts
        if (f.streak > 0 && f.answeredToday == 0 && hour >= EVENING_HOUR) once(MascotEvent.STREAK_RISK, today)
        val exam = f.examDaysLeft
        if (exam != null && exam in 1..EXAM_SOON_DAYS) once(MascotEvent.EXAM_NEAR, today)
    }

    private fun once(e: MascotEvent, today: Int) {
        val key = "daily_" + e.name
        val p = prefs() ?: return
        if (p.getInt(key, -1) == today) return
        p.edit().putInt(key, today).apply()
        event(e)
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
        reaction = MascotReaction(line.face, ++token, e)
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
