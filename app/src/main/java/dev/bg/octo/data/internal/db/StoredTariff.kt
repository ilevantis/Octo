package dev.bg.octo.data.internal.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.bg.octo.data.response.Tariff

@Entity(tableName = "tariffs")
data class StoredTariff(
    @PrimaryKey
    val validFromUnix: Long,
    @ColumnInfo(name = "tariff")
    val tariff: String,
    @ColumnInfo(name = "region")
    val region: String,
    @ColumnInfo(name = "valid_from")
    val validFrom: String,
    @ColumnInfo(name = "valid_to")
    val validTo: String,
    @ColumnInfo(name = "value_inc_vat")
    val valueIncVat: Float?
) {
    fun asTariff(): Tariff {
        return Tariff(
            valueIncVat = this.valueIncVat,
            validFrom = this.validFrom,
            validTo = this.validTo
        )
    }
}