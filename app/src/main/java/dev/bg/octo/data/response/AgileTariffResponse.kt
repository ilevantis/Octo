package dev.bg.octo.data.response

import android.content.Context
import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import dev.bg.octo.R
import dev.bg.octo.data.internal.db.StoredTariff
import dev.bg.octo.util.ktx.toDecimalPlaces
import dev.bg.octo.util.ktx.zuluToUnix
import java.util.Locale

@JsonClass(generateAdapter = true)
data class AgileTariffResponse(
    @Json(name = "results")
    val tariffs: List<Tariff>
)

@JsonClass(generateAdapter = true)
data class Tariff(
    @Json(name = "value_inc_vat")
    val valueIncVat: Float?,
    @Json(name = "valid_from")
    val validFrom: String,
    @Json(name = "valid_to")
    val validTo: String
) {
    val locale: Locale = Locale.getDefault()

    fun validFromAsUnix(): Long {
        return validFrom.zuluToUnix()
    }

    fun validToAsUnix(): Long {
        return validTo.zuluToUnix()
    }

    fun valueFormattedString(): String {
        return "${this.valueIncVat.toDecimalPlaces(2)}p"
    }

    fun relativeValidFrom(ctx: Context): String {
        val relativity = this.timeRelativity()
        return if (relativity > 0) {
            when {
                relativity <= 60 -> ctx.getString(R.string.relative_valid_from_imminent)
                relativity in 61..3599 -> ctx.getString(R.string.relative_valid_from_minutes, ((relativity % 3600) / 60) + 1)
                relativity in 3600..86399 -> ctx.getString(R.string.relative_valid_from_hours_minutes, (relativity / 3600) % 24, ((relativity % 3600) / 60) + 1)
                else -> ctx.getString(R.string.relative_valid_from_days_hours_minutes, relativity / (3600 * 24), (relativity / 3600) % 24, ((relativity % 3600) / 60) + 1)
            }
        } else {
            ctx.getString(R.string.now)
        }
    }

    fun timeRelativity(): Long {
        return this.validFromAsUnix() - (System.currentTimeMillis() / 1000L)
    }

    fun shortFormDate(): String {
        val inDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", locale).apply {
            timeZone = TimeZone.getTimeZone("Zulu")
        }.parse(this.validFrom)
        val outDate = SimpleDateFormat("dd'/'MM HH:mm", locale)
        return outDate.format(inDate)
    }

    fun timeString(): String {
        val inDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", locale).apply {
            timeZone = TimeZone.getTimeZone("Zulu")
        }.parse(this.validFrom)
        val outDate = SimpleDateFormat("HH:mm", locale)
        return outDate.format(inDate)
    }

    fun asStoredTariff(
        tariffCode: String,
        regionCode: String
    ): StoredTariff {
        return StoredTariff(
            tariff = tariffCode,
            region = regionCode,
            validFromUnix = this.validFromAsUnix(),
            validFrom = this.validFrom,
            validTo = this.validTo,
            valueIncVat = this.valueIncVat
        )
    }
}