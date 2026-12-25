package id.redminav.watch5

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AlertPreset(val key: String, val label: String, val bucketsMeters: IntArray) {
    HEMAT("hemat", "Hemat Getar", intArrayOf(200, 40)),
    NORMAL("normal", "Normal", intArrayOf(300, 100, 30)),
    DETAIL("detail", "Detail", intArrayOf(500, 200, 100, 50, 20));

    companion object {
        fun fromKey(key: String?): AlertPreset =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

object BridgePrefs {
    private const val PREF_NAME = "redminav_prefs"
    private const val KEY_ENABLED = "bridge_enabled"
    private const val KEY_PRESET = "alert_preset"
    private const val KEY_SHOW_ETA = "show_eta"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun getPreset(context: Context): AlertPreset {
        val key = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PRESET, AlertPreset.NORMAL.key)
        return AlertPreset.fromKey(key)
    }

    fun setPreset(context: Context, preset: AlertPreset) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRESET, preset.key)
            .apply()
    }

    fun showEta(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHOW_ETA, true)

    fun setShowEta(context: Context, show: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHOW_ETA, show)
            .apply()
    }
}

data class WatchPreviewSnapshot(
    val active: Boolean = false,
    val title: String = "Menunggu Google Maps...",
    val body: String = "Mulai navigasi di Google Maps, arah belokan akan otomatis dikirim ke Redmi Watch 5 Active.",
    val updatedAt: String = "",
    val history: List<String> = emptyList()
)

object BridgeState {
    private val lock = Any()
    private val historyDeque = ArrayDeque<String>(6)
    @Volatile
    private var snapshot = WatchPreviewSnapshot()
    @Volatile
    var onStateChanged: ((WatchPreviewSnapshot) -> Unit)? = null

    fun current(): WatchPreviewSnapshot = snapshot

    fun recordSent(title: String, body: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val updated = synchronized(lock) {
            historyDeque.addFirst("$time  $title")
            while (historyDeque.size > 5) {
                historyDeque.removeLast()
            }
            WatchPreviewSnapshot(
                active = true,
                title = title,
                body = body,
                updatedAt = time,
                history = historyDeque.toList()
            ).also { snapshot = it }
        }
        onStateChanged?.invoke(updated)
    }

    fun markIdle() {
        val updated = synchronized(lock) {
            snapshot.copy(
                active = false,
                title = "Navigasi selesai",
                body = "Siap menerima rute baru dari Google Maps."
            ).also { snapshot = it }
        }
        onStateChanged?.invoke(updated)
    }
}
