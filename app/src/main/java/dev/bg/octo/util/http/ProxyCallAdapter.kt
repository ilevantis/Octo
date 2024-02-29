package dev.bg.octo.util.http

import retrofit2.Call
import retrofit2.CallAdapter
import java.lang.reflect.Type

class ProxyCallAdapter(
    private val adapter: CallAdapter<Any, Any>,
    private val map: MutableMap<Int, String>,
    private val key: String
): CallAdapter<Any, Any> {

    override fun responseType(): Type = adapter.responseType()

    override fun adapt(call: Call<Any>): Any {
        map[RequestIdentifier.identify(call.request())] = key
        return adapter.adapt(call)
    }

}