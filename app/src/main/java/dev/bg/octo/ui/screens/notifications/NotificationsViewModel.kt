package dev.bg.octo.ui.screens.notifications

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.repository.OctopusRepository
import dev.bg.octo.util.ktx.getTariffsFromNow
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val octopusRepository: OctopusRepository,
    private val notificationRepository: NotificationRepository,
    mmkvRepository: MMKVRepository
): ViewModel() {

    val mmkvState = mmkvRepository.mmkvState
    val errors = Channel<Exception>(Channel.UNLIMITED)
    val notifications = notificationRepository.getStoredNotificationsFlow()
    var state by mutableStateOf(
        NotificationsContract.State(
            canSetupPriceTrigger = null,
            tariffs = null
        )
    )
        private set

    init {
        filterAvailableNotificationTypes()
        viewModelScope.launch {
            notificationRepository.scheduleRecurringNotifications()
        }
    }

    fun scheduleNotification(
        title: String,
        message: String,
        type: Notification.NotificationType,
        delay: Long,
        price: Float
    ) {
        viewModelScope.launch {
            val failedToSchedule = async(this.coroutineContext) {
                if (type == Notification.NotificationType.Custom) {
                    notificationRepository.scheduleNotification(title, message, type, delay, price)
                } else {
                    notificationRepository.setupRecurringNotification(type, delay, price)
                    return@async null
                }
            }.await()
            failedToSchedule?.let {
                errors.send(it)
            }
        }
    }

    fun deleteRecurringNotification(id: Long) {
        viewModelScope.launch {
            notificationRepository.deleteNotification(id)
        }
    }

    private fun filterAvailableNotificationTypes() {
        viewModelScope.launch {
            try {
                val tariffs = octopusRepository.getAgileTariffs()?.getTariffsFromNow(inclusive = false)
                state = state.copy(
                    tariffs = tariffs,
                    canSetupPriceTrigger = tariffs?.isNotEmpty() ?: false
                )
            } catch (_: Exception) {}
        }
    }

}