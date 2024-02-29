package dev.bg.octo.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.repository.OctopusRepository
import timber.log.Timber

@HiltWorker
class TariffWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted workerParams: WorkerParameters,
    private val octopusRepository: OctopusRepository,
    private val notificationRepository: NotificationRepository
): CoroutineWorker(
    ctx,
    workerParams
) {

    override suspend fun doWork(): Result {
        Timber.d("TariffWorker running")
        return try {
            octopusRepository.getAgileTariffs()
            notificationRepository.scheduleRecurringNotifications()
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "dev.bg.octo.work.TariffWorker"
    }

}