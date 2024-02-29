package dev.bg.octo.api

import dev.bg.octo.data.request.NtfyScheduledNotificationRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

interface NtfyApi {

    @POST
    suspend fun scheduleNtfyNotification(
        @Url ntfyUrl: String,
        @Body body: NtfyScheduledNotificationRequest
    ): Response<Any>

}