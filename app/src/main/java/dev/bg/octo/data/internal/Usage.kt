package dev.bg.octo.data.internal

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import java.util.Date
import java.util.Locale

sealed class Usage {
    abstract val consumption: Float
    abstract val usage: Float
    abstract val fromUnix: Long
    abstract val from: String?
    abstract val to: String?

    fun shortFormDate(): String {
        val inDate = if (from == null) Date(this.fromUnix * 1000L) else SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("Zulu")
        }.parse(this.from)
        return SimpleDateFormat("dd'/'MM HH:mm", Locale.getDefault()).format(inDate)
    }
}

data class SinglePointUsage(
    override val consumption: Float,
    override val usage: Float,
    override val fromUnix: Long,
    override val from: String?,
    override val to: String?,
    val price: Float
): Usage()

data class GroupedUsage(
    override val consumption: Float,
    override val usage: Float,
    override val fromUnix: Long,
    override val from: String?,
    override val to: String?,
    val averagePrice: Float
): Usage()