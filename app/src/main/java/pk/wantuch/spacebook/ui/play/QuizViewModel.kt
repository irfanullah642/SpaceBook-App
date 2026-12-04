package pk.wantuch.spacebook.ui.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.repository.McqBankSource
import pk.wantuch.spacebook.domain.model.Mcq
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.model.McqBank
import pk.wantuch.spacebook.domain.repository.MistakeStore
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.ReminderScheduler
import pk.wantuch.spacebook.domain.model.XP_CORRECT
import pk.wantuch.spacebook.domain.model.XP_STAR
import pk.wantuch.spacebook.domain.model.XP_TRY
import pk.wantuch.spacebook.domain.model.classNumber
import javax.inject.Inject
import kotlin.random.Random

/** Everything the Quick Quiz screen shows. */
data class QuizUi(
    val loading: Boolean = true,
    val questions: List<Mcq> = emptyList(),
    val index: Int = 0,
    /** the option chosen for the current question, null before the student answers */
    val picked: Int? = null,
    val correct: Int = 0,
    val combo: Int = 0,
    val finished: Boolean = false,
    val xpGained: Int = 0,
    /** the heading: a subject's name, "Practise mistakes", or the plain Quick Quiz */
    val title: String = "⚡ Quick Quiz",
    val mode: QuizMode = QuizMode.MIXED,
    /** questions the learner got wrong and has not yet mastered (shown on the result: "Practise mistakes") */
    val dueMistakes: Int = 0,
    /** the learner's streak after this quiz (shown on the result), 0 until it is known */
    val streak: Int = 0,
    /** ask once, after a first finished quiz, whether to remind the learner every day */
    val offerReminder: Boolean = false,
    /** a Prep path step: what the result says about passing it, null for an ordinary quiz */
    val prepResult: String? = null,
)

enum class QuizMode { MIXED, SUBJECT, MISTAKES }

/**
 * What the next Quick Quiz should be, asked for by the screen that opens it (the Learn path's subject quiz, the result's "Practise mistakes").
 * Read once by [QuizViewModel] when it starts, then cleared.
 */
enum class PrepRunKind { STEP, TESTOUT, RESTUDY }

/**
 * A session of the Prep path (ui/prep): a step of a level (`set` is the step's required MCQs; the quiz asks the next 10 not yet answered), a level
 * "test out" (`set` is its 15 MCQs, `pass` the pass mark) or Restudy (the wrong answers that are not mastered yet).
 */
data class PrepRun(val testId: String, val level: Int, val code: String, val kind: PrepRunKind, val title: String, val set: List<Int>, val pass: Int = 0)

object QuizRequest {
    @Volatile var subjectId: String? = null
    @Volatile var mistakes: Boolean = false
    @Volatile var prep: PrepRun? = null

    fun takePrep(): PrepRun? { val p = prep; prep = null; return p }

    fun take(): Pair<String?, Boolean> { val r = subjectId to mistakes; subjectId = null; mistakes = false; return r }
}

const val QUIZ_LENGTH = 5

@HiltViewModel
class QuizViewModel @Inject constructor(
    private val source: McqBankSource,
    private val prepBank: pk.wantuch.spacebook.domain.repository.PrepBankSource,
    private val play: PlayStore,
    private val prefs: PreferencesRepository,
    private val mistakes: MistakeStore,
    private val reminders: ReminderScheduler,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {

    private val asked = context.getSharedPreferences("sb_permissions", android.content.Context.MODE_PRIVATE)

    private val _ui = MutableStateFlow(QuizUi())
    val ui: StateFlow<QuizUi> = _ui

    private var seen = emptySet<Int>()
    private var subjectId: String? = null
    private var prepRun: PrepRun? = null

    init {
        val (subject, wantMistakes) = QuizRequest.take()
        subjectId = subject
        prepRun = QuizRequest.takePrep()
        if (wantMistakes) startMistakes() else start()
    }

    /** a new quiz of [QUIZ_LENGTH] questions from the student's class (new ones each time while the bank lasts) */
    fun start() {
        viewModelScope.launch {
            _ui.value = QuizUi()
            val cls = classNumber(prefs.state.first().classId).let { if (it > 0) it else 6 }
            val bank = source.bank()
            val random = Random(System.nanoTime())
            val sid = subjectId
            val run = prepRun
            val qs = if (run != null) prepSession(run) else if (sid != null) subjectQuestions(bank, sid, cls, random) else bank.pick(cls, QUIZ_LENGTH, random, notIds = seen)
            seen = seen + qs.map { it.id }
            if (seen.size > 120) seen = qs.map { it.id }.toSet()
            val title = if (run != null) "🎯 ${run.title}" else if (sid != null) qs.firstOrNull { it.subjectId == sid }?.subject?.let { "📚 $it quiz" } ?: "⚡ Quick Quiz" else "⚡ Quick Quiz"
            _ui.value = QuizUi(loading = false, questions = qs, title = title, mode = if (sid != null || run != null) QuizMode.SUBJECT else QuizMode.MIXED, dueMistakes = if (run != null) 0 else mistakes.book().items.size)
        }
    }

    /** a short quiz of the questions the learner got wrong and that are due again; with none due it is the ordinary quiz */
    fun startMistakes() {
        viewModelScope.launch {
            _ui.value = QuizUi()
            val bank = source.bank()
            val today = todayNumber()
            val due = mistakes.book().toPractise(today, QUIZ_LENGTH).mapNotNull { bank.items.getOrNull(it.id) }
            if (due.isEmpty()) { subjectId = null; start(); return@launch }
            _ui.value = QuizUi(loading = false, questions = due, title = "🔁 Practise mistakes", mode = QuizMode.MISTAKES, dueMistakes = mistakes.book().items.size)
        }
    }

    /** the MCQs of a Prep session: a step's next 10 not yet answered (or a revision), a test-out's 15, or the Restudy ones */
    private suspend fun prepSession(run: PrepRun): List<Mcq> {
        val byId = prepBank.byId()
        val ids = when (run.kind) {
            PrepRunKind.STEP -> pk.wantuch.spacebook.domain.model.PrepPlan.nextSession(run.set, pk.wantuch.spacebook.ui.prep.PrepStore.answered(context, run.testId, run.level, run.code)).ids
            PrepRunKind.RESTUDY -> pk.wantuch.spacebook.ui.prep.PrepStore.restudy(context, run.testId).keys.take(pk.wantuch.spacebook.domain.model.PrepPlan.SESSION)
            PrepRunKind.TESTOUT -> run.set
        }
        return ids.mapNotNull { byId[it] }
    }

    /** a Prep answer: a step keeps it as answered, a wrong one goes to Restudy and two right ones in a row master it */
    private fun prepAnswered(run: PrepRun, id: Int, right: Boolean) {
        val store = pk.wantuch.spacebook.ui.prep.PrepStore
        if (run.kind == PrepRunKind.STEP) store.addAnswered(context, run.testId, run.level, run.code, id)
        if (right) store.restudyRight(context, run.testId, id) else store.restudyWrong(context, run.testId, id)
    }

    /** what the result says about a Prep session */
    private fun prepSummary(run: PrepRun, correct: Int, total: Int): String {
        val store = pk.wantuch.spacebook.ui.prep.PrepStore
        val percent = if (total == 0) 0 else correct * 100 / total
        return when (run.kind) {
            PrepRunKind.STEP -> {
                val p = pk.wantuch.spacebook.domain.model.PrepPlan.stepProgress(run.set, store.answered(context, run.testId, run.level, run.code))
                if (p.complete) "Round complete: all ${p.total} MCQs answered." else "This round: ${p.done} of ${p.total} MCQs done (${p.percent}%). Tap the node again for the next 10."
            }
            PrepRunKind.RESTUDY -> "Restudy: ${store.restudy(context, run.testId).size} left to master. Two right answers in a row master one."
            PrepRunKind.TESTOUT ->
                if (percent >= run.pass) { store.markTestedOut(context, run.testId, run.level); "Level ${run.level} tested out with $percent%. It is marked complete." }
                else "$percent% right. You need ${run.pass}% to test out of Level ${run.level}. You can try again, or work through the steps."
        }
    }

    /** [QUIZ_LENGTH] questions of one subject (new ones first); a subject with too few is topped up from the learner's class */
    private fun subjectQuestions(bank: McqBank, sid: String, cls: Int, random: Random): List<Mcq> {
        val all = bank.items.filter { it.subjectId == sid }
        val fresh = all.filter { it.id !in seen }.shuffled(random).take(QUIZ_LENGTH)
        val mine = if (fresh.isNotEmpty()) fresh else all.shuffled(random).take(QUIZ_LENGTH)   // every one was seen: start the subject again
        if (mine.size >= QUIZ_LENGTH) return mine
        return mine + bank.pick(cls, QUIZ_LENGTH - mine.size, random, notIds = seen + mine.map { it.id })
    }

    /** the answer to "remind me every day?": asked only once; yes turns the reminders on */
    fun reminderAnswer(yes: Boolean) {
        viewModelScope.launch {
            asked.edit().putBoolean("reminder_offered", true).apply()
            if (yes) { prefs.setRemindersOn(true); reminders.refresh() }
            _ui.update { it.copy(offerReminder = false) }
        }
    }

    fun pick(option: Int) {
        val s = _ui.value
        val q = s.questions.getOrNull(s.index) ?: return
        if (s.picked != null || s.finished) return
        val right = option == q.answer
        _ui.update { it.copy(picked = option, correct = it.correct + if (right) 1 else 0, combo = if (right) it.combo + 1 else 0, xpGained = it.xpGained + if (right) XP_CORRECT else XP_TRY) }
        viewModelScope.launch {
            play.answer(right, q.subjectId)
            val run = prepRun
            if (run != null) prepAnswered(run, q.id, right)
            else if (right) mistakes.right(q.id, todayNumber()) else mistakes.wrong(q.id, q.subjectId, todayNumber())
        }
    }

    fun next() {
        val s = _ui.value
        if (s.picked == null) return
        if (s.index >= s.questions.lastIndex) {
            val bonus = s.correct * XP_STAR + if (s.questions.isNotEmpty() && s.correct == s.questions.size) 10 else 0
            val run = prepRun
            val prepResult = run?.let { prepSummary(it, s.correct, s.questions.size) }
            _ui.update { it.copy(finished = true, xpGained = it.xpGained + bonus, prepResult = prepResult) }
            viewModelScope.launch {
                play.finishQuiz(s.correct, s.questions.size)
                val today = todayNumber()
                val streak = play.state.first().streakAt(today)
                val offer = !prefs.state.first().remindersOn && !asked.getBoolean("reminder_offered", false)
                _ui.update { it.copy(streak = streak, dueMistakes = if (prepRun != null) 0 else mistakes.book().items.size, offerReminder = offer) }
            }
        } else {
            _ui.update { it.copy(index = it.index + 1, picked = null) }
        }
    }
}
