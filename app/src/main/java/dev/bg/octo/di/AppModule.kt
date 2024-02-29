package dev.bg.octo.di

import android.app.AlarmManager
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.bg.octo.util.InjectMMKV

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    fun provideAlarmManager(
        @ApplicationContext ctx: Context
    ): AlarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    @Provides
    @InjectMMKV
    fun provideConfigPath(
        @ApplicationContext ctx: Context
    ): String = "${ctx.filesDir.absolutePath}/config"

}