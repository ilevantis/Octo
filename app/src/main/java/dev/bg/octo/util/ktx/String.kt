package dev.bg.octo.util.ktx

import android.content.Context
import dev.bg.octo.R
import java.time.Instant

fun String?.zuluToUnix(): Long {
    return Instant.parse(this).epochSecond
}

fun String?.toStringOrNotSet(ctx: Context): String {
    return this ?: ctx.getString(R.string.not_set)
}

fun String?.nullToEmpty(): String {
    return this ?: ""
}