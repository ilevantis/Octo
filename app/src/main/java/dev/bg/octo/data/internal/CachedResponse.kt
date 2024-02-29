package dev.bg.octo.data.internal

data class CachedResponse<out T>(
    val time: Long,
    val response: List<T>
)