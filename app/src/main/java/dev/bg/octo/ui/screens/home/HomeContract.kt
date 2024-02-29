package dev.bg.octo.ui.screens.home

import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.data.response.Tariff

class HomeContract {

    data class State(
        val tariffs: List<Tariff>?,
        val tariffRequest: RequestState
    )

}