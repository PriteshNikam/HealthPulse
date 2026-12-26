package com.developersphere.healthpulse.di

import com.developersphere.healthpulse.data.repository.HealthRepositoryImpl
import com.developersphere.healthpulse.domain.repository.HealthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindHealthRepository(
        repositoryImpl: HealthRepositoryImpl
    ): HealthRepository
}
