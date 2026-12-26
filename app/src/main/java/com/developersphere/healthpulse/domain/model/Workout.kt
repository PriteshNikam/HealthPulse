package com.developersphere.healthpulse.domain.model

import java.time.Duration
import java.time.Instant

enum class WorkoutType {
    RUNNING,
    WALKING,
    CYCLING,
    SWIMMING,
    STRENGTH_TRAINING,
    HIIT,
    YOGA,
    HIKING,
    OTHER
}

data class WorkoutEntry(
    val id: String,
    val type: WorkoutType,
    val startTime: Instant,
    val duration: Duration
)

data class NewWorkout(
    val type: WorkoutType,
    val startTime: Instant,
    val endTime: Instant,
    val kilocalories: Double
)
