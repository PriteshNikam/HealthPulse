package com.developersphere.healthpulse.domain.usecase

import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.NewWorkout
import com.developersphere.healthpulse.domain.model.WorkoutType
import com.developersphere.healthpulse.domain.repository.HealthRepository
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

class LogWorkoutUseCase @Inject constructor(
    private val repository: HealthRepository,
    private val clock: Clock
) {

    suspend operator fun invoke(
        type: WorkoutType,
        durationMinutes: Int,
        kilocalories: Double
    ): HealthResult<Unit> {
        if (!isValidDuration(durationMinutes) || !isValidCalories(kilocalories)) {
            return HealthResult.Failure(HealthError.InvalidInput)
        }

        // treat the workout as one that just finished
        val endTime = clock.instant()
        val startTime = endTime.minus(Duration.ofMinutes(durationMinutes.toLong()))

        return repository.logWorkout(
            NewWorkout(
                type = type,
                startTime = startTime,
                endTime = endTime,
                kilocalories = kilocalories
            )
        )
    }

    companion object {
        const val MAX_DURATION_MINUTES = 24 * 60
        const val MAX_KILOCALORIES = 10_000.0

        fun isValidDuration(minutes: Int) = minutes in 1..MAX_DURATION_MINUTES

        fun isValidCalories(kilocalories: Double) = kilocalories in 0.0..MAX_KILOCALORIES
    }
}
