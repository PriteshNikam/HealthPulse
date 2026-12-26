package com.developersphere.healthpulse.fake

import com.developersphere.healthpulse.domain.model.HealthConnectAvailability
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.NewWorkout
import com.developersphere.healthpulse.domain.model.WeeklyHealthData
import com.developersphere.healthpulse.domain.repository.HealthRepository
import kotlinx.coroutines.CompletableDeferred
import java.time.LocalDate

class FakeHealthRepository : HealthRepository {

    var availability = HealthConnectAvailability.AVAILABLE
    var permissionsGranted = true
    var healthDataResult: HealthResult<WeeklyHealthData> = HealthResult.Success(emptyWeek())
    var logWorkoutResult: HealthResult<Unit> = HealthResult.Success(Unit)

    // lets a test hold the insert in flight
    var logWorkoutGate: CompletableDeferred<Unit>? = null

    var healthDataCalls = 0
        private set
    var lastRange: Pair<LocalDate, LocalDate>? = null
        private set
    val loggedWorkouts = mutableListOf<NewWorkout>()

    override val requiredPermissions: Set<String> = setOf(READ_STEPS, WRITE_EXERCISE)

    override suspend fun getAvailability() = availability

    override suspend fun hasAllPermissions() = permissionsGranted

    override suspend fun getHealthData(
        from: LocalDate,
        to: LocalDate
    ): HealthResult<WeeklyHealthData> {
        healthDataCalls++
        lastRange = from to to
        return healthDataResult
    }

    override suspend fun logWorkout(workout: NewWorkout): HealthResult<Unit> {
        logWorkoutGate?.await()
        loggedWorkouts += workout
        return logWorkoutResult
    }

    companion object {
        const val READ_STEPS = "android.permission.health.READ_STEPS"
        const val WRITE_EXERCISE = "android.permission.health.WRITE_EXERCISE"

        fun emptyWeek() = WeeklyHealthData(
            steps = emptyList(),
            sleep = emptyList(),
            calories = emptyList(),
            workouts = emptyList()
        )
    }
}
