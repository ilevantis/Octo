package dev.bg.octo.data.internal

import androidx.compose.runtime.Immutable

@Immutable
class MMKVKeys {
    enum class Auth(val key: String) {
        ID("auth"),

        ApiKey("api_key")
    }

    enum class SmartMeter(val key: String) {
        ID("smart_meter"),

        MPAN("mpan"),
        SerialNumber("serial_number")
    }

    enum class Settings(val key: String) {
        ID("settings"),

        TariffCode("tariff_code"),
        RegionCode("region_code"),

        GraphType("graph_type"),
        GraphNowLimitLine("graph_limit_ll"),
        GraphAverageLimitLine("graph_average_ll"),

        NotificationProvider("notification_provider"),
        NtfyUrl("ntfy_url"),
        NotificationUseAlarmClock("notification_use_ac")
    }

    enum class Internal(val key: String) {
        ID("internal"),

        TariffWidgetEnabled("tariff_widget_enabled")
    }

    companion object {
        // Don't let Internal keys be removed
        // Widgets will persist through a reset, but not an uninstall
        val mmkvIdKeys = listOf(
            Auth.ID.key,
            SmartMeter.ID.key,
            Settings.ID.key
        )
    }
}