package dev.bg.octo.util.ktx

import java.text.DecimalFormat
import java.util.Locale

fun Float?.toDecimalPlaces(
    decimalPlaces: Int
): String {
    return "%.${decimalPlaces}f".format(this)
}

fun Float?.toCurrency(
    decimalPlaces: Int = 2
): String {
    return DecimalFormat
        .getCurrencyInstance(Locale.UK).apply {
            minimumFractionDigits = decimalPlaces
        }
        .format(this ?: 0f)
}