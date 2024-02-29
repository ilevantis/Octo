package dev.bg.octo.ui.screens.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.OctopusRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val octopusRepository: OctopusRepository,
    private val mmkvRepository: MMKVRepository
): ViewModel() {

    private val _state = MutableStateFlow(
        SetupContract.State(
            meterDetailsRequest = RequestState.Initial,
            mpan = null,
            serialNumber = null
        )
    )
    val state: StateFlow<SetupContract.State>
        get() = _state
    val mmkvState = mmkvRepository.mmkvState
    val errors = Channel<Exception>(Channel.UNLIMITED)

    fun getMeterDetails(
        apiKey: String
    ) {
        _state.update {
            it.copy(
                meterDetailsRequest = RequestState.Loading,
                mpan = null,
                serialNumber = null
            )
        }
        viewModelScope.launch {
            try {
                val meterDetails = octopusRepository.getMeterDetails(apiKey)
                _state.update {
                    it.copy(
                        meterDetailsRequest = RequestState.Success,
                        mpan = meterDetails?.mpan,
                        serialNumber = meterDetails?.serialNumber
                    )
                }
            } catch (e: Exception) {
                errors.send(e)
                _state.update { it.copy(meterDetailsRequest = RequestState.Error) }
            }
        }
    }

    fun storeTariffValues(
        tariffCode: String,
        regionCode: String
    ) {
        mmkvRepository.tariffCode = tariffCode
        mmkvRepository.regionCode = regionCode
        updateMMKVState()
    }

    fun storeTariffAndMeterValues(
        tariffCode: String,
        regionCode: String,
        apiKey: String,
        mpan: String,
        serialNumber: String,
    ) {
        mmkvRepository.tariffCode = tariffCode
        mmkvRepository.regionCode = regionCode
        mmkvRepository.apiKey = apiKey
        mmkvRepository.mpan = mpan
        mmkvRepository.serialNumber = serialNumber
        updateMMKVState()
    }

    private fun updateMMKVState() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                mmkvRepository.updateState()
            }
        }
    }

}