package io.qzz.xandll.morgo.data.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

object AlarmRefresh {
    const val KEY_AFTER_RING = "after_ring"

    /**
     * @param afterRing direkt nach dem Klingeln: heute ist erledigt, geplant wird der Folgetag.
     */
    fun enqueue(context: Context, afterRing: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<AlarmSchedulerWorker>()
            .setInputData(workDataOf(KEY_AFTER_RING to afterRing))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "alarm_reschedule",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
