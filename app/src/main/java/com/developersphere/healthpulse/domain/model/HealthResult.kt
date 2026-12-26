package com.developersphere.healthpulse.domain.model

sealed interface HealthResult<out T> {
    data class Success<T>(val data: T) : HealthResult<T>
    data class Failure(val error: HealthError) : HealthResult<Nothing>
}

sealed interface HealthError {
    data object PermissionDenied : HealthError
    data object ServiceUnavailable : HealthError
    data object InvalidInput : HealthError
    data class Unknown(val message: String?) : HealthError
}
