package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable

/**
 * A question the learner got wrong. It comes back to be practised after [MistakeBook.GAPS] days, one step further each time it is
 * answered right (a Leitner box), and starts again from the first step when it is answered wrong. After the last step it is mastered and leaves.
 */
@Serializable
data class Mistake(
    /** the question's id in the MCQ bank */
    val id: Int,
    /** the box: 0 comes back the next day, 1 after 3 days, 2 after 7 days */
    val box: Int = 0,
    /** the day number (see [todayNumber]) it is next due on */
    val due: Int,
    val subjectId: String = "",
)

/** The learner's mistakes, as a plain value: every change returns a new book. */
@Serializable
data class MistakeBook(val items: List<Mistake> = emptyList()) {

    /** the mistakes due on [today] (or earlier), the oldest first, at most [limit] */
    fun due(today: Int, limit: Int = Int.MAX_VALUE): List<Mistake> = items.filter { it.due <= today }.sortedWith(compareBy({ it.due }, { it.id })).take(limit)

    fun dueCount(today: Int) = items.count { it.due <= today }

    /** the mistakes to practise now: the ones due first, and when none is due yet the soonest ones, so a learner can always practise what they got wrong */
    fun toPractise(today: Int, limit: Int): List<Mistake> = due(today, limit).ifEmpty { items.sortedWith(compareBy({ it.due }, { it.id })).take(limit) }

    /** a wrong answer: the question (re)starts at the first box and is due again tomorrow */
    fun wrong(id: Int, subjectId: String, today: Int): MistakeBook {
        val without = items.filterNot { it.id == id }
        return MistakeBook((without + Mistake(id, 0, today + GAPS[0], subjectId)).takeLast(MAX_ITEMS))
    }

    /** a right answer to a question in the book moves it one box on, or removes it when it was in the last box; a question not in the book is not added */
    fun right(id: Int, today: Int): MistakeBook {
        val m = items.firstOrNull { it.id == id } ?: return this
        val next = m.box + 1
        return if (next >= GAPS.size) MistakeBook(items.filterNot { it.id == id })
        else MistakeBook(items.map { if (it.id == id) it.copy(box = next, due = today + GAPS[next]) else it })
    }

    companion object {
        val GAPS = listOf(1, 3, 7)
        const val MAX_ITEMS = 300
    }
}
