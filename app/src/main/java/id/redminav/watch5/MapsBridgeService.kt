package id.redminav.watch5

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView

class MapsBridgeService : NotificationListenerService() {

    private val throttle = TurnThrottle()

    companion object {
        private val MAPS_PACKAGES = setOf(
            "com.google.android.apps.maps",
            "com.google.android.apps.mapslite"
        )
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        WatchNotifier.ensureChannel(this)
        throttle.reset()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName !in MAPS_PACKAGES) return
        if (!BridgePrefs.isEnabled(this)) return

        val notification = sbn.notification ?: return
        val extras = notification.extras

        var title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        var text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()

        // Fallback: some Google Maps versions render turn text inside custom RemoteViews
        if (title.isNullOrBlank() && text.isNullOrBlank()) {
            val scraped = scrapeRemoteViewsTexts(this, notification)
            if (scraped.isNotEmpty()) {
                title = scraped.getOrNull(0)
                text = scraped.drop(1).joinToString(" • ")
            }
        }

        val cue = MapsNotificationParser.parse(
            title = title,
            text = text,
            subText = subText,
            bigText = bigText
        ) ?: return

        val preset = BridgePrefs.getPreset(this)
        if (throttle.shouldNotify(cue, preset)) {
            val watchTitle = cue.formatWatchTitle()
            val watchBody = cue.formatWatchBody(includeEta = BridgePrefs.showEta(this))
            WatchNotifier.sendToWatch(this, watchTitle, watchBody)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName in MAPS_PACKAGES && sbn.isOngoing) {
            throttle.reset()
            WatchNotifier.clearWatchAlert(this)
            BridgeState.markIdle()
        }
    }

    private fun scrapeRemoteViewsTexts(context: Context, notification: Notification): List<String> {
        val rv: RemoteViews = notification.bigContentView ?: notification.contentView ?: return emptyList()
        return try {
            val container = FrameLayout(context)
            val view = rv.apply(context, container)
            val result = mutableListOf<String>()
            collectTexts(view, result)
            result.distinct().take(4)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun collectTexts(view: View, out: MutableList<String>) {
        if (view is TextView) {
            val txt = view.text?.toString()?.trim().orEmpty()
            if (txt.isNotBlank()) out.add(txt)
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                collectTexts(view.getChildAt(i), out)
            }
        }
    }
}
