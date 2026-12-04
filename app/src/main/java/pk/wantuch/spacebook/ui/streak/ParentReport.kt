package pk.wantuch.spacebook.ui.streak

import android.content.Context
import android.content.Intent
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.crownsOf

/** The week in words for a parent: days studied, answers, accuracy, the strongest and weakest subject. Sent as plain text (WhatsApp, SMS); it holds no link to pay. */
object ParentReport {
    fun text(play: PlayState, today: Int, nameOf: (String) -> String): String {
        val week = play.days.filter { it.day > today - 7 }
        val answered = week.sumOf { it.answered }
        val correct = week.sumOf { it.correct }
        val acc = if (answered > 0) correct * 100 / answered else 0
        val subjects = play.subjectStats.filter { it.value.answered >= 5 }.entries.sortedByDescending { it.value.correct * 100 / it.value.answered }
        return buildString {
            appendLine("SpaceBook weekly report")
            appendLine("Days studied this week: ${week.count { it.answered > 0 }} of 7")
            appendLine("Questions answered: $answered ($acc% right)")
            appendLine("Streak: ${play.streakAt(today)} days (best ${play.bestStreak})")
            appendLine("Level ${play.level}, ${play.badges.size} badges")
            if (subjects.isNotEmpty()) {
                val best = subjects.first(); val weak = subjects.last()
                appendLine("Strongest subject: ${nameOf(best.key)} (${best.value.correct * 100 / best.value.answered}% right, ${crownsOf(best.value)} crowns)")
                if (subjects.size > 1) appendLine("Needs practice: ${nameOf(weak.key)} (${weak.value.correct * 100 / weak.value.answered}% right)")
            }
            if (answered == 0) appendLine("No questions this week. A few minutes a day keeps the streak going.")
            append("https://spacebook.pk")
        }
    }

    fun share(context: Context, play: PlayState, today: Int, nameOf: (String) -> String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text(play, today, nameOf))
        runCatching { context.startActivity(Intent.createChooser(send, "Send the weekly report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
