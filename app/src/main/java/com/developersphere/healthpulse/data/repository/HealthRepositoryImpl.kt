package com.developersphere.healthpulse.data.repository

import android.os.RemoteException
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import com.developersphere.healthpulse.data.healthconnect.HealthConnectManager
import com.developersphere.healthpulse.data.healthconnect.toDailyCalories
import com.developersphere.healthpulse.data.healthconnect.toDailySleep
import com.developersphere.healthpulse.data.healthconnect.toDailySteps
import com.developersphere.healthpulse.data.healthconnect.toExerciseType
import com.developersphere.healthpulse.data.healthconnect.toWorkoutEntry
import com.developersphere.healthpulse.di.IoDispatcher
import com.developersphere.healthpulse.domain.model.HealthConnectAvailability
import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.NewWorkout
import com.developersphere.healthpulse.domain.model.WeeklyHealthData
import com.developersphere.healthpulse.domain.repository.HealthRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class HealthRepositoryImpl @Inject constructor(
    private val healthConnectManager: HealthConnectManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : HealthRepository {

    override val requiredPermissions: Set<String>
        get() = healthConnectManager.permissions

    override suspend fun getAvailability(): HealthConnectAvailability = withContext(ioDispatcher) {
        when (healthConnectManager.sdkStatus()) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.UPDATE_REQUIRED

            else -> HealthConnectAvailability.NOT_SUPPORTED
        }
    }

    override suspend fun hasAllPermissions(): Boolean = withContext(ioDispatcher) {
        val result = safeCall {
            healthConnectManager.getGrantedPermissions().containsAll(requiredPermissions)
        }
        result is HealthResult.Success && result.data
    }

    override suspend fun getHealthData(
        from: LocalDate,
        to: LocalDate
    ): HealthResult<WeeklyHealthData> = withContext(ioDispatcher) {
        safeCall {
            val zoneId = ZoneId.systemDefault()
            val start = from.atStartOfDay()
            val end = to.plusDays(1).atStartOfDay()
            val startInstant = start.atZone(zoneId).toInstant()
            val endInstant = end.atZone(zoneId).toInstant()

            coroutineScope {
                val aggregated = async {
                    healthConnectManager.aggregateStepsAndCaloriesByDay(start, end)
                }
                // look back a bit so the first night that started the evening before is included
                val sleep = async {
                    healthConnectManager.readSleepSessions(
                        startInstant.minus(SLEEP_LOOKBACK),
                        endInstant
                    )
                }
                val workouts = async {
                    healthConnectManager.readExerciseSessions(startInstant, endInstant)
                }

                val buckets = aggregated.await()
                WeeklyHealthData(
                    steps = buckets.map { it.toDailySteps() },
                    calories = buckets.map { it.toDailyCalories() },
                    sleep = sleep.await()
                        .map { it.toDailySleep(zoneId) }
                        .filter { it.date in from..to },
                    workouts = workouts.await().map { it.toWorkoutEntry() }
                )
            }
        }
    }

    override suspend fun logWorkout(workout: NewWorkout): HealthResult<Unit> =
        withContext(ioDispatcher) {
            safeCall {
                healthConnectManager.insertRecords(workout.toRecords())
                Unit
            }
        }

    private fun NewWorkout.toRecords(): List<Record> {
        val rules = ZoneId.systemDefault().rules
        val startOffset = rules.getOffset(startTime)
        val endOffset = rules.getOffset(endTime)
        val workoutId = UUID.randomUUID().toString()

        val session = ExerciseSessionRecord(
            startTime = startTime,
            startZoneOffset = startOffset,
            endTime = endTime,
            endZoneOffset = endOffset,
            exerciseType = type.toExerciseType(),
            metadata = manualEntryMetadata("session-$workoutId")
        )
        if (kilocalories <= 0.0) return listOf(session)

        val calories = ActiveCaloriesBurnedRecord(
            startTime = startTime,
            startZoneOffset = startOffset,
            endTime = endTime,
            endZoneOffset = endOffset,
            energy = Energy.kilocalories(kilocalories),
            metadata = manualEntryMetadata("calories-$workoutId")
        )
        return listOf(session, calories)
    }

    private fun manualEntryMetadata(clientRecordId: String) = Metadata(
        clientRecordId = clientRecordId,
        recordingMethod = Metadata.RECORDING_METHOD_MANUAL_ENTRY
    )

    private suspend fun <T> safeCall(block: suspend () -> T): HealthResult<T> =
        try {
            HealthResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Log.w(TAG, "health connect permission missing", e)
            HealthResult.Failure(HealthError.PermissionDenied)
        } catch (e: RemoteException) {
            Log.e(TAG, "health connect remote call failed", e)
            HealthResult.Failure(HealthError.ServiceUnavailable)
        } catch (e: IOException) {
            Log.e(TAG, "health connect io failure", e)
            HealthResult.Failure(HealthError.ServiceUnavailable)
        } catch (e: IllegalStateException) {
            // thrown by getOrCreate when the provider went away in between
            Log.e(TAG, "health connect not available", e)
            HealthResult.Failure(HealthError.ServiceUnavailable)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "invalid health connect request", e)
            HealthResult.Failure(HealthError.InvalidInput)
        } catch (e: Exception) {
            Log.e(TAG, "unexpected health connect failure", e)
            HealthResult.Failure(HealthError.Unknown(e.message))
        }

    private companion object {
        const val TAG = "HealthRepository"
        val SLEEP_LOOKBACK: Duration = Duration.ofHours(12)
    }
}
