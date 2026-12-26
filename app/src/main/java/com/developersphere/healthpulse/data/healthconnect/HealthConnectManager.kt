package com.developersphere.healthpulse.data.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.Period
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context,
    // only touched after sdkStatus() says the provider is there, getOrCreate throws otherwise
    private val client: Lazy<HealthConnectClient>
) {

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class)
    )

    fun sdkStatus(): Int = HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)

    suspend fun getGrantedPermissions(): Set<String> =
        client.get().permissionController.getGrantedPermissions()

    suspend fun aggregateStepsAndCaloriesByDay(
        start: LocalDateTime,
        end: LocalDateTime
    ): List<AggregationResultGroupedByPeriod> =
        client.get().aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = setOf(
                    StepsRecord.COUNT_TOTAL,
                    ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL
                ),
                timeRangeFilter = TimeRangeFilter.between(start, end),
                timeRangeSlicer = Period.ofDays(1)
            )
        )

    suspend fun readSleepSessions(start: Instant, end: Instant): List<SleepSessionRecord> =
        readAll(SleepSessionRecord::class, start, end)

    suspend fun readExerciseSessions(start: Instant, end: Instant): List<ExerciseSessionRecord> =
        readAll(ExerciseSessionRecord::class, start, end)

    suspend fun insertRecords(records: List<Record>): List<String> =
        client.get().insertRecords(records).recordIdsList

    private suspend fun <T : Record> readAll(
        type: KClass<T>,
        start: Instant,
        end: Instant
    ): List<T> {
        val records = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val response = client.get().readRecords(
                ReadRecordsRequest(
                    recordType = type,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageToken = pageToken
                )
            )
            records += response.records
            pageToken = response.pageToken
        } while (pageToken != null)
        return records
    }

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"
    }
}
