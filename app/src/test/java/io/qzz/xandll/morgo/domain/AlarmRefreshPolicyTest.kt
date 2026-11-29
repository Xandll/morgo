package io.qzz.xandll.morgo.domain

import io.qzz.xandll.morgo.domain.model.AlarmRefreshPolicy
import io.qzz.xandll.morgo.domain.model.AppSettings
import io.qzz.xandll.morgo.domain.model.Station
import io.qzz.xandll.morgo.domain.model.WebUntisSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRefreshPolicyTest {
    private val base = AppSettings()

    @Test
    fun `preparation time change recomputes the alarm`() {
        val next = base.copy(train = base.train.copy(preparationTimeMinutes = 45))
        assertTrue(AlarmRefreshPolicy.needed(base, next))
    }

    @Test
    fun `walking time and stations recompute the alarm`() {
        assertTrue(AlarmRefreshPolicy.needed(base, base.copy(train = base.train.copy(walkingTimeMinutes = 3))))
        val station = Station("A=1@O=Heimstadt", "Heimstadt")
        assertTrue(AlarmRefreshPolicy.needed(base, base.copy(train = base.train.copy(startStation = station))))
    }

    @Test
    fun `wake rules and light settings still recompute the alarm`() {
        assertTrue(AlarmRefreshPolicy.needed(base, base.copy(alarm = base.alarm.copy(snoozeMinutes = 9))))
    }

    @Test
    fun `typing credentials does not`() {
        val next = base.copy(webUntis = WebUntisSettings(username = "a"))
        assertFalse(AlarmRefreshPolicy.needed(base, next))
        assertFalse(AlarmRefreshPolicy.needed(base, base.copy(useDynamicColor = true)))
    }
}

class AlarmRefreshAfterRingTest {
    private val stop = "STOP"
    private val awake = "AWAKE"
    private val main = "main"

    private fun after(action: String?, kind: String?) =
        AlarmRefreshPolicy.afterRing(action, kind, stop, awake, main)

    @Test
    fun `stop and awake of the main alarm plan the next day`() {
        assertTrue(after(stop, main))
        assertTrue(after(awake, main))
        assertTrue(after(awake, null))
    }

    @Test
    fun `snooze test and secondary alarms do not`() {
        assertFalse(after("SNOOZE", main))
        assertFalse(after("TEST", main))
        assertFalse(after(null, main))
        assertFalse(after(stop, "extra"))
        assertFalse(after(awake, "follow_up"))
    }
}
