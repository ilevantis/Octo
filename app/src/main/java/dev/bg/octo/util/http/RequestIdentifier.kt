package dev.bg.octo.util.http

import okhttp3.Request

internal object RequestIdentifier {
    fun identify(
        request: Request
    ) = request.url.hashCode() + 31 * request.method.hashCode()
}