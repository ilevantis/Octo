package dev.bg.octo.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.data.internal.ConfettiPresets
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.repository.DbRepository
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.repository.OctopusRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.dionsegijn.konfetti.core.Party
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val mmkvRepository: MMKVRepository,
    private val dbRepository: DbRepository,
    private val octopusRepository: OctopusRepository,
    private val notificationRepository: NotificationRepository
): ViewModel() {

    private val _confettiState = MutableStateFlow<ConfettiState>(ConfettiState.Idle)
    val confettiState = _confettiState.asStateFlow()
    val mmkvState = mmkvRepository.mmkvState

    fun resetMMKV() {
        mmkvRepository.resetAll()
        updateMMKVState()
    }

    fun resetApp() {
        mmkvRepository.resetAll()
        updateMMKVState()
        viewModelScope.launch {
            dbRepository.deleteAllTariffs()
        }
    }

    fun startConfetti() {
        if (_confettiState.value == ConfettiState.Idle) {
            viewModelScope.launch {
                _confettiState.emit(
                    ConfettiState.Started(
                        listOf(
                            ConfettiPresets.festive(),
                            ConfettiPresets.explode(),
                            ConfettiPresets.parade(),
                            ConfettiPresets.rain()
                        ).random()
                    )
                )
            }
        }
    }

    fun stopConfetti() {
        viewModelScope.launch {
            _confettiState.emit(ConfettiState.Idle)
        }
    }

    fun deleteAllNotifications() {
        viewModelScope.launch {
            notificationRepository.deleteAllNotifications()
        }
    }

    fun testNotificationProvider(
        title: String,
        message: String
    ) {
        viewModelScope.launch {
            notificationRepository.scheduleNotification(
                title = title,
                message = message,
                type = Notification.NotificationType.Custom,
                delay = (System.currentTimeMillis() / 1000) + 3,
                price = 0f,
                store = false,
                child = false
            )
        }
    }

    fun updateApiKeyAndFetchMeterDetails(apiKey: String) {
        updateApiKey(apiKey)
        viewModelScope.launch {
            try {
                val meterDetails = octopusRepository.getMeterDetails(apiKey)
                if (meterDetails != null) {
                    mmkvRepository.mpan = meterDetails.mpan
                    mmkvRepository.serialNumber = meterDetails.serialNumber
                    updateMMKVState()
                }
            } catch (_: Exception) {}
        }
    }

    fun updateTariffCode(code: String) {
        mmkvRepository.tariffCode = code
        updateMMKVState()
    }

    fun updateRegionCode(code: String) {
        mmkvRepository.regionCode = code
        updateMMKVState()
    }

    fun updateApiKey(apiKey: String?) {
        mmkvRepository.apiKey = apiKey
        updateMMKVState()
    }

    fun updateMPAN(mpan: String?) {
        mmkvRepository.mpan = mpan
        updateMMKVState()
    }

    fun updateSerialNumber(serialNumber: String?) {
        mmkvRepository.serialNumber = serialNumber
        updateMMKVState()
    }

    fun updateGraphType(type: String) {
        mmkvRepository.graphType = enumValueOf(type)
        updateMMKVState()
    }

    fun toggleGraphNowLimitLine(bool: Boolean) {
        mmkvRepository.graphNowLimitLine = bool
        updateMMKVState()
    }

    fun toggleGraphAverageLimitLine(bool: Boolean) {
        mmkvRepository.graphAverageLimitLine = bool
        updateMMKVState()
    }

    fun updateNotificationProvider(
        notificationProvider: Notification.ProviderType,
        ntfyUrl: String? = null
    ) {
        mmkvRepository.notificationProvider = notificationProvider
        if (notificationProvider == Notification.ProviderType.Ntfy) {
            mmkvRepository.ntfyUrl = ntfyUrl
        } else {
            mmkvRepository.ntfyUrl = null
        }
        updateMMKVState()
    }

    fun toggleNotificationUseAlarmClock(bool: Boolean) {
        mmkvRepository.notificationUseAlarmClock = bool
        updateMMKVState()
    }

    private fun updateMMKVState() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                mmkvRepository.updateState()
            }
        }
    }

    sealed class ConfettiState {
        class Started(val party: List<Party>): ConfettiState()
        data object Idle: ConfettiState()
    }

}