package pk.wantuch.spacebook.domain.model

import kotlin.math.pow
import kotlin.math.roundToInt

/** One finished practice or mock session of a test (PST, CT ...): when it ended, how many questions and how many were right. */
data class SessionResult(val ts: Long, val answered: Int, val correct: Int)

/** One answered question with its subject (kept by the 10-MCQ exam in the phone's own database). */
data class SubjectAttempt(val subject: String, val correct: Boolean, val ts: Long)

data class SubjectScore(val subject: String, val answered: Int, val percent: Int)

enum class ReadinessBand { NEEDS_WORK, GETTING_THERE, READY }

/**
 * How ready a learner is for a test, from what they actually answered. Newer answers count more (an answer loses half its weight every
 * [ReadinessCalc.HALF_LIFE_DAYS] days), so the score follows the learner's progress. With fewer than [ReadinessCalc.MIN_ANSWERS] answers
 * there is not enough to say anything: [enough] is false and the screen asks for a first test instead of showing a number.
 */
data class Readiness(
    val percent: Int,
    val answered: Int,
    val enough: Boolean,
    val subjects: List<SubjectScore>,
    /** the weakest subjects (at most [ReadinessCalc.MAX_WEAK]) that have enough answers to judge */
    val weak: List<String>,
) {
    val band: ReadinessBand
        get() = when {
            percent >= ReadinessCalc.READY_FROM -> ReadinessBand.READY
            percent >= ReadinessCalc.GETTING_THERE_FROM -> ReadinessBand.GETTING_THERE
            else -> ReadinessBand.NEEDS_WORK
        }
}

object ReadinessCalc {
    const val MIN_ANSWERS = 30
    const val HALF_LIFE_DAYS = 21.0
    const val MIN_SUBJECT = 5
    const val WEAK_BELOW = 60
    const val MAX_WEAK = 3
    const val READY_FROM = 80
    const val GETTING_THERE_FROM = 60
    private const val DAY_MS = 86_400_000.0

    private fun weight(ts: Long, now: Long): Double {
        val ageDays = ((now - ts).coerceAtLeast(0)) / DAY_MS
        return 0.5.pow(ageDays / HALF_LIFE_DAYS)
    }

    /**
     * @param sessions finished sessions of the test (every mode); a session counts by how many questions it held
     * @param attempts single answers with their subject, used for the subject bars and the weak list
     * When there are no sessions, the single answers give the overall score too.
     */
    fun of(sessions: List<SessionResult>, attempts: List<SubjectAttempt>, now: Long): Readiness {
        val valid = sessions.filter { it.answered > 0 && it.correct in 0..it.answered }
        var total = 0
        var num = 0.0
        var den = 0.0
        if (valid.isNotEmpty()) {
            for (s in valid) { val w = weight(s.ts, now) * s.answered; num += w * s.correct / s.answered; den += w; total += s.answered }
        } else {
            for (a in attempts) { val w = weight(a.ts, now); num += if (a.correct) w else 0.0; den += w; total++ }
        }
        val percent = if (den > 0) (100.0 * num / den).roundToInt().coerceIn(0, 100) else 0

        val subjects = attempts.groupBy { it.subject.trim() }.filterKeys { it.isNotEmpty() }.map { (name, list) ->
            var n = 0.0; var d = 0.0
            for (a in list) { val w = weight(a.ts, now); n += if (a.correct) w else 0.0; d += w }
            SubjectScore(name, list.size, if (d > 0) (100.0 * n / d).roundToInt().coerceIn(0, 100) else 0)
        }.sortedWith(compareBy({ it.percent }, { it.subject }))

        val weak = subjects.filter { it.answered >= MIN_SUBJECT && it.percent < WEAK_BELOW }.take(MAX_WEAK).map { it.subject }
        return Readiness(percent, total, total >= MIN_ANSWERS, subjects, weak)
    }
}
