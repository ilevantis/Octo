package dev.bg.octo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.bg.octo.repository.DbRepository
import dev.bg.octo.repository.DbRepositoryImpl
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.MMKVRepositoryImpl
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.repository.NotificationRepositoryImpl
import dev.bg.octo.repository.OctopusRepository
import dev.bg.octo.repository.OctopusRepositoryImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {

    @Binds
    @Singleton
    abstract fun provideOctopusRepository(repository: OctopusRepositoryImpl): OctopusRepository

    @Binds
    @Singleton
    abstract fun provideNotificationRepository(repository: NotificationRepositoryImpl): NotificationRepository

    @Binds
    @Singleton
    abstract fun provideMMKVRepository(repository: MMKVRepositoryImpl): MMKVRepository

    @Binds
    @Singleton
    abstract fun provideDbRepository(repository: DbRepositoryImpl): DbRepository

}