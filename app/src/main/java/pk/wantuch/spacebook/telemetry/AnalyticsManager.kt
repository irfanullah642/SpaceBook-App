package pk.wantuch.spacebook.telemetry

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Centralized telemetry manager for SpaceBook.
 * Logs user engagement, book reads, quiz completions, and purchase attempts to Firebase Analytics.
 * Also logs unhandled errors and diagnostic breadcrumbs to Firebase Crashlytics.
 */
object AnalyticsManager {
    private var analytics: FirebaseAnalytics? = null
    private var crashlytics: FirebaseCrashlytics? = null

    fun init(context: Context) {
        runCatching {
            analytics = FirebaseAnalytics.getInstance(context.applicationContext)
            crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics?.setCustomKey("app_platform", "Android")
        }
    }

    fun logScreen(screenName: String, screenClass: String = "MainActivity") {
        runCatching {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
            }
            analytics?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
            crashlytics?.log("Screen: $screenName")
        }
    }

    fun logEvent(name: String, params: Map<String, Any?> = emptyMap()) {
        runCatching {
            val bundle = Bundle()
            params.forEach { (k, v) ->
                when (v) {
                    is String -> bundle.putString(k, v)
                    is Int -> bundle.putInt(k, v)
                    is Long -> bundle.putLong(k, v)
                    is Double -> bundle.putDouble(k, v)
                    is Boolean -> bundle.putBoolean(k, v)
                    else -> bundle.putString(k, v?.toString() ?: "")
                }
            }
            analytics?.logEvent(name, bundle)
        }
    }

    fun logChapterOpen(subject: String, chapter: Int, classId: String) {
        logEvent("chapter_open", mapOf(
            "subject" to subject,
            "chapter" to chapter,
            "class_id" to classId
        ))
    }

    fun logQuizCompleted(testId: String, score: Int, total: Int) {
        logEvent("quiz_complete", mapOf(
            "test_id" to testId,
            "score" to score,
            "total" to total,
            "pct" to if (total > 0) (score * 100 / total) else 0
        ))
    }

    fun logPurchaseInitiated(plan: String, price: Long, title: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.ITEM_ID, plan)
            putString(FirebaseAnalytics.Param.ITEM_NAME, title)
            putDouble(FirebaseAnalytics.Param.VALUE, price.toDouble())
            putString(FirebaseAnalytics.Param.CURRENCY, "PKR")
        }
        analytics?.logEvent(FirebaseAnalytics.Event.BEGIN_CHECKOUT, bundle)
        crashlytics?.log("Purchase initiated: plan=$plan price=$price")
    }

    fun logPurchaseSuccess(orderId: String, plan: String, price: Long) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.TRANSACTION_ID, orderId)
            putString(FirebaseAnalytics.Param.ITEM_ID, plan)
            putDouble(FirebaseAnalytics.Param.VALUE, price.toDouble())
            putString(FirebaseAnalytics.Param.CURRENCY, "PKR")
        }
        analytics?.logEvent(FirebaseAnalytics.Event.PURCHASE, bundle)
        crashlytics?.log("Purchase success: orderId=$orderId plan=$plan")
    }

    fun recordException(throwable: Throwable) {
        runCatching {
            crashlytics?.recordException(throwable)
        }
    }
}
