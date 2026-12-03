package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.Mcq

/**
 * The course MCQs the Prep path draws on (the app's full bank of about 18,000, with every book's questions), loaded once.
 * The data layer implements it (data.play.PrepBankSourceImpl); screens depend on this interface only.
 */
interface PrepBankSource {
    /** every MCQ by its id */
    suspend fun byId(): Map<Int, Mcq>

    /** the ids of each book's MCQs ("cls9-bio" -> ids), in a fixed order */
    suspend fun idsBySubject(): Map<String, List<Int>>
}
