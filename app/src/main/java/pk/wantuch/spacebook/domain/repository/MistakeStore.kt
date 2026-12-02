package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.MistakeBook

/** The questions the learner got wrong, kept on this phone and brought back by [MistakeBook]'s rules. The data layer implements it. */
interface MistakeStore {
    suspend fun book(): MistakeBook

    /** a wrong answer to question [id] (its id in the MCQ bank) on day [today] */
    suspend fun wrong(id: Int, subjectId: String, today: Int)

    /** a right answer: moves a question that is in the book one step on (or out); a question that is not in the book is left alone */
    suspend fun right(id: Int, today: Int)
}
