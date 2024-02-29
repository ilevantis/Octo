package dev.bg.octo.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.bg.octo.db.OctoDatabase
import dev.bg.octo.db.dao.NotificationDao
import dev.bg.octo.db.dao.TariffHistoryDao
import dev.bg.octo.util.ktx.applyIfDebug
import timber.log.Timber
import java.util.concurrent.Executors
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DbModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext ctx: Context
    ): OctoDatabase = Room
        .databaseBuilder(
            ctx,
            OctoDatabase::class.java,
            "octo_db"
        ).applyIfDebug(true) {
            setQueryCallback({ sqlQuery, bindArgs ->
                if (
                    sqlQuery.contains("FROM tariffs") ||
                    sqlQuery.contains("FROM notifications") ||
                    (sqlQuery.contains("`notifications`") && !sqlQuery.contains("TRIGGER"))
                ) {
                    Timber.d("$sqlQuery $bindArgs")
                }
            }, Executors.newSingleThreadExecutor())
        }
        .build()

    @Provides
    @Singleton
    fun provideTariffHistoryDao(
        db: OctoDatabase
    ): TariffHistoryDao = db.tariffHistoryDao()

    @Provides
    @Singleton
    fun provideNotificationDao(
        db: OctoDatabase
    ): NotificationDao = db.notificationDao()

}