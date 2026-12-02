package pk.wantuch.spacebook.domain.repository

import pk.wantuch.spacebook.domain.model.ReportOutcome

/** The Report button's upload: a report is sent now, or kept on the phone and sent when it is online. At most 5 reports an hour. */
interface ReportRepository {
    /** true when the student may send one more now */
    fun allowed(now: Long = System.currentTimeMillis()): Boolean

    suspend fun submit(jpeg: ByteArray, category: String, message: String, context: Map<String, String>): ReportOutcome

    /** sends everything waiting; false when something must be tried again later */
    suspend fun flush(): Boolean
}
