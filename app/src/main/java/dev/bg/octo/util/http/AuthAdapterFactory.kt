package dev.bg.octo.util.http

import dev.bg.octo.util.Authenticated
import retrofit2.CallAdapter
import retrofit2.Retrofit
import java.lang.reflect.Type

class AuthAdapterFactory(
    private val map: MutableMap<Int, String> = mutableMapOf()
): CallAdapter.Factory() {

    @Suppress("UNCHECKED_CAST")
    override fun get(
        returnType: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit
    ): CallAdapter<*, *>? {
        val factories = retrofit.callAdapterFactories().filterNot { it is AuthAdapterFactory }
        for (i in factories.indices) {
            val adapter = factories[i].get(returnType, annotations, retrofit)
            if (adapter != null) {
                if (requiresAuth(annotations)) {
                    return ProxyCallAdapter(
                        adapter as CallAdapter<Any, Any>,
                        map,
                        "auth"
                    )
                }
                return adapter
            }
        }
        return null
    }

    private fun requiresAuth(annotations: Array<out Annotation>): Boolean {
        return annotations.any { a -> a.annotationClass == Authenticated::class }
    }

}