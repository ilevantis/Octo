package dev.bg.octo.data.response

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ConsumptionResponse(
    @Json(name = "next")
    val next: String?,
    @Json(name = "results")
    val consumption: List<Consumption>
)

@JsonClass(generateAdapter = true)
data class Consumption(
    @Json(name = "consumption")
    val consumption: Float?,
    @Json(name = "interval_start")
    val intervalStart: String?,
    @Json(name = "interval_end")
    val intervalEnd: String?,
) {
    fun asJsonStringObject(): String {
        return "{\"consumption\":$consumption,\"interval_start\":\"$intervalStart\",\"interval_end\":\"$intervalEnd}\"}"
    }
}