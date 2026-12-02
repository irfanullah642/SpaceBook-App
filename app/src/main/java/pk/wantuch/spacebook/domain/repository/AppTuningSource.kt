package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.AppTuning

/** The numbers the server may tune (see [AppTuning]). Reading is instant: the last good answer, or the app's own numbers. The data layer implements it. */
interface AppTuningSource {
    val current: AppTuning

    /** Asks the server again when the saved answer is older than a few hours (or [force]); a failure keeps what is saved. */
    suspend fun refresh(force: Boolean = false)
}
