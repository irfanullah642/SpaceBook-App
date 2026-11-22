package pk.wantuch.spacebook

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SpaceBookApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var siteStore: pk.wantuch.spacebook.data.offline.SiteStore
    @Inject lateinit var webPool: pk.wantuch.spacebook.ui.web.WebPool

    override fun onCreate() {
        super.onCreate()
        pk.wantuch.spacebook.telemetry.AnalyticsManager.init(this)
        val prefs = getSharedPreferences("spacebook_store", android.content.Context.MODE_PRIVATE)
        val lastVersion = prefs.getInt("bundle_version", 0)
        if (lastVersion != BuildConfig.VERSION_CODE) {
            runCatching { java.io.File(filesDir, "site").deleteRecursively() }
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
