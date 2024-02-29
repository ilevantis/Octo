package dev.bg.octo.ui.screens.setup

import dev.bg.octo.data.internal.RequestState

class SetupContract {

    data class State(
        val meterDetailsRequest: RequestState,
        val mpan: String?,
        val serialNumber: String?
    )

}