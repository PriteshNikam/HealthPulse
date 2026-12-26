package com.developersphere.healthpulse.presentation.dashboard.chart

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

// rounds up to 1, 2, 2.5, 5 or 10 times a power of ten so the axis looks sane
fun niceCeiling(value: Float): Float {
    if (value <= 0f) return 1f
    val magnitude = 10.0.pow(floor(log10(value.toDouble())))
    val fraction = value / magnitude
    val nice = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 2.5 -> 2.5
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return (nice * magnitude).toFloat()
}

fun chartMaxValue(values: List<Float>, goal: Float? = null): Float =
    niceCeiling(max(values.maxOrNull() ?: 0f, goal ?: 0f))

fun scaledHeight(value: Float, maxValue: Float, height: Float): Float {
    if (maxValue <= 0f || height <= 0f) return 0f
    return value.coerceIn(0f, maxValue) / maxValue * height
}

fun yForValue(value: Float, maxValue: Float, height: Float): Float =
    height - scaledHeight(value, maxValue, height)

// center of the slot so bars and line points line up with the day labels
fun xForIndex(index: Int, count: Int, width: Float): Float {
    if (count <= 0) return 0f
    val slot = width / count
    return slot * index + slot / 2f
}
