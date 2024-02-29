package dev.bg.octo.repository

import dev.bg.octo.data.internal.TimePeriod
import dev.bg.octo.data.internal.db.StoredTariff
import dev.bg.octo.db.OctoDatabase
import dev.bg.octo.db.dao.TariffHistoryDao
import dev.bg.octo.util.ktx.withTimePeriodBound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

interface DbRepository {
    suspend fun getAllHistory(): List<StoredTariff>
    suspend fun getCurrentTariff(
        tariff: String,
        region: String
    ): StoredTariff?
    suspend fun getTariffHistoryFromTime(
        timePeriod: TimePeriod,
        tariff: String,
        region: String,
        trim: Boolean = false
    ): List<StoredTariff>
    suspend fun insertTariffs(tariffs: List<StoredTariff>)
    suspend fun deleteOldTariffs(): Int
    suspend fun deleteAllTariffs(): Int
    suspend fun clearAllTables()
}

class DbRepositoryImpl @Inject constructor(
    private val database: OctoDatabase,
    private val tariffHistoryDao: TariffHistoryDao
): DbRepository {

    override suspend fun getAllHistory(): List<StoredTariff> = withContext(Dispatchers.IO) {
        return@withContext tariffHistoryDao.getAllHistory()
    }

    override suspend fun getCurrentTariff(
        tariff: String,
        region: String
    ): StoredTariff? = withContext(Dispatchers.IO) {
        return@withContext tariffHistoryDao.getCurrentTariff(
            System.currentTimeMillis() / 1000L,
            tariff,
            region
        )
    }

    override suspend fun getTariffHistoryFromTime(
        timePeriod: TimePeriod,
        tariff: String,
        region: String,
        trim: Boolean
    ): List<StoredTariff> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis() / 1000L
        val diff = now.withTimePeriodBound(timePeriod)
        if (trim) {
            return@withContext tariffHistoryDao
                .getTariffHistoryFromTime(diff, tariff, region)
                .filter { t -> t.validFromUnix <= now }
        } else {
            return@withContext tariffHistoryDao.getTariffHistoryFromTime(diff, tariff, region)
        }
    }

    override suspend fun insertTariffs(tariffs: List<StoredTariff>) = withContext(Dispatchers.IO) {
        Timber.d("Inserting ${tariffs.size} records")
        return@withContext tariffHistoryDao.insertTariffs(tariffs)
    }

    override suspend fun deleteOldTariffs(): Int = withContext(Dispatchers.IO) {
        val time = (System.currentTimeMillis() / 1000L) - (3600 * 24 * 31) // delete entries older than a month
        return@withContext tariffHistoryDao.deleteOldTariffs(time)
    }

    override suspend fun deleteAllTariffs(): Int = withContext(Dispatchers.IO) {
        Timber.d("Delete all tariffs from DB")
        return@withContext tariffHistoryDao.deleteAllTariffs()
    }

    override suspend fun clearAllTables() {
        database.clearAllTables()
    }

}