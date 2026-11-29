package io.qzz.xandll.morgo.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.qzz.xandll.morgo.data.repository.SettingsRepository
import io.qzz.xandll.morgo.domain.usecase.CalculateAlarmTimeUseCase
import io.qzz.xandll.morgo.data.service.MorningAlarmSync
import io.qzz.xandll.morgo.domain.model.TrainMonitorPolicy
import io.qzz.xandll.morgo.domain.usecase.nextWake
import java.time.LocalDateTime

/**
 * WorkManager Worker zur Neuplanung des Weckers
 */
@HiltWorker
class AlarmSchedulerWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val calculateAlarmTimeUseCase: CalculateAlarmTimeUseCase,
    private val morningAlarmSync: MorningAlarmSync
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val settings = settingsRepository.loadSettings()
            val now = LocalDateTime.now()
            val afterRing = inputData.getBoolean(AlarmRefresh.KEY_AFTER_RING, false)
            val next = calculateAlarmTimeUseCase.nextWake(settings, now, includeToday = !afterRing)

            morningAlarmSync.apply(next.date, next.plan, settings)

            // Live-Überwachung nur am Wecktag selbst, im Fenster vor dem Wecker.
            if (TrainMonitorPolicy.mayStart(now, next)) {
                scheduleTrainMonitoring()
            }

            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
    
    private fun scheduleTrainMonitoring() {
        val monitorRequest = PeriodicWorkRequestBuilder<TrainMonitorWorker>(
            15, TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            TrainMonitorWorker.UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.REPLACE,
            monitorRequest
        )
    }
}
