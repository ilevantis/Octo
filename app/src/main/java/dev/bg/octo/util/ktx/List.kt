package dev.bg.octo.util.ktx

import dev.bg.octo.data.response.Tariff

fun List<Tariff>.getTariffsFromNow(
    inclusive: Boolean = false
): List<Tariff> {
    return if (inclusive) {
        val now = System.currentTimeMillis() / 1000L
        val current = (this).find { t ->
            t.validFromAsUnix() <= now && now <= t.validToAsUnix()
        }
        return if (current == null) {
            this
                .filter { t -> t.timeRelativity() >= 0 }
                .sortedBy { t -> t.validFromAsUnix() }
        } else {
           this
               .filter { t -> t.timeRelativity() >= 0 }
               .plus(current)
               .sortedBy { t -> t.validFromAsUnix() }
        }
    } else {
        this
            .filter { t -> t.timeRelativity() >= 0 }
            .sortedBy { t -> t.validFromAsUnix() }
    }
}