package com.developersphere.healthpulse.domain.model

enum class HealthConnectAvailability {
    AVAILABLE,
    NOT_SUPPORTED,
    UPDATE_REQUIRED
}

enum class HealthConnectStatus {
    READY,
    PERMISSIONS_REQUIRED,
    NOT_SUPPORTED,
    UPDATE_REQUIRED
}
