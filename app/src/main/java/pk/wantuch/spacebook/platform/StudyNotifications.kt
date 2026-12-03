package pk.wantuch.spacebook.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import pk.wantuch.spacebook.MainActivity
import pk.wantuch.spacebook.R

/** The Android side of the study reminders: the notification channel, the permission check and posting one reminder. Used by the data layer's scheduler and by the screens. */
object StudyNotifications {
    const val CHANNEL = "study_reminders"

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Posts one reminder now (a tap opens the app on the Plan tab). Silent when the phone has not allowed notifications. */
    fun notify(context: Context, key: String, title: String, body: String, open: String = "plan") {
        if (!canNotify(context)) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_HIGH).apply { description = "It is time for a session of your study plan" })
        }
        val open = PendingIntent.getActivity(
            context, key.hashCode(), Intent(context, MainActivity::class.java).apply { if (open.isNotEmpty()) putExtra(MainActivity.EXTRA_OPEN, open) }.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        nm.notify(key.hashCode(), NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_spaco).setContentTitle(title).setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(open).setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER).setPriority(NotificationCompat.PRIORITY_HIGH).build())
    }
}
