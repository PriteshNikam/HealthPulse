package com.developersphere.healthpulse.domain.usecase

import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.WorkoutType
import com.developersphere.healthpulse.fake.FakeHealthRepository
import com.developersphere.healthpulse.fake.MutableClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class LogWorkoutUseCaseTest {

    private val now = Instant.parse("2025-03-14T18:30:00Z")
    private val repository = FakeHealthRepository()
    private val useCase = LogWorkoutUseCase(repository, MutableClock(now))

    @Test
    fun `logs workout ending now`() = runTest {
        val result = useCase(WorkoutType.CYCLING, durationMinutes = 45, kilocalories = 320.0)

        assertEquals(HealthResult.Success(Unit), result)
        val workout = repository.loggedWorkouts.single()
        assertEquals(WorkoutType.CYCLING, workout.type)
        assertEquals(now, workout.endTime)
        assertEquals(Instant.parse("2025-03-14T17:45:00Z"), workout.startTime)
        assertEquals(320.0, workout.kilocalories, 0.001)
    }

    @Test
    fun `rejects zero or too long duration`() = runTest {
        val zero = useCase(WorkoutType.RUNNING, durationMinutes = 0, kilocalories = 0.0)
        val tooLong = useCase(
            WorkoutType.RUNNING,
            durationMinutes = LogWorkoutUseCase.MAX_DURATION_MINUTES + 1,
            kilocalories = 0.0
        )

        assertEquals(HealthResult.Failure(HealthError.InvalidInput), zero)
        assertEquals(HealthResult.Failure(HealthError.InvalidInput), tooLong)
        assertTrue(repository.loggedWorkouts.isEmpty())
    }

    @Test
    fun `rejects negative or huge calories`() = runTest {
        val negative = useCase(WorkoutType.YOGA, durationMinutes = 30, kilocalories = -1.0)
        val huge = useCase(WorkoutType.YOGA, durationMinutes = 30, kilocalories = 50_000.0)

        assertEquals(HealthResult.Failure(HealthError.InvalidInput), negative)
        assertEquals(HealthResult.Failure(HealthError.InvalidInput), huge)
        assertTrue(repository.loggedWorkouts.isEmpty())
    }

    @Test
    fun `returns repository error`() = runTest {
        repository.logWorkoutResult = HealthResult.Failure(HealthError.PermissionDenied)

        val result = useCase(WorkoutType.WALKING, durationMinutes = 20, kilocalories = 0.0)

        assertEquals(HealthResult.Failure(HealthError.PermissionDenied), result)
    }
}
