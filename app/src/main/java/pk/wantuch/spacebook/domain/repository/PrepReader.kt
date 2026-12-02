package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.PrepSnapshot
import pk.wantuch.spacebook.domain.model.TestMeta

/** The Test Preparation progress of the student, and logging an answer or time. The data layer implements it (data.prep.PrepReaderImpl); screens and use-cases depend on this interface only. */
interface PrepReader {
    val tests: List<TestMeta>
    suspend fun read(hints: List<String>): PrepSnapshot?
    fun logAnswer(hints: List<String>, testId: String, ok: Boolean, ms: Long = 0)
    fun logTime(hints: List<String>, testId: String, ms: Long)
}
