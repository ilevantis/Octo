package dev.bg.octo.data.request

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GraphQLRequest(
    @Json(name = "query")
    val query: String,
    @Json(name = "variables")
    val variables: Map<String, Any>? = null
)