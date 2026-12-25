package id.redminav.watch5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsParserAndThrottleTest {

    @Test
    fun parsesIndonesianLeftTurnWithDistanceAndEta() {
        val cue = MapsNotificationParser.parse(
            title = "150 m",
            text = "Belok kiri ke Jl. Sudirman",
            subText = "12 mnt • 14:25",
            bigText = null
        )
        assertNotNull(cue)
        assertEquals("⬅️", cue!!.icon)
        assertEquals(150, cue.distanceMeters)
        assertEquals("⬅️ 150 m", cue.formatWatchTitle())
        assertTrue(cue.formatWatchBody(includeEta = true).contains("Jl. Sudirman"))
        assertTrue(cue.formatWatchBody(includeEta = true).contains("14:25"))
    }

    @Test
    fun parsesEnglishKilometerRightTurn() {
        val cue = MapsNotificationParser.parse(
            title = "1.2 km - Turn right onto Main St",
            text = "5 min (3.4 km)",
            subText = null,
            bigText = null
        )
        assertNotNull(cue)
        assertEquals("➡️", cue!!.icon)
        assertEquals(1200, cue.distanceMeters)
    }

    @Test
    fun ignoresNonNavigationPromoNotification() {
        val cue = MapsNotificationParser.parse(
            title = "Beri ulasan tempat ini",
            text = "Bagaimana pengalaman Anda di Warung Kopi?",
            subText = null,
            bigText = null
        )
        assertNull(cue)
    }

    @Test
    fun throttleTriggersOnlyOnManeuverChangeOrThresholdCrossing() {
        val throttle = TurnThrottle(minRepeatMs = 1000L)
        val preset = AlertPreset.NORMAL // 300, 100, 30

        val c1 = MapsNotificationParser.parse("450 m", "Belok kanan ke Jl. Asia Afrika", null, null)!!
        val c2 = MapsNotificationParser.parse("420 m", "Belok kanan ke Jl. Asia Afrika", null, null)!!
        val c3 = MapsNotificationParser.parse("280 m", "Belok kanan ke Jl. Asia Afrika", null, null)!!
        val c4 = MapsNotificationParser.parse("250 m", "Belok kanan ke Jl. Asia Afrika", null, null)!!
        val c5 = MapsNotificationParser.parse("95 m", "Belok kanan ke Jl. Asia Afrika", null, null)!!

        assertTrue(throttle.shouldNotify(c1, preset, nowMs = 1_000L))
        assertFalse(throttle.shouldNotify(c2, preset, nowMs = 5_000L))
        assertTrue(throttle.shouldNotify(c3, preset, nowMs = 10_000L))
        assertFalse(throttle.shouldNotify(c4, preset, nowMs = 15_000L))
        assertTrue(throttle.shouldNotify(c5, preset, nowMs = 20_000L))
    }
}
