package dev.bg.octo.util.ktx

import dev.bg.octo.BuildConfig

inline fun <T> T.applyIfDebug(
    shortCircuit: Boolean = false,
    block: T.() -> Unit
): T {
    if (!shortCircuit && BuildConfig.DEBUG) {
        block()
    }
    return this
}