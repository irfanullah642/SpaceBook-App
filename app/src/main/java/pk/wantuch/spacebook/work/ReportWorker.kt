package pk.wantuch.spacebook.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import pk.wantuch.spacebook.domain.repository.ReportRepository
import pk.wantuch.spacebook.expiry.ExpiryGate
import pk.wantuch.spacebook.expiry.LockState

/** Sends reports that were saved while the phone was offline. */
@HiltWorker
class ReportWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repo: ReportRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (ExpiryGate.forApp(applicationContext).check() is LockState.Locked) Result.success()
        else if (repo.flush()) Result.success() else if (runAttemptCount < 8) Result.retry() else Result.failure()
}
