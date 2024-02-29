package dev.bg.octo.data.request

import androidx.annotation.IntRange
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class NtfyScheduledNotificationRequest(
    @Json(name = "topic")
    val topic: String,
    @Json(name = "title")
    val title: String,
    @Json(name = "message")
    val message: String,
    @Json(name = "priority")
    @IntRange(from = 1, to = 5)
    val priority: Int,
    @Json(name = "delay")
    val delay: String
)