package com.developersphere.healthpulse.domain.usecase

import com.developersphere.healthpulse.domain.model.HealthConnectAvailability
import com.developersphere.healthpulse.domain.model.HealthConnectStatus
import com.developersphere.healthpulse.domain.repository.HealthRepository
import javax.inject.Inject

class CheckHealthConnectAvailabilityUseCase @Inject constructor(
    private val repository: HealthRepository
) {

    val requiredPermissions: Set<String>
        get() = repository.requiredPermissions

    suspend operator fun invoke(): HealthConnectStatus =
        when (repository.getAvailability()) {
            HealthConnectAvailability.NOT_SUPPORTED -> HealthConnectStatus.NOT_SUPPORTED
            HealthConnectAvailability.UPDATE_REQUIRED -> HealthConnectStatus.UPDATE_REQUIRED
            HealthConnectAvailability.AVAILABLE -> {
                if (repository.hasAllPermissions()) {
                    HealthConnectStatus.READY
                } else {
                    HealthConnectStatus.PERMISSIONS_REQUIRED
                }
            }
        }
}
