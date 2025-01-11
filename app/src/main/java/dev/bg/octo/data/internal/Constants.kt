package dev.bg.octo.data.internal

import android.graphics.Color
import androidx.compose.runtime.Immutable
import dev.bg.octo.R
import java.util.Locale
import androidx.compose.ui.graphics.Color as ComposeColor

@Immutable
object Constants {
    val TARIFF_CODES = listOf(
        "AGILE-24-10-01",
        "AGILE-BB-24-10-01",
        "AGILE-FLEX-22-11-25",
        "AGILE-FLEX-BB-23-02-08"
    )
    val REGION_CODES = listOf('A', 'B', 'C', 'D', 'E', 'F', 'G', 'P', 'N', 'J', 'H', 'K', 'L', 'M')
    const val CACHE_TIMEOUT = 15 * 60 // 15 minutes
    const val TARIFF_FETCH_MINIMUM = 12
}

@Immutable
object Notification {
    enum class ProviderType {
        Ntfy,
        Local,
        None
    }

    enum class NotificationType {
        Unselected,
        PriceNegative,
        PriceX,
        Custom
    }

    val providerResourceMap = mapOf(
        ProviderType.Ntfy to R.string.ntfy,
        ProviderType.Local to R.string.local_provider,
        ProviderType.None to R.string.none
    )

    fun getFallbackNtfyTopic(regionCode: String?): String = if (regionCode != null) "octo_${regionCode.lowercase(Locale.getDefault())}" else "octo"
    const val TARIFF_ALERT_CHANNEL_ID = "tariff_alert_channel"
}

@Immutable
object OctoColors {
    val ErrorRed = ComposeColor(Color.parseColor("#F6685E"))
}

enum class GraphType {
    Bar,
    Line
}

enum class TimePeriod {
    Now,
    Day,
    Week,
    Month
}