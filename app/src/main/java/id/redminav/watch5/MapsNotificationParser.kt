package id.redminav.watch5

import java.util.Locale
import kotlin.math.roundToInt

data class NavCue(
    val icon: String,
    val distanceMeters: Int?,
    val distanceLabel: String,
    val streetOrAction: String,
    val etaText: String,
    val isArrival: Boolean,
    val maneuverKey: String
) {
    fun formatWatchTitle(): String {
        return if (distanceLabel.isNotBlank()) {
            "$icon $distanceLabel"
        } else {
            "$icon $streetOrAction".take(42)
        }
    }

    fun formatWatchBody(includeEta: Boolean): String {
        val parts = mutableListOf<String>()
        if (streetOrAction.isNotBlank()) {
            parts.add(streetOrAction)
        }
        if (includeEta && etaText.isNotBlank()) {
            parts.add(etaText)
        }
        return parts.joinToString(" • ").ifBlank { "Ikuti rute Google Maps" }
    }
}

object MapsNotificationParser {

    private val distanceRegex = Regex(
        pattern = """(?i)\b(\d+(?:[.,]\d+)?)\s*(km|m|mi|ft|yd)\b"""
    )

    private val etaRegex = Regex(
        pattern = """(?i)(\d+\s*(?:mnt|min|jam|hr|h)\b[^•|\n]*|\b\d{1,2}[:.]\d{2}\b)"""
    )

    fun parse(
        title: String?,
        text: String?,
        subText: String?,
        bigText: String?
    ): NavCue? {
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        val cleanSub = subText?.trim().orEmpty()
        val cleanBig = bigText?.trim().orEmpty()

        val combined = listOf(cleanTitle, cleanText, cleanBig, cleanSub)
            .filter { it.isNotBlank() }
            .joinToString(" | ")

        if (combined.isBlank()) return null

        // Ignore generic non-navigation Maps notifications (reviews, promo, timeline)
        val lower = combined.lowercase(Locale.ROOT)
        val looksLikeNav = distanceRegex.containsMatchIn(combined) ||
            etaRegex.containsMatchIn(combined) ||
            containsNavKeyword(lower)
        if (!looksLikeNav) return null

        val isArrival = lower.contains("tiba") ||
            lower.contains("sampai") ||
            lower.contains("arrived") ||
            lower.contains("destination")

        val distMatch = distanceRegex.find(cleanTitle) ?: distanceRegex.find(cleanText) ?: distanceRegex.find(combined)
        val distanceMeters = distMatch?.let { parseMeters(it.groupValues[1], it.groupValues[2]) }
        val distanceLabel = distMatch?.let { formatDistanceLabel(it.groupValues[1], it.groupValues[2]) }.orEmpty()

        val icon = detectIcon(lower, isArrival)

        // Pick the clearest street / maneuver line
        val streetCandidate = when {
            cleanText.isNotBlank() && !isPureEtaLine(cleanText) -> cleanText
            cleanTitle.isNotBlank() -> cleanTitle
            cleanBig.isNotBlank() -> cleanBig.lineSequence().firstOrNull().orEmpty()
            else -> ""
        }
            .replace(distanceRegex, "")
            .replace(Regex("""^\s*[-–•·:,]+\s*"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank {
                if (isArrival) "Tiba di tujuan" else cleanTitle.ifBlank { "Ikuti rute" }
            }

        val etaText = extractEta(cleanSub, cleanText, cleanBig)

        val maneuverKey = "${icon}|${streetCandidate.lowercase(Locale.ROOT).take(36)}"

        return NavCue(
            icon = icon,
            distanceMeters = distanceMeters,
            distanceLabel = distanceLabel,
            streetOrAction = streetCandidate,
            etaText = etaText,
            isArrival = isArrival,
            maneuverKey = maneuverKey
        )
    }

    private fun containsNavKeyword(lower: String): Boolean {
        val keywords = listOf(
            "belok", "putar", "bundaran", "lurus", "keluar", "ambil", "lanjut", "tiba", "sampai",
            "turn", "left", "right", "u-turn", "roundabout", "continue", "keep", "exit", "merge", "arrive", "head "
        )
        return keywords.any { lower.contains(it) }
    }

    private fun detectIcon(lower: String, isArrival: Boolean): String {
        if (isArrival) return "🏁"
        return when {
            lower.contains("putar balik") || lower.contains("u-turn") || lower.contains("uturn") -> "↩️"
            lower.contains("bundaran") || lower.contains("roundabout") -> "🔄"
            lower.contains("serong kiri") || lower.contains("tetap di kiri") || lower.contains("slight left") || lower.contains("keep left") -> "↖️"
            lower.contains("serong kanan") || lower.contains("tetap di kanan") || lower.contains("slight right") || lower.contains("keep right") -> "↗️"
            lower.contains("kiri") || lower.contains("left") -> "⬅️"
            lower.contains("kanan") || lower.contains("right") -> "➡️"
            lower.contains("keluar") || lower.contains("exit") || lower.contains("ramp") -> "↗️"
            else -> "⬆️"
        }
    }

    private fun parseMeters(rawNumber: String, rawUnit: String): Int? {
        val value = rawNumber.replace(',', '.').toDoubleOrNull() ?: return null
        return when (rawUnit.lowercase(Locale.ROOT)) {
            "km" -> (value * 1000.0).roundToInt()
            "m" -> value.roundToInt()
            "mi" -> (value * 1609.34).roundToInt()
            "ft" -> (value * 0.3048).roundToInt()
            "yd" -> (value * 0.9144).roundToInt()
            else -> null
        }
    }

    private fun formatDistanceLabel(rawNumber: String, rawUnit: String): String {
        val unit = rawUnit.lowercase(Locale.ROOT)
        return "$rawNumber $unit"
    }

    private fun isPureEtaLine(line: String): Boolean {
        val lower = line.lowercase(Locale.ROOT)
        return (lower.contains("mnt") || lower.contains("min") || lower.contains("eta")) &&
            !containsNavKeyword(lower)
    }

    private fun extractEta(subText: String, text: String, bigText: String): String {
        if (subText.isNotBlank()) return subText.take(32)
        val fromText = etaRegex.find(text)?.value
        if (!fromText.isNullOrBlank()) return fromText.trim().take(32)
        val fromBig = etaRegex.find(bigText)?.value
        return fromBig?.trim()?.take(32).orEmpty()
    }
}
