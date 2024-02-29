package dev.bg.octo.api

import dev.bg.octo.data.request.GraphQLRequest
import dev.bg.octo.data.response.AccountDetailsResponse
import dev.bg.octo.data.response.AgileTariffResponse
import dev.bg.octo.data.response.ConsumptionResponse
import dev.bg.octo.data.response.GraphQLResponse
import dev.bg.octo.data.response.ObtainKrakenTokenResponse
import dev.bg.octo.data.response.PropertyDetailsResponse
import dev.bg.octo.util.Authenticated
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface OctopusApi {

    @GET("/v1/products/{tariffCode}/electricity-tariffs/E-1R-{tariffCode}-{regionCode}/standard-unit-rates")
    suspend fun getAgileTariffs(
        @Path("tariffCode") tariffCode: String,
        @Path("regionCode") regionCode: String
    ): AgileTariffResponse

    @POST("/v1/graphql/")
    suspend fun obtainKrakenToken(
        @Body mutation: GraphQLRequest
    ): GraphQLResponse<ObtainKrakenTokenResponse>

    @POST("/v1/graphql/")
    suspend fun getAccountDetails(
        @Header("Authorization") token: String,
        @Body query: GraphQLRequest
    ): GraphQLResponse<AccountDetailsResponse>

    @POST("/v1/graphql/")
    suspend fun getPropertyDetails(
        @Header("Authorization") token: String,
        @Body query: GraphQLRequest
    ): GraphQLResponse<PropertyDetailsResponse>

    @Authenticated
    @GET("/v1/electricity-meter-points/{mpan}/meters/{serial_number}/consumption")
    suspend fun getConsumption(
        @Path("mpan") mpan: String,
        @Path("serial_number") serialNumber: String,
        @Query("period_from") periodFrom: String?,
        @Query("page_size") pageSize: Int
    ): ConsumptionResponse

}