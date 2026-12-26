package com.developersphere.healthpulse.fake

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class MutableClock(
    private var now: Instant,
    private val zone: ZoneId = ZoneOffset.UTC
) : Clock() {

    fun advanceBy(duration: Duration) {
        now = now.plus(duration)
    }

    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)

    override fun instant(): Instant = now
}
