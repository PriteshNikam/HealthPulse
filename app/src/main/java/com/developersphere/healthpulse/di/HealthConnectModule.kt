package com.developersphere.healthpulse.di

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import com.developersphere.healthpulse.data.healthconnect.HealthConnectManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HealthConnectModule {

    // injected as Lazy, never resolve this before checking the sdk status
    @Provides
    @Singleton
    fun provideHealthConnectClient(@ApplicationContext context: Context): HealthConnectClient =
        HealthConnectClient.getOrCreate(context, HealthConnectManager.PROVIDER_PACKAGE_NAME)

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
