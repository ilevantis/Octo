package dev.bg.octo.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.bg.octo.data.internal.db.StoredTariff

@Dao
interface TariffHistoryDao {

    @Query("SELECT * FROM tariffs")
    fun getAllHistory(): List<StoredTariff>

    @Query("SELECT * FROM tariffs WHERE validFromUnix <= :time AND tariff = :tariff AND region = :region ORDER BY validFromUnix DESC LIMIT 1")
    fun getCurrentTariff(
        time: Long,
        tariff: String,
        region: String
    ): StoredTariff?

    @Query("SELECT * FROM tariffs WHERE validFromUnix >= :time AND tariff = :tariff AND region = :region")
    fun getTariffHistoryFromTime(
        time: Long,
        tariff: String,
        region: String
    ): List<StoredTariff>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTariffs(tariffs: List<StoredTariff>)

    @Query("DELETE FROM tariffs WHERE validFromUnix < :time")
    fun deleteOldTariffs(time: Long): Int

    @Query("DELETE FROM tariffs")
    fun deleteAllTariffs(): Int

}