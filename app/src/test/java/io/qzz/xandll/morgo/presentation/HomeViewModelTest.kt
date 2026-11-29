package io.qzz.xandll.morgo.presentation

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.qzz.xandll.morgo.data.repository.MorgoRepository
import io.qzz.xandll.morgo.data.repository.SettingsRepository
import io.qzz.xandll.morgo.data.service.MorningAlarmSync
import io.qzz.xandll.morgo.domain.model.AlarmPlan
import io.qzz.xandll.morgo.domain.model.AppSettings
import io.qzz.xandll.morgo.domain.usecase.CalculateAlarmTimeUseCase
import io.qzz.xandll.morgo.presentation.home.HomeUiState
import io.qzz.xandll.morgo.presentation.home.HomeViewModel
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun plan(reason: String) = AlarmPlan(
        alarmTime = LocalTime.of(6, 30),
        reason = reason,
        firstLesson = null,
        trainConnection = null
    )

    @Test
    fun `an older slow load never overwrites a newer one`() = runTest {
        val settings = mockk<SettingsRepository>()
        every { settings.loadSettings() } returns AppSettings()
        val useCase = mockk<CalculateAlarmTimeUseCase>()
        var calls = 0
        coEvery { useCase.execute(any(), any()) } coAnswers {
            if (calls++ == 0) {
                delay(1_000)
                Result.success(plan("alt"))
            } else {
                Result.success(plan("neu"))
            }
        }
        val viewModel = HomeViewModel(
            settings,
            mockk<MorgoRepository>(relaxed = true),
            useCase,
            mockk<MorningAlarmSync>(relaxed = true)
        )
        testScheduler.advanceTimeBy(10)
        testScheduler.runCurrent()
        viewModel.loadData()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is HomeUiState.Ready)
        assertEquals("neu", (state as HomeUiState.Ready).plan?.reason)
    }
}
