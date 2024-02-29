package dev.bg.octo.ui.widgets.tariff

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.work.WorkManager
import dagger.hilt.android.AndroidEntryPoint
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.util.startTariffWidgetWorker
import dev.bg.octo.worker.TariffWidgetWorker
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class TariffWidgetReceiver: GlanceAppWidgetReceiver() {

    @Inject
    lateinit var mmkvRepository: MMKVRepository

    override val glanceAppWidget: GlanceAppWidget
        get() = TariffWidget()

    override fun onEnabled(context: Context?) {
        Timber.d("TariffWidget enabled")
        mmkvRepository.tariffWidgetEnabled = true
        if (context != null) {
            startTariffWidgetWorker(context)
        }
        super.onEnabled(context)
    }

    override fun onDisabled(context: Context?) {
        Timber.d("TariffWidget disabled")
        mmkvRepository.tariffWidgetEnabled = false
        if (context != null) {
            WorkManager.getInstance(context).cancelUniqueWork(TariffWidgetWorker.WORK_NAME)
        }
        super.onDisabled(context)
    }

}