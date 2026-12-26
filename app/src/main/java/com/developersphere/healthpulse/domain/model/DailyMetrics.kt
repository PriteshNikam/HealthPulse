package com.developersphere.healthpulse.domain.model

import java.time.Duration
import java.time.LocalDate

data class DailySteps(
    val date: LocalDate,
    val count: Long
)

data class DailySleep(
    val date: LocalDate,
    val duration: Duration
)

data class DailyCalories(
    val date: LocalDate,
    val kilocalories: Double
)
