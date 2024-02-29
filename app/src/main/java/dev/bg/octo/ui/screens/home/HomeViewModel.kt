package dev.bg.octo.ui.screens.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.data.response.Tariff
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.repository.OctopusRepository
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val octopusRepository: OctopusRepository,
    private val notificationRepository: NotificationRepository,
    mmkvRepository: MMKVRepository
): ViewModel() {

    val mmkvState = mmkvRepository.mmkvState
    val initialTariffCode = mmkvRepository.tariffCode
    val initialRegionCode = mmkvRepository.regionCode
    var state by mutableStateOf(
        HomeContract.State(
            tariffs = null,
            tariffRequest = RequestState.Initial
        )
    )
        private set

    init {
        getTariffs()
        viewModelScope.launch {
            notificationRepository.scheduleRecurringNotifications() // jic worker noop
        }
    }

    fun refresh() {
        state = state.copy(
            tariffRequest = RequestState.Initial,
            tariffs = null
        )
        getTariffs(force = true)
    }

    fun getCurrentTariff(): Tariff? {
        if (state.tariffs != null) {
            val now = System.currentTimeMillis() / 1000L
            return (state.tariffs ?: emptyList()).find { t ->
                t.validFromAsUnix() <= now && now <= t.validToAsUnix()
            }
        }
        return null
    }

    private fun getTariffs(force: Boolean = false) {
        if (force) {
            Timber.d("getTariffs() with force")
            return callGetTariffs()
        }
        if (state.tariffs == null && state.tariffRequest == RequestState.Initial) {
            return callGetTariffs()
        }
        return
    }

    private fun callGetTariffs() {
        state = state.copy(tariffRequest = RequestState.Loading)
        viewModelScope.launch {
            try {
                state = state.copy(tariffs = octopusRepository.getAgileTariffs(), tariffRequest = RequestState.Success)
            } catch (e: Exception) {
                state = state.copy(tariffRequest = RequestState.Error)
                Timber.d("GET tariffs - caught $e")
            }
        }
    }

}