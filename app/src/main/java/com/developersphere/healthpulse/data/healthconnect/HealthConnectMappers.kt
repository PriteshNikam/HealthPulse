package com.developersphere.healthpulse.data.healthconnect

import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import com.developersphere.healthpulse.domain.model.DailyCalories
import com.developersphere.healthpulse.domain.model.DailySleep
import com.developersphere.healthpulse.domain.model.DailySteps
import com.developersphere.healthpulse.domain.model.WorkoutEntry
import com.developersphere.healthpulse.domain.model.WorkoutType
import java.time.Duration
import java.time.ZoneId

fun AggregationResultGroupedByPeriod.toDailySteps() = DailySteps(
    date = startTime.toLocalDate(),
    count = result[StepsRecord.COUNT_TOTAL] ?: 0L
)

fun AggregationResultGroupedByPeriod.toDailyCalories() = DailyCalories(
    date = startTime.toLocalDate(),
    kilocalories = result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
)

// a night belongs to the day you wake up on
fun SleepSessionRecord.toDailySleep(zoneId: ZoneId) = DailySleep(
    date = endTime.atZone(endZoneOffset ?: zoneId).toLocalDate(),
    duration = Duration.between(startTime, endTime)
)

fun ExerciseSessionRecord.toWorkoutEntry() = WorkoutEntry(
    id = metadata.id,
    type = exerciseType.toWorkoutType(),
    startTime = startTime,
    duration = Duration.between(startTime, endTime)
)

fun WorkoutType.toExerciseType(): Int = when (this) {
    WorkoutType.RUNNING -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
    WorkoutType.WALKING -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
    WorkoutType.CYCLING -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
    WorkoutType.SWIMMING -> ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL
    WorkoutType.STRENGTH_TRAINING -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
    WorkoutType.HIIT -> ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING
    WorkoutType.YOGA -> ExerciseSessionRecord.EXERCISE_TYPE_YOGA
    WorkoutType.HIKING -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
    WorkoutType.OTHER -> ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
}

fun Int.toWorkoutType(): WorkoutType = when (this) {
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> WorkoutType.RUNNING
    ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> WorkoutType.WALKING
    ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> WorkoutType.CYCLING
    ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> WorkoutType.SWIMMING
    ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> WorkoutType.STRENGTH_TRAINING
    ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> WorkoutType.HIIT
    ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> WorkoutType.YOGA
    ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> WorkoutType.HIKING
    else -> WorkoutType.OTHER
}
