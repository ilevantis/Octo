package dev.bg.octo.data.response

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ObtainKrakenTokenResponse(
    @Json(name = "obtainKrakenToken")
    val obtainKrakenToken: Token
)

@JsonClass(generateAdapter = true)
data class Token(
    @Json(name = "token")
    val token: String
)