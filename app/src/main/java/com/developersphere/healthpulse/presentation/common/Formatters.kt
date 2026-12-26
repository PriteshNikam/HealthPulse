package com.developersphere.healthpulse.presentation.common

import androidx.annotation.StringRes
import com.developersphere.healthpulse.R
import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.WorkoutType
import java.text.NumberFormat
import java.time.Duration

@StringRes
fun WorkoutType.labelRes(): Int = when (this) {
    WorkoutType.RUNNING -> R.string.workout_running
    WorkoutType.WALKING -> R.string.workout_walking
    WorkoutType.CYCLING -> R.string.workout_cycling
    WorkoutType.SWIMMING -> R.string.workout_swimming
    WorkoutType.STRENGTH_TRAINING -> R.string.workout_strength
    WorkoutType.HIIT -> R.string.workout_hiit
    WorkoutType.YOGA -> R.string.workout_yoga
    WorkoutType.HIKING -> R.string.workout_hiking
    WorkoutType.OTHER -> R.string.workout_other
}

@StringRes
fun HealthError.messageRes(): Int = when (this) {
    HealthError.PermissionDenied -> R.string.error_permission_denied
    HealthError.ServiceUnavailable -> R.string.error_service_unavailable
    HealthError.InvalidInput -> R.string.error_invalid_input
    is HealthError.Unknown -> R.string.error_unknown
}

fun formatCount(value: Number): String = NumberFormat.getIntegerInstance().format(value)

fun Duration.hoursPart(): Long = toHours()

fun Duration.minutesPart(): Long = toMinutes() % 60

fun Duration.toHoursFloat(): Float = toMinutes() / 60f
