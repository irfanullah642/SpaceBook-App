package pk.wantuch.spacebook

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SpaceBookApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var siteStore: pk.wantuch.spacebook.data.offline.SiteStore
    @Inject lateinit var webPool: pk.wantuch.spacebook.ui.web.WebPool
    @Inject lateinit var playPush: pk.wantuch.spacebook.data.play.PlayProgressPush
    @Inject lateinit var playStore: pk.wantuch.spacebook.domain.repository.PlayStore
    @Inject lateinit var tuning: pk.wantuch.spacebook.domain.repository.AppTuningSource
    @Inject lateinit var prepBank: pk.wantuch.spacebook.domain.repository.PrepBankSource
    @Inject lateinit var privateFiles: pk.wantuch.spacebook.domain.repository.PrivateFileStore

    @Inject lateinit var offlineBooks: pk.wantuch.spacebook.domain.repository.OfflineRepository
    @Inject lateinit var appPrefs: pk.wantuch.spacebook.domain.repository.PreferencesRepository

    override fun onCreate() {
        super.onCreate()
        // the learner's class books are prepared on Wi-Fi in the background (and kept up to date), unless they switched it off
        pk.wantuch.spacebook.platform.AutoPrepare.init(this)
        // downloaded papers and chapter PDFs stay inside the app: PdfSave and the WebView bridge reach the store through this holder
        pk.wantuch.spacebook.domain.repository.PrivateDownloads.store = privateFiles
        runCatching { privateFiles.clearTemp(); java.io.File(cacheDir, "private-make").deleteRecursively() }   // a decrypted copy the viewer left behind (app killed while viewing), a half-made PDF
        pk.wantuch.spacebook.telemetry.AnalyticsManager.init(this)
        // the app is the live website (ui/Features.WEB_SHELL): none of the older app's background work (bundled site, book prefetch, warm reader page)
        if (pk.wantuch.spacebook.ui.Features.WEB_SHELL) {
            runCatching { androidx.work.WorkManager.getInstance(this).cancelAllWork() }   // book prefetch, sync and other jobs an older version left scheduled
            runCatching { pk.wantuch.spacebook.data.remote.Endpoint.deviceId = pk.wantuch.spacebook.access.DeviceId.of(this); pk.wantuch.spacebook.data.remote.Endpoint.deviceName = pk.wantuch.spacebook.access.DeviceId.name() }
            return
        }
        // the learner's XP and streak follow the account: sent a little after they change (data/play/PlayProgressSync.kt)
        val appScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
        playPush.start(appScope)
        appScope.launch {
            kotlinx.coroutines.flow.combine(appPrefs.state.map { it.classId }.distinctUntilChanged(), pk.wantuch.spacebook.platform.AutoPrepare.enabled) { c, on -> c to on }
                .collect { (classId, on) -> runCatching { if (on && classId.isNotBlank()) offlineBooks.scheduleClassPrefetch(classId) else offlineBooks.cancelClassPrefetch() } }
        }
        // the home-screen widget follows the same progress (ui/widget/StreakWidget.kt)
        appScope.launch { playStore.state.collect { runCatching { pk.wantuch.spacebook.ui.widget.StreakWidget.push(this@SpaceBookApp, it) } } }
        // the numbers the server may tune (api/v2/app-config.php): the saved ones are used at once, a fresh answer is asked for in the background
        appScope.launch { runCatching { tuning.refresh() } }
        // a learner who has used Prep: the question ids of its path are made ready a little after start, so the tab opens at once (data/play/PrepBankSourceImpl.kt)
        if (pk.wantuch.spacebook.ui.prep.PrepStore.lastTest(this) != null) appScope.launch { kotlinx.coroutines.delay(8_000); runCatching { prepBank.idsBySubject() } }
        // which phone this is, for one PC + one mobile per paid plan (the server decides; access/DeviceLimit.kt)
        runCatching { pk.wantuch.spacebook.data.remote.Endpoint.deviceId = pk.wantuch.spacebook.access.DeviceId.of(this); pk.wantuch.spacebook.data.remote.Endpoint.deviceName = pk.wantuch.spacebook.access.DeviceId.name() }
        val prefs = getSharedPreferences("spacebook_store", android.content.Context.MODE_PRIVATE)
        val lastVersion = prefs.getInt("bundle_version", 0)
        if (lastVersion != BuildConfig.VERSION_CODE) {
            // only the list files that must match the new app's own page go with an update: downloaded books, the shared files and the
            // practice files are kept (books are kept per ?v= hash, so they are never stale). Deleting all of site/ took every downloaded book
            // off the phone with each app update, and the reader asked to download them again (2026-11-24)
            listOf("content/offline_map.json", "content/lazy_manifest.json", "content/app_catalog.json").forEach { runCatching { java.io.File(filesDir, "site/-/$it").delete() } }
            prefs.edit().putInt("bundle_version", BuildConfig.VERSION_CODE).apply()
        }
        runCatching { java.io.File(filesDir, "site/-/lazy.html").delete() }
        // books an older version left on the phone as plain files are encrypted now, quietly, in the background
        Thread({ runCatching { siteStore.migrate() } }, "vault-migrate").apply { priority = Thread.MIN_PRIORITY; isDaemon = true; start() }
        // the reader page is built in the background once the app is on screen, so a tap on a book finds it ready (WebPool)
        registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: android.app.Activity) { webPool.onActivityResumed(activity); webPool.prewarm(1200) }
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}
            override fun onActivityStarted(a: android.app.Activity) {}
            override fun onActivityPaused(a: android.app.Activity) {}
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
            override fun onActivityDestroyed(a: android.app.Activity) { webPool.onActivityDestroyed(a) }
        })
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
