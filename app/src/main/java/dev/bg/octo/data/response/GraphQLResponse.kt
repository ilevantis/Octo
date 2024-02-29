package dev.bg.octo.data.response

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GraphQLResponse<out T>(
    @Json(name = "data")
    val data: T
)