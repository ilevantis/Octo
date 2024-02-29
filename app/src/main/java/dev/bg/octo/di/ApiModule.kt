package dev.bg.octo.di

import com.squareup.moshi.Moshi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.bg.octo.api.NtfyApi
import dev.bg.octo.api.OctopusApi
import dev.bg.octo.util.NtfyAPI
import dev.bg.octo.util.OctopusAPI
import dev.bg.octo.util.http.AuthAdapterFactory
import dev.bg.octo.util.http.AuthInterceptor
import dev.bg.octo.util.ktx.applyIfDebug
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder().build()

    @Provides
    @Singleton
    fun provideLogger(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        setLevel(HttpLoggingInterceptor.Level.BODY)
    }

    @Provides
    @Singleton
    @OctopusAPI
    fun provideAuthMap(): MutableMap<Int, String> = mutableMapOf()

    @Provides
    @Singleton
    @OctopusAPI
    fun provideOctopusOkHttpClient(
        @OctopusAPI map: MutableMap<Int, String>,
        httpLoggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder().apply {
        addInterceptor(AuthInterceptor(map))
    }.applyIfDebug {
        addInterceptor(httpLoggingInterceptor)
    }.build()

    @Provides
    @Singleton
    @NtfyAPI
    fun provideBaseOkHttpClient(
        httpLoggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder().applyIfDebug {
        addInterceptor(httpLoggingInterceptor)
    }.build()

    @Provides
    @Singleton
    @OctopusAPI
    fun provideOctopusRetrofit(
        moshi: Moshi,
        @OctopusAPI map: MutableMap<Int, String>,
        @OctopusAPI okHttpClient: OkHttpClient
    ): Retrofit = Retrofit.Builder().apply {
        client(okHttpClient)
        addCallAdapterFactory(AuthAdapterFactory(map))
        addConverterFactory(MoshiConverterFactory.create(moshi))
        baseUrl("https://api.octopus.energy")
    }.build()

    @Provides
    @Singleton
    @NtfyAPI
    fun provideNtfyRetrofit(
        moshi: Moshi,
        @NtfyAPI okHttpClient: OkHttpClient
    ): Retrofit = Retrofit.Builder().apply {
        client(okHttpClient)
        addConverterFactory(MoshiConverterFactory.create(moshi))
        baseUrl("https://dev.bg.octo.ntfystub")
    }.build()

    @Provides
    @Singleton
    fun provideOctopusApi(
        @OctopusAPI retrofit: Retrofit
    ): OctopusApi = retrofit.create(OctopusApi::class.java)

    @Provides
    @Singleton
    fun provideNtfyApi(
        @NtfyAPI retrofit: Retrofit
    ): NtfyApi = retrofit.create(NtfyApi::class.java)

}