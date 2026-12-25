package id.redminav.watch5

class TurnThrottle(
    private val minRepeatMs: Long = 1800L
) {
    private var lastKey: String? = null
    private var lastBucket: Int? = null
    private var lastSentMs: Long = 0L
    private var sentArrival: Boolean = false

    fun reset() {
        lastKey = null
        lastBucket = null
        lastSentMs = 0L
        sentArrival = false
    }

    fun shouldNotify(cue: NavCue, preset: AlertPreset, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (cue.isArrival) {
            if (sentArrival) return false
            sentArrival = true
            lastKey = cue.maneuverKey
            lastSentMs = nowMs
            return true
        }
        sentArrival = false

        val bucket = resolveBucket(cue.distanceMeters, preset.bucketsMeters)

        // New maneuver or street -> push immediately (guarded against tiny flicker)
        if (cue.maneuverKey != lastKey) {
            if (nowMs - lastSentMs < minRepeatMs && lastKey != null) {
                return false
            }
            lastKey = cue.maneuverKey
            lastBucket = bucket
            lastSentMs = nowMs
            return true
        }

        // Same maneuver -> push only when crossing into a closer distance threshold
        if (bucket != null && (lastBucket == null || bucket < lastBucket!!)) {
            if (nowMs - lastSentMs < minRepeatMs) {
                return false
            }
            lastBucket = bucket
            lastSentMs = nowMs
            return true
        }

        return false
    }

    private fun resolveBucket(distanceMeters: Int?, bucketsDescending: IntArray): Int? {
        if (distanceMeters == null) return null
        var matched: Int? = null
        for (threshold in bucketsDescending) {
            if (distanceMeters <= threshold) {
                matched = threshold
            }
        }
        return matched
    }
}
