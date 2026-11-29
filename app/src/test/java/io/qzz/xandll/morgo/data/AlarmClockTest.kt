package io.qzz.xandll.morgo.data

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.qzz.xandll.morgo.data.service.AlarmClocks
import io.qzz.xandll.morgo.data.service.AlarmSchedulerService
import io.qzz.xandll.morgo.data.service.SecondaryAlarmScheduler
import io.qzz.xandll.morgo.domain.model.AlarmSettings
import io.qzz.xandll.morgo.domain.model.ExtraAlarm
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class AlarmClockTest {
    private lateinit var context: Context
    private lateinit var manager: AlarmManager
    private lateinit var service: AlarmSchedulerService

    private val tomorrow: LocalDate = LocalDate.now().plusDays(1)

    private fun millis(date: LocalDate, time: LocalTime) =
        LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        service = AlarmSchedulerService(context)
    }

    @Test
    fun mainAlarmIsNextAlarmClockAtRightTime() {
        service.scheduleAlarm(tomorrow, LocalTime.of(6, 30))
        val next = manager.nextAlarmClock
        assertNotNull(next)
        assertEquals(millis(tomorrow, LocalTime.of(6, 30)), next.triggerTime)
    }

    @Test
    fun showIntentIsActivityAndOperationIsBroadcastWithOtherCodes() {
        service.scheduleAlarm(tomorrow, LocalTime.of(6, 30))
        val next = manager.nextAlarmClock
        val show = shadowOf(next.showIntent)
        assertTrue(show.isActivityIntent)
        assertEquals("io.qzz.xandll.morgo.presentation.MainActivity", show.savedIntent.component?.className)
        assertEquals(AlarmClocks.SHOW_REQUEST_CODE, show.requestCode)
        val scheduled = shadowOf(manager).scheduledAlarms.single()
        val operation = shadowOf(scheduled.operation)
        assertTrue(operation.isBroadcastIntent)
        assertEquals("io.qzz.xandll.morgo.data.receiver.AlarmReceiver", operation.savedIntent.component?.className)
        assertNotEquals(show.requestCode, operation.requestCode)
    }

    @Test
    fun cancelRemovesAlarmClockAndRescheduleWorksAgain() {
        service.scheduleAlarm(tomorrow, LocalTime.of(6, 30))
        service.cancelAlarm()
        assertNull(manager.nextAlarmClock)
        assertTrue(!service.hasScheduledAlarm())
        service.scheduleAlarm(tomorrow, LocalTime.of(7, 0))
        assertEquals(millis(tomorrow, LocalTime.of(7, 0)), manager.nextAlarmClock.triggerTime)
    }

    @Test
    fun rescheduleUpdatesTime() {
        service.scheduleAlarm(tomorrow, LocalTime.of(6, 30))
        service.scheduleAlarm(tomorrow, LocalTime.of(5, 45))
        assertEquals(millis(tomorrow, LocalTime.of(5, 45)), manager.nextAlarmClock.triggerTime)
        assertEquals(1, shadowOf(manager).scheduledAlarms.size)
    }

    @Test
    fun snoozeIsNextAlarmClock() {
        service.scheduleAlarm(tomorrow, LocalTime.of(6, 30))
        val before = System.currentTimeMillis()
        service.snoozeAlarm(9)
        val trigger = manager.nextAlarmClock.triggerTime
        assertTrue(trigger >= before + 8 * 60_000 && trigger <= before + 10 * 60_000)
    }

    private fun extras(withSound: Boolean) = AlarmSettings(
        extraAlarms = listOf(ExtraAlarm("e1", "Mathe", "Mathe", minutesAfterWake = 15, withSound = withSound))
    )

    @Test
    fun earlierExtraAlarmBecomesNextAlarmClock() {
        service.scheduleAlarm(tomorrow, LocalTime.of(7, 0))
        val secondary = SecondaryAlarmScheduler(context)
        secondary.schedule(tomorrow, LocalTime.of(6, 0), extras(true), listOf("Mathe"))
        assertEquals(millis(tomorrow, LocalTime.of(6, 15)), manager.nextAlarmClock.triggerTime)
        secondary.cancelAll()
        assertEquals(millis(tomorrow, LocalTime.of(7, 0)), manager.nextAlarmClock.triggerTime)
    }

    @Test
    fun silentExtraIsNoAlarmClock() {
        val secondary = SecondaryAlarmScheduler(context)
        secondary.schedule(tomorrow, LocalTime.of(6, 0), extras(false), listOf("Mathe"))
        assertNull(manager.nextAlarmClock)
        assertEquals(1, shadowOf(manager).scheduledAlarms.size)
    }

    @Test
    fun followUpIsAlarmClockAndCancelRemovesIt() {
        val secondary = SecondaryAlarmScheduler(context)
        val alarm = AlarmSettings(followUpEnabled = true, followUpMinutes = 5)
        secondary.schedule(tomorrow, LocalTime.of(6, 0), alarm, emptyList())
        assertEquals(millis(tomorrow, LocalTime.of(6, 5)), manager.nextAlarmClock.triggerTime)
        secondary.cancelFollowUp()
        assertNull(manager.nextAlarmClock)
    }

    @Test
    fun timeChangedActionMatchesManifestTimeSet() {
        assertEquals("android.intent.action.TIME_SET", android.content.Intent.ACTION_TIME_CHANGED)
    }

    @Test
    @Config(sdk = [34])
    fun exactMissingFollowsPermission() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertTrue(AlarmClocks.exactMissing(context))
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertTrue(!AlarmClocks.exactMissing(context))
    }

    @Test
    fun pastExtraIsLoggedCancelledAndNotMovedToNextDay() {
        val secondary = SecondaryAlarmScheduler(context)
        // Erst ein künftiger Extra, danach derselbe Slot mit Zeit in der Vergangenheit.
        secondary.schedule(tomorrow, LocalTime.of(6, 0), extras(true), listOf("Mathe"))
        assertNotNull(manager.nextAlarmClock)
        org.robolectric.shadows.ShadowLog.clear()
        val now = LocalDateTime.of(tomorrow, LocalTime.of(6, 20))
        secondary.schedule(tomorrow, LocalTime.of(6, 0), extras(true), listOf("Mathe"), now)
        assertNull(manager.nextAlarmClock)
        assertTrue(shadowOf(manager).scheduledAlarms.isEmpty())
        val logs = org.robolectric.shadows.ShadowLog.getLogsForTag(SecondaryAlarmScheduler.TAG)
        assertTrue(logs.any { it.msg.contains("übersprungen") })
    }

    @Test
    fun justPassedFollowUpIsLoggedAndNotFiredLate() {
        val secondary = SecondaryAlarmScheduler(context)
        val alarm = AlarmSettings(followUpEnabled = true, followUpMinutes = 5)
        org.robolectric.shadows.ShadowLog.clear()
        val now = LocalDateTime.of(tomorrow, LocalTime.of(6, 5, 20))
        secondary.schedule(tomorrow, LocalTime.of(6, 0), alarm, emptyList(), now)
        assertNull(manager.nextAlarmClock)
        val logs = org.robolectric.shadows.ShadowLog.getLogsForTag(SecondaryAlarmScheduler.TAG)
        assertTrue(logs.any { it.msg.contains("übersprungen") })
    }
}
