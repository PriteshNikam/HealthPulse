package com.developersphere.healthpulse.domain.usecase

import com.developersphere.healthpulse.domain.model.DailyCalories
import com.developersphere.healthpulse.domain.model.DailySleep
import com.developersphere.healthpulse.domain.model.DailySteps
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.WeeklyHealthData
import com.developersphere.healthpulse.domain.model.WeeklySummary
import com.developersphere.healthpulse.domain.repository.HealthRepository
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

class GetWeeklySummaryUseCase @Inject constructor(
    private val repository: HealthRepository,
    private val clock: Clock
) {

    suspend operator fun invoke(): HealthResult<WeeklySummary> {
        val today = LocalDate.now(clock)
        val firstDay = today.minusDays(DAYS_IN_WEEK - 1L)

        return when (val result = repository.getHealthData(firstDay, today)) {
            is HealthResult.Success -> HealthResult.Success(result.data.toSummary(firstDay))
            is HealthResult.Failure -> result
        }
    }

    // health connect skips days without data, so pad the week with zeros
    private fun WeeklyHealthData.toSummary(firstDay: LocalDate): WeeklySummary {
        val days = (0 until DAYS_IN_WEEK).map { firstDay.plusDays(it.toLong()) }

        val stepsByDay = steps.groupBy { it.date }
        val sleepByDay = sleep.groupBy { it.date }
        val caloriesByDay = calories.groupBy { it.date }

        val weekSteps = days.map { day ->
            DailySteps(day, stepsByDay[day].orEmpty().sumOf { it.count })
        }
        val weekSleep = days.map { day ->
            DailySleep(
                day,
                sleepByDay[day].orEmpty().fold(Duration.ZERO) { acc, item -> acc + item.duration }
            )
        }
        val weekCalories = days.map { day ->
            DailyCalories(day, caloriesByDay[day].orEmpty().sumOf { it.kilocalories })
        }

        val totalSteps = weekSteps.sumOf { it.count }
        val nightsWithSleep = weekSleep.filterNot { it.duration.isZero }
        val averageSleep = if (nightsWithSleep.isEmpty()) {
            Duration.ZERO
        } else {
            nightsWithSleep.fold(Duration.ZERO) { acc, item -> acc + item.duration }
                .dividedBy(nightsWithSleep.size.toLong())
        }

        return WeeklySummary(
            steps = weekSteps,
            sleep = weekSleep,
            calories = weekCalories,
            workouts = workouts.sortedByDescending { it.startTime },
            totalSteps = totalSteps,
            averageSteps = totalSteps / DAYS_IN_WEEK,
            averageSleep = averageSleep,
            totalCalories = weekCalories.sumOf { it.kilocalories }
        )
    }

    companion object {
        const val DAYS_IN_WEEK = 7
    }
}
