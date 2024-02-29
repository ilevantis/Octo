package dev.bg.octo

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.tencent.mmkv.MMKV
import com.tencent.mmkv.MMKVLogLevel
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import dev.bg.octo.repository.OctopusRepository
import dev.bg.octo.util.ktx.createNotificationChannels
import dev.bg.octo.worker.TariffWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class Octo: Application(), Configuration.Provider, ComponentCallbacks2, CoroutineScope by MainScope() {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var octopusRepository: Lazy<OctopusRepository>

    override fun onCreate() {
        super.onCreate()
        MMKV.initialize(this)
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            MMKV.setLogLevel(MMKVLogLevel.LevelError)
        } else {
            MMKV.setLogLevel(MMKVLogLevel.LevelNone)
        }
        createNotificationChannels()
        startTariffWorker()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .apply {
                if (BuildConfig.DEBUG) {
                    setMinimumLoggingLevel(android.util.Log.INFO)
                }
            }
            .build()

    override fun onTrimMemory(level: Int) {
        when (level) {
            TRIM_MEMORY_RUNNING_LOW,
            TRIM_MEMORY_RUNNING_CRITICAL,
            TRIM_MEMORY_BACKGROUND,
            TRIM_MEMORY_MODERATE,
            TRIM_MEMORY_COMPLETE -> {
                octopusRepository.get().clearCache()
            }
            else -> Unit
        }
        super.onTrimMemory(level)
    }

    override fun onLowMemory() {
        octopusRepository.get().clearCache()
        super.onLowMemory()
    }

    private fun startTariffWorker() {
        Timber.d("Enqueuing TariffWorker")
        launch {
            val periodicWorkRequest = PeriodicWorkRequest.Builder(
                TariffWorker::class.java,
                4,
                TimeUnit.HOURS,
                15,
                TimeUnit.MINUTES
            ).setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            ).build()

            WorkManager.getInstance(this@Octo).enqueueUniquePeriodicWork(
                TariffWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicWorkRequest
            )
        }
    }

}