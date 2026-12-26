package com.developersphere.healthpulse.domain.usecase

import com.developersphere.healthpulse.domain.model.HealthConnectAvailability
import com.developersphere.healthpulse.domain.model.HealthConnectStatus
import com.developersphere.healthpulse.fake.FakeHealthRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CheckHealthConnectAvailabilityUseCaseTest {

    private val repository = FakeHealthRepository()
    private val useCase = CheckHealthConnectAvailabilityUseCase(repository)

    @Test
    fun `returns not supported when sdk is unavailable`() = runTest {
        repository.availability = HealthConnectAvailability.NOT_SUPPORTED

        assertEquals(HealthConnectStatus.NOT_SUPPORTED, useCase())
    }

    @Test
    fun `returns update required when provider is outdated`() = runTest {
        repository.availability = HealthConnectAvailability.UPDATE_REQUIRED

        assertEquals(HealthConnectStatus.UPDATE_REQUIRED, useCase())
    }

    @Test
    fun `asks for permissions when not all are granted`() = runTest {
        repository.permissionsGranted = false

        assertEquals(HealthConnectStatus.PERMISSIONS_REQUIRED, useCase())
    }

    @Test
    fun `ready when available and granted`() = runTest {
        assertEquals(HealthConnectStatus.READY, useCase())
    }
}
