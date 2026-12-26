package com.developersphere.healthpulse.domain.usecase

import com.developersphere.healthpulse.domain.model.DailyCalories
import com.developersphere.healthpulse.domain.model.DailySleep
import com.developersphere.healthpulse.domain.model.DailySteps
import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.WeeklyHealthData
import com.developersphere.healthpulse.domain.model.WorkoutEntry
import com.developersphere.healthpulse.domain.model.WorkoutType
import com.developersphere.healthpulse.fake.FakeHealthRepository
import com.developersphere.healthpulse.fake.MutableClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class GetWeeklySummaryUseCaseTest {

    private val today = LocalDate.of(2025, 3, 14)
    private val clock = MutableClock(Instant.parse("2025-03-14T10:00:00Z"))
    private val repository = FakeHealthRepository()
    private val useCase = GetWeeklySummaryUseCase(repository, clock)

    @Test
    fun `requests the last seven days including today`() = runTest {
        useCase()

        assertEquals(today.minusDays(6) to today, repository.lastRange)
    }

    @Test
    fun `fills missing days with zero and keeps order`() = runTest {
        repository.healthDataResult = HealthResult.Success(
            WeeklyHealthData(
                steps = listOf(DailySteps(today, 5_000), DailySteps(today.minusDays(6), 2_000)),
                sleep = emptyList(),
                calories = listOf(DailyCalories(today.minusDays(3), 300.0)),
                workouts = emptyList()
            )
        )

        val summary = (useCase() as HealthResult.Success).data

        assertEquals(7, summary.steps.size)
        assertEquals((6 downTo 0).map { today.minusDays(it.toLong()) }, summary.steps.map { it.date })
        assertEquals(listOf(2_000L, 0, 0, 0, 0, 0, 5_000), summary.steps.map { it.count })
        assertEquals(300.0, summary.calories[3].kilocalories, 0.001)
        assertTrue(summary.sleep.all { it.duration.isZero })
    }

    @Test
    fun `calculates totals and averages`() = runTest {
        repository.healthDataResult = HealthResult.Success(
            WeeklyHealthData(
                steps = (0..6).map { DailySteps(today.minusDays(it.toLong()), 7_000) },
                sleep = listOf(
                    DailySleep(today, Duration.ofHours(8)),
                    DailySleep(today.minusDays(1), Duration.ofHours(6)),
                    // a nap on the same day adds to that day
                    DailySleep(today.minusDays(1), Duration.ofMinutes(30))
                ),
                calories = listOf(
                    DailyCalories(today, 250.5),
                    DailyCalories(today.minusDays(2), 100.0)
                ),
                workouts = emptyList()
            )
        )

        val summary = (useCase() as HealthResult.Success).data

        assertEquals(49_000L, summary.totalSteps)
        assertEquals(7_000L, summary.averageSteps)
        assertEquals(Duration.ofHours(8), summary.sleep.last().duration)
        assertEquals(Duration.ofMinutes(390), summary.sleep[5].duration)
        // averaged over nights that actually have sleep
        assertEquals(Duration.ofMinutes(435), summary.averageSleep)
        assertEquals(350.5, summary.totalCalories, 0.001)
        assertFalse(summary.isEmpty)
    }

    @Test
    fun `sorts workouts newest first`() = runTest {
        val older = workout("a", Instant.parse("2025-03-10T07:00:00Z"))
        val newer = workout("b", Instant.parse("2025-03-13T07:00:00Z"))
        repository.healthDataResult = HealthResult.Success(
            FakeHealthRepository.emptyWeek().copy(workouts = listOf(older, newer))
        )

        val summary = (useCase() as HealthResult.Success).data

        assertEquals(listOf("b", "a"), summary.workouts.map { it.id })
        assertFalse(summary.isEmpty)
    }

    @Test
    fun `empty week is flagged as empty`() = runTest {
        val summary = (useCase() as HealthResult.Success).data

        assertTrue(summary.isEmpty)
        assertEquals(Duration.ZERO, summary.averageSleep)
    }

    @Test
    fun `passes repository failure through`() = runTest {
        repository.healthDataResult = HealthResult.Failure(HealthError.ServiceUnavailable)

        assertEquals(HealthResult.Failure(HealthError.ServiceUnavailable), useCase())
    }

    private fun workout(id: String, start: Instant) = WorkoutEntry(
        id = id,
        type = WorkoutType.RUNNING,
        startTime = start,
        duration = Duration.ofMinutes(30)
    )
}
