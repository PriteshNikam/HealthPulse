package com.developersphere.healthpulse.domain.model

import java.time.Duration

data class WeeklyHealthData(
    val steps: List<DailySteps>,
    val sleep: List<DailySleep>,
    val calories: List<DailyCalories>,
    val workouts: List<WorkoutEntry>
)

data class WeeklySummary(
    val steps: List<DailySteps>,
    val sleep: List<DailySleep>,
    val calories: List<DailyCalories>,
    val workouts: List<WorkoutEntry>,
    val totalSteps: Long,
    val averageSteps: Long,
    val averageSleep: Duration,
    val totalCalories: Double
) {
    val isEmpty: Boolean
        get() = totalSteps == 0L && totalCalories == 0.0 &&
            averageSleep.isZero && workouts.isEmpty()
}
