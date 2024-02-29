package dev.bg.octo.ui.screens.usage

import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.data.internal.Usage
import dev.bg.octo.data.response.Tariff

class UsageContract {

    data class State(
        val loading: RequestState,
        val tariffs: List<Tariff>?,
        val usage: List<Usage>?
    )

}