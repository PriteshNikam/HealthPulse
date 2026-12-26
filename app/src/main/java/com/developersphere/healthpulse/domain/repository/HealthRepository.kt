package com.developersphere.healthpulse.domain.repository

import com.developersphere.healthpulse.domain.model.HealthConnectAvailability
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.NewWorkout
import com.developersphere.healthpulse.domain.model.WeeklyHealthData
import java.time.LocalDate

interface HealthRepository {

    val requiredPermissions: Set<String>

    suspend fun getAvailability(): HealthConnectAvailability

    suspend fun hasAllPermissions(): Boolean

    suspend fun getHealthData(from: LocalDate, to: LocalDate): HealthResult<WeeklyHealthData>

    suspend fun logWorkout(workout: NewWorkout): HealthResult<Unit>
}
