package com.developersphere.healthpulse.presentation.dashboard.chart

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartScaleTest {

    private val delta = 0.001f

    @Test
    fun `nice ceiling rounds up to readable steps`() {
        assertEquals(1f, niceCeiling(0f), delta)
        assertEquals(1f, niceCeiling(-20f), delta)
        assertEquals(1f, niceCeiling(0.8f), delta)
        assertEquals(2000f, niceCeiling(1234f), delta)
        assertEquals(2500f, niceCeiling(2100f), delta)
        assertEquals(5000f, niceCeiling(4999f), delta)
        assertEquals(10_000f, niceCeiling(8000.5f), delta)
        assertEquals(1000f, niceCeiling(1000f), delta)
    }

    @Test
    fun `chart max takes goal into account`() {
        assertEquals(10_000f, chartMaxValue(listOf(3000f, 4500f), goal = 8000f), delta)
        assertEquals(20_000f, chartMaxValue(listOf(12_000f, 4500f), goal = 8000f), delta)
        assertEquals(1f, chartMaxValue(emptyList()), delta)
    }

    @Test
    fun `scaled height is proportional and clamped`() {
        assertEquals(50f, scaledHeight(5f, maxValue = 10f, height = 100f), delta)
        assertEquals(100f, scaledHeight(20f, maxValue = 10f, height = 100f), delta)
        assertEquals(0f, scaledHeight(-3f, maxValue = 10f, height = 100f), delta)
        assertEquals(0f, scaledHeight(5f, maxValue = 0f, height = 100f), delta)
    }

    @Test
    fun `y grows downwards from the top`() {
        assertEquals(100f, yForValue(0f, maxValue = 10f, height = 100f), delta)
        assertEquals(0f, yForValue(10f, maxValue = 10f, height = 100f), delta)
        assertEquals(75f, yForValue(2.5f, maxValue = 10f, height = 100f), delta)
    }

    @Test
    fun `x is centered in each slot`() {
        assertEquals(50f, xForIndex(0, count = 7, width = 700f), delta)
        assertEquals(650f, xForIndex(6, count = 7, width = 700f), delta)
        assertEquals(0f, xForIndex(0, count = 0, width = 700f), delta)
    }
}
