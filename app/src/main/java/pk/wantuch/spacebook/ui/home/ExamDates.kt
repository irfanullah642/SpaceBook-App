package pk.wantuch.spacebook.ui.home

import android.content.Context

/** The exam date the learner set for each test, kept on this phone only. */
object ExamDates {
    private const val FILE = "sb_exam_dates"

    fun get(context: Context, testId: String): Int? {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (p.contains(testId)) p.getInt(testId, 0) else null
    }

    fun set(context: Context, testId: String, day: Int?) {
        val e = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
        if (day == null) e.remove(testId) else e.putInt(testId, day)
        e.apply()
    }
}
