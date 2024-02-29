package dev.bg.octo.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.bg.octo.repository.OctopusRepository
import dev.bg.octo.ui.widgets.tariff.TariffWidget
import dev.bg.octo.util.ktx.getTariffsFromNow
import dev.bg.octo.util.updateTariffWidgetProperty
import timber.log.Timber

@HiltWorker
class TariffWidgetWorker @AssistedInject constructor(
    @Assisted private val ctx: Context,
    @Assisted workerParams: WorkerParameters,
    private val octopusRepository: OctopusRepository
): CoroutineWorker(
    ctx,
    workerParams
) {

    override suspend fun doWork(): Result {
        Timber.d("TariffWidgetWorker running")
        return try {
            val tariffs = octopusRepository.getAgileTariffs()
            updateTariffWidgetProperty(
                TariffWidget.TARIFF_PREFS_KEY,
                tariffs
                    ?.getTariffsFromNow(inclusive = true)
                    ?.take(NO_OF_TARIFFS)
                    ?: emptyList(),
                ctx
            )
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "dev.bg.octo.work.TariffWidgetWorker"
        const val NO_OF_TARIFFS = 8
    }

}