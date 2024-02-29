package dev.bg.octo.util

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dev.bg.octo.data.response.Tariff
import dev.bg.octo.ui.widgets.tariff.TariffWidget
import dev.bg.octo.worker.TariffWidgetWorker
import timber.log.Timber
import java.util.concurrent.TimeUnit

fun startTariffWidgetWorker(ctx: Context) {
    Timber.d("Enqueuing TariffWidgetWorker")
    val wm = WorkManager.getInstance(ctx)
    wm.enqueueUniqueWork(
        "${TariffWidgetWorker.WORK_NAME}-OneTime",
        ExistingWorkPolicy.KEEP,
        OneTimeWorkRequest.Builder(TariffWidgetWorker::class.java).build()
    )
    wm.enqueueUniquePeriodicWork(
        TariffWidgetWorker.WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        PeriodicWorkRequest.Builder(
            TariffWidgetWorker::class.java,
            30,
            TimeUnit.MINUTES,
            5,
            TimeUnit.MINUTES
        ).build()
    )
}

suspend inline fun <K, reified V> updateTariffWidgetProperty(
    key: Preferences.Key<K>,
    value: V,
    ctx: Context
) {
    if (value is List<*>) {
        @Suppress("UNCHECKED_CAST")
        GlanceAppWidgetManager(ctx).getGlanceIds(TariffWidget::class.java).forEach { id ->
            val adapter: JsonAdapter<List<Tariff>> = Moshi
                .Builder()
                .build()
                .adapter(Types.newParameterizedType(List::class.java, Tariff::class.java))
            updateAppWidgetState(ctx, id) { prefs ->
                prefs[key as Preferences.Key<String>] = adapter.toJson(value as List<Tariff>)
            }
        }
    }
    if (value is String) {
        // TODO
    }
    TariffWidget().updateAll(ctx)
}