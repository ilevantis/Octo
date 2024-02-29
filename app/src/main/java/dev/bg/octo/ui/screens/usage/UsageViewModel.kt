package dev.bg.octo.ui.screens.usage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.data.internal.TimePeriod
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.OctopusRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.Channel.Factory.UNLIMITED
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UsageViewModel @Inject constructor(
    private val octopusRepository: OctopusRepository,
    mmkvRepository: MMKVRepository
): ViewModel() {

    private val _state = MutableStateFlow(
        UsageContract.State(
            loading = RequestState.Initial,
            tariffs = null,
            usage = null
        )
    )
    val state: StateFlow<UsageContract.State>
        get() = _state
    val mmkvState = mmkvRepository.mmkvState
    val errors = Channel<Exception>(UNLIMITED)

    init {
        fetch(TimePeriod.Day)
    }

    fun fetch(timePeriod: TimePeriod) {
        _state.update {
            it.copy(
                loading = RequestState.Loading,
                usage = null
            )
        }
        viewModelScope.launch {
            val usage = octopusRepository.getUsage(timePeriod)
            if (usage.second != null) {
                errors.send(usage.second ?: Exception())
            }
            _state.update {
                it.copy(
                    loading = if (usage.first != null) RequestState.Success else RequestState.Error,
                    usage = usage.first
                )
            }
        }
    }

}