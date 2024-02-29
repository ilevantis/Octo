package dev.bg.octo.data.response

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PropertyDetailsResponse(
    @Json(name = "account")
    val account: PropertyAccount
)

@JsonClass(generateAdapter = true)
data class PropertyAccount(
    @Json(name = "properties")
    val properties: List<MeterPoints>
)

@JsonClass(generateAdapter = true)
data class MeterPoints(
    @Json(name = "electricityMeterPoints")
    val points: List<MeterPoint>
)

@JsonClass(generateAdapter = true)
data class MeterPoint(
    @Json(name = "mpan")
    val mpan: String,
    @Json(name = "meters")
    val meters: List<Meter>
)

@JsonClass(generateAdapter = true)
data class Meter(
    @Json(name = "serialNumber")
    val serialNumber: String
)