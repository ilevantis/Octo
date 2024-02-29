package dev.bg.octo.ui.screens.notifications

import dev.bg.octo.data.response.Tariff

class NotificationsContract {

    data class State(
        val canSetupPriceTrigger: Boolean?,
        val tariffs: List<Tariff>?
    )

}