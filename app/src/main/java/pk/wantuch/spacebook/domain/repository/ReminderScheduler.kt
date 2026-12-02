package pk.wantuch.spacebook.domain.repository



/** Study-plan reminders as phone notifications. The data layer implements it (data.reminders.ReminderSchedulerImpl); screens and use-cases depend on this interface only. */
interface ReminderScheduler {
    suspend fun refresh(): Int
    fun cancel()
}
