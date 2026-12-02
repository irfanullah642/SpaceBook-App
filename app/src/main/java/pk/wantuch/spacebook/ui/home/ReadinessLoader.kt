package pk.wantuch.spacebook.ui.home

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import pk.wantuch.spacebook.domain.model.PrepSnapshot
import pk.wantuch.spacebook.domain.model.ReadinessCalc
import pk.wantuch.spacebook.domain.model.SessionResult
import pk.wantuch.spacebook.domain.model.SubjectAttempt
import pk.wantuch.spacebook.domain.repository.PreferencesRepository
import pk.wantuch.spacebook.domain.repository.PrepReader
import pk.wantuch.spacebook.ui.practice.testprep.TestPrepDatabase
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Works out how ready the learner is for the test they used last: the finished sessions come from the website's record (the Tests Preps),
 * the weak subjects from the answers this phone kept. Used by Home and by the Jobs screen.
 */
@Singleton
class ReadinessLoader @Inject constructor(
    private val reader: PrepReader,
    private val prefs: PreferencesRepository,
    @ApplicationContext private val context: Context,
) {
    /** from a record that was already read; null when no test was started */
    suspend fun fromPrep(prep: PrepSnapshot): ReadinessUi? {
        val test = prep.tests.tests.firstOrNull() ?: return null
        val now = System.currentTimeMillis()
        val sessions = prep.tests.recent.filter { it.track.equals(test.id, ignoreCase = true) }.map { SessionResult(it.ts, it.n, it.c) }
        val attempts = TestPrepDatabase.getInstance(context).testPrepDao().attemptsSince(test.id, now - 90L * 86_400_000L)
            .map { SubjectAttempt(it.subject, it.isCorrect, it.timestamp) }
        return ReadinessUi(test.id, test.title.ifBlank { test.id.uppercase() }, ReadinessCalc.of(sessions, attempts, now))
    }

    /** reads the record itself */
    suspend fun load(): ReadinessUi? {
        val user = prefs.state.first().user
        val hints = listOfNotNull(user?.id?.toString(), user?.name?.takeIf { it.isNotBlank() })
        val prep = reader.read(hints) ?: return null
        return fromPrep(prep)
    }
}
