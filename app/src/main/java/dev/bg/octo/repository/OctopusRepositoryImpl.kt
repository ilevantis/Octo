package dev.bg.octo.repository

import dev.bg.octo.BuildConfig
import dev.bg.octo.api.OctopusApi
import dev.bg.octo.data.internal.CachedResponse
import dev.bg.octo.data.internal.Constants
import dev.bg.octo.data.internal.GroupedUsage
import dev.bg.octo.data.internal.MeterDetails
import dev.bg.octo.data.internal.SinglePointUsage
import dev.bg.octo.data.internal.TimePeriod
import dev.bg.octo.data.internal.Usage
import dev.bg.octo.data.request.GraphQLRequest
import dev.bg.octo.data.response.Consumption
import dev.bg.octo.data.response.Tariff
import dev.bg.octo.util.ktx.getTariffsFromNow
import dev.bg.octo.util.ktx.zuluToUnix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject
import kotlin.random.Random

interface OctopusRepository {
    suspend fun getAgileTariffs(): List<Tariff>?
    suspend fun getMeterDetails(
        apiKey: String
    ): MeterDetails?
    suspend fun getUsage(
        timePeriod: TimePeriod
    ): Pair<List<Usage>?, Exception?>
    fun clearCache()
}

class OctopusRepositoryImpl @Inject constructor(
    private val octopusApi: OctopusApi,
    private val mmkvRepository: MMKVRepository,
    private val dbRepository: DbRepository
): OctopusRepository {

    private val cachedTariffs: HashMap<Pair<String, String>, CachedResponse<Tariff>> = hashMapOf()
    private val cachedConsumption: HashMap<String, CachedResponse<Consumption>> = hashMapOf()
    private var cachedMeterDetails: Pair<Long, MeterDetails>? = null

    override suspend fun getAgileTariffs(): List<Tariff>? = withContext(Dispatchers.IO) {
        async(this.coroutineContext) {
            dbRepository.deleteOldTariffs()
        }.await()
        val tariffCode = mmkvRepository.tariffCode
        val regionCode = mmkvRepository.regionCode
        if (tariffCode == null || regionCode == null) return@withContext null
        Timber.d("Getting tariffs for $tariffCode - $regionCode")
        val now = System.currentTimeMillis() / 1000L
        val cacheLookup = cachedTariffs.getOrDefault(Pair(tariffCode, regionCode), null)

        if (cacheLookup == null || (now - cacheLookup.time) > Constants.CACHE_TIMEOUT) {
            Timber.d("Tariff cache miss")
            val current = dbRepository.getCurrentTariff(tariffCode, regionCode)
            val stored = dbRepository.getTariffHistoryFromTime(TimePeriod.Now, tariffCode, regionCode)
            if (current == null || stored.size < Constants.TARIFF_FETCH_MINIMUM) {
                val response = octopusApi.getAgileTariffs(
                    tariffCode,
                    regionCode
                ).tariffs
                cachedTariffs[Pair(tariffCode, regionCode)] = CachedResponse(now, response)
                dbRepository.insertTariffs(response.map { it.asStoredTariff(tariffCode, regionCode) })
                return@withContext response.getTariffsFromNow(inclusive = true)
            } else {
                Timber.d("Using stored tariffs")
                val mapped = stored.map { it.asTariff() }
                cachedTariffs[Pair(tariffCode, regionCode)] = CachedResponse(now, mapped)
                return@withContext mapped.getTariffsFromNow(inclusive = true)
            }
        } else {
            Timber.d("Tariff cache hit")
            return@withContext cacheLookup.response.getTariffsFromNow(inclusive = true)
        }
    }

    override suspend fun getMeterDetails(
        apiKey: String
    ): MeterDetails? = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty()) return@withContext null
        val now = System.currentTimeMillis() / 1000L
        if (cachedMeterDetails == null || (now - cachedMeterDetails!!.first) > Constants.CACHE_TIMEOUT) {
            val token = octopusApi
                .obtainKrakenToken(GraphQLRequest(getObtainKrakenTokenMutation(apiKey)))
                .data
                .obtainKrakenToken
                .token
            val accountNumber = octopusApi.getAccountDetails(
                token,
                GraphQLRequest(getAccountNumberQuery())
            ).data.viewer.accounts.first().accountNumber
            val details = octopusApi.getPropertyDetails(
                token,
                GraphQLRequest(
                    query = getPropertyDetailsQuery(),
                    variables = mapOf(
                        "accountNumber" to accountNumber
                    )
                )
            ).data.account.properties.first().points.first()
            val meterDetails = MeterDetails(
                mpan = details.mpan,
                serialNumber = details.meters.first().serialNumber
            )
            cachedMeterDetails = Pair(now, meterDetails)
            return@withContext meterDetails
        } else {
            return@withContext cachedMeterDetails!!.second
        }
    }

    override suspend fun getUsage(
        timePeriod: TimePeriod
    ): Pair<List<Usage>?, Exception?> = withContext(Dispatchers.IO) {
        val tariffCode = mmkvRepository.tariffCode
        val regionCode = mmkvRepository.regionCode
        if (tariffCode == null || regionCode == null) return@withContext Pair(null, IllegalArgumentException())
        val history = dbRepository.getTariffHistoryFromTime(timePeriod, tariffCode, regionCode, true).map { h -> h.asTariff() }
        val consumption = try {
            getConsumption(timePeriod)
        } catch (e: Exception) {
            return@withContext Pair(null, e)
        }
        if (history.isEmpty() || consumption.isEmpty()) return@withContext Pair(null, Exception())
        // pair price & consumption
        val ret = history.map {  t ->
            val period = consumption.find { c -> t.validFromAsUnix() == c.intervalStart.zuluToUnix() }
            SinglePointUsage(
                consumption = period?.consumption ?: 0f,
                price = t.valueIncVat ?: 0f,
                usage = ((period?.consumption ?: 0f) / 100) * (t.valueIncVat ?: 0f),
                fromUnix = t.validFromAsUnix(),
                from = t.validFrom,
                to = t.validTo
            )
        }.sortedBy { t -> t.fromUnix } // stack
        if (timePeriod == TimePeriod.Day) {
            return@withContext Pair(ret, null)
        } else {
            // pack 48 frames into 1
            return@withContext Pair(
                ret
                    .chunked(48)
                    .map { u ->
                        GroupedUsage(
                            consumption = u.sumOf { v -> v.consumption.toDouble() }.toFloat(),
                            usage = u.sumOf { v -> ((v.consumption / 100) * v.price).toDouble() }.toFloat(),
                            averagePrice = u.map { v -> v.price }.average().toFloat(),
                            fromUnix = u.minBy { v -> v.fromUnix }.fromUnix,
                            from = null,
                            to = null
                        )
                    },
                null
            )
        }
    }

    override fun clearCache() {
        cachedTariffs.clear()
        cachedConsumption.clear()
        cachedMeterDetails = null
    }

    private suspend fun getConsumption(
        timePeriod: TimePeriod
    ): List<Consumption> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis() / 1000L
        val items = when (timePeriod) {
            TimePeriod.Now -> 0
            TimePeriod.Day -> 24 * 2
            TimePeriod.Week -> 7 * 24 * 2
            TimePeriod.Month -> 31 * 24 * 2
        }
        val cacheLookup = cachedConsumption.getOrDefault(timePeriod.toString(), null)
        if (cacheLookup == null || (now - cacheLookup.time) > Constants.CACHE_TIMEOUT) {
            Timber.d("Consumption cache miss")
            // to minimise api calls when debugging, random consumption is generated
            if (BuildConfig.DEBUG) {
                val c = 60 * 30
                val generatedConsumption = (0..<items).map {
                    val interval = (items - it - 1) * c
                    val end = ((now / c) * c) - interval
                    Consumption(
                        consumption = Random.nextFloat() * 5,
                        intervalStart = Instant.ofEpochSecond(end - (c)).toString(),
                        intervalEnd = Instant.ofEpochSecond(end).toString()
                    )
                }
                cachedConsumption[timePeriod.toString()] = CachedResponse(now, generatedConsumption)
                return@withContext generatedConsumption
            } else {
                val mpan = mmkvRepository.mpan
                val serialNumber = mmkvRepository.serialNumber
                if (mpan == null || serialNumber == null) return@withContext emptyList()
                val consumption = octopusApi.getConsumption(
                    mpan = mpan,
                    serialNumber = serialNumber,
                    periodFrom = null,
                    pageSize = items
                ).consumption
                cachedConsumption[timePeriod.toString()] = CachedResponse(now, consumption)
                return@withContext consumption
            }
        } else {
            Timber.d("Consumption cache hit")
            return@withContext cacheLookup.response
        }
    }

    private companion object {
        fun getObtainKrakenTokenMutation(apiKey: String) = "mutation obtainKrakenToken { obtainKrakenToken(input: { APIKey: \"$apiKey\" }) { token } }"
        fun getAccountNumberQuery() = "query GetApiAccessInformation { viewer { accounts { number } } }"
        fun getPropertyDetailsQuery() = "query GetPropertyDetails(\$accountNumber: String!) { account (accountNumber: \$accountNumber) { properties { electricityMeterPoints { mpan meters { serialNumber } } } } }"
    }

}