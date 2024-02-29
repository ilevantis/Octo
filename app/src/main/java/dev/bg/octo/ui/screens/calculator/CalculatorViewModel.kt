package dev.bg.octo.ui.screens.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.R
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.repository.OctopusRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
@OptIn(FlowPreview::class)
class CalculatorViewModel @Inject constructor(
    private val octopusRepository: OctopusRepository,
    private val mmkvRepository: MMKVRepository,
    private val notificationRepository: NotificationRepository
): ViewModel() {

    private val _windowSize = MutableStateFlow(2)
    val windowSize = _windowSize.asStateFlow()
    private val _state = MutableStateFlow(
        CalculatorContract.State(
            tariffs = null,
            chunks = null,
            summedChunks = null,
            sortedIndexes = null
        )
    )
    val state = _state.asStateFlow()
    val mmkvState = mmkvRepository.mmkvState
    val messages = Channel<Int>(Channel.UNLIMITED)

    init {
        calculateBest(_windowSize.value)
        viewModelScope.launch {
            _windowSize
                .debounce(50L)
                .collect {
                    calculateBest(it)
                }
        }
    }

    fun setWindowSize(size: Int) {
        _windowSize.value = size
    }

    fun scheduleNotification(
        target: Long,
        price: Float,
        title: String?
    ) {
        if (mmkvRepository.notificationProvider == Notification.ProviderType.None) {
            viewModelScope.launch {
                messages.send(R.string.setup_notification_provider)
            }
        } else {
            viewModelScope.launch {
                val failedToSchedule = async(this.coroutineContext) {
                    if (title == null) {
                        notificationRepository.scheduleNotification(
                            type = Notification.NotificationType.Custom,
                            delay = target,
                            price = price
                        )
                    } else {
                        notificationRepository.scheduleNotification(
                            title = title,
                            type = Notification.NotificationType.Custom,
                            delay = target,
                            price = price
                        )
                    }
                }.await()
                if (failedToSchedule == null) {
                    messages.send(R.string.scheduled_notification)
                } else {
                    messages.send(R.string.unknown_error)
                }
            }
        }
    }

    fun refreshTariffs() {
        viewModelScope.launch {
            _state.update {
                it.copy(tariffs = octopusRepository.getAgileTariffs())
            }
        }
    }

    private fun calculateBest(windowSize: Int) {
        viewModelScope.launch {
            val tariffs = if (_state.value.tariffs?.isNotEmpty() == true) {
                _state.value.tariffs
            } else {
                octopusRepository.getAgileTariffs()
            }
            // all immediate chunked children are already sorted by time
            val chunks = tariffs?.windowed(windowSize)
            val summedChunks = chunks?.mapIndexed { idx, t ->
                Pair(
                    idx,
                    t.sumOf { it.valueIncVat?.toDouble() ?: Double.MAX_VALUE }
                )
            }
            _state.update { s ->
                s.copy(
                    tariffs = tariffs,
                    chunks = chunks,
                    summedChunks = summedChunks,
                    sortedIndexes = summedChunks
                        ?.sortedBy { it.second }
                        ?.map { it.first }
                )
            }
        }
    }

}