package dev.bg.octo.data.response

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AccountDetailsResponse(
    @Json(name = "viewer")
    val viewer: Viewer
)

@JsonClass(generateAdapter = true)
data class Viewer(
    @Json(name = "accounts")
    val accounts: List<Account>
)

@JsonClass(generateAdapter = true)
data class Account(
    @Json(name = "number")
    val accountNumber: String
)