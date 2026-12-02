package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.McqBank

/** The MCQs of the quiz and reels, loaded once. The data layer implements it (data.play.McqBankSourceImpl); screens and use-cases depend on this interface only. */
interface McqBankSource {
    suspend fun bank(): McqBank
}
