package pk.wantuch.spacebook.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.MainActivity
import pk.wantuch.spacebook.R
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.model.widgetLines
import pk.wantuch.spacebook.domain.repository.PlayStore

/** The home-screen streak widget: the streak, the goal line, and a tap that opens the app. It shows the same PlayState as Home. */
class StreakWidget : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Access { fun play(): PlayStore }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val store = EntryPointAccessors.fromApplication(context.applicationContext, Access::class.java).play()
                push(context, store.state.first())
            } catch (_: Throwable) {
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** draws the widget(s) for [s]; does nothing when none is on a home screen */
        fun push(context: Context, s: PlayState) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, StreakWidget::class.java))
            if (ids.isEmpty()) return
            val lines = widgetLines(s, todayNumber())
            val open = PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val v = RemoteViews(app.packageName, R.layout.widget_streak).apply {
                setTextViewText(R.id.widget_streak, lines.streak)
                setTextViewText(R.id.widget_caption, lines.caption)
                setTextViewText(R.id.widget_goal, lines.goal)
                setOnClickPendingIntent(R.id.widget_root, open)
            }
            manager.updateAppWidget(ids, v)
        }
    }
}
