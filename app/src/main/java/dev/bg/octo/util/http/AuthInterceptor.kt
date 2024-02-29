package dev.bg.octo.util.http

import com.tencent.mmkv.MMKV
import dev.bg.octo.data.internal.MMKVKeys
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.Response

private val authMMKV = MMKV.mmkvWithID(MMKVKeys.Auth.ID.key, MMKV.MULTI_PROCESS_MODE)

class AuthInterceptor(
    private val map: MutableMap<Int, String>
): Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var r = chain.request()
        val annotation = map[RequestIdentifier.identify(r)]
        annotation?.also {
            authMMKV.decodeString(MMKVKeys.Auth.ApiKey.key, null)?.let { token ->
                r = chain
                    .request()
                    .newBuilder()
                    .addHeader("Authorization", Credentials.basic(token, ""))
                    .build()
            }
        }
        return chain.proceed(r)
    }

}