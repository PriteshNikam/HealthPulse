package com.developersphere.healthpulse.presentation.dashboard

import com.developersphere.healthpulse.MainDispatcherRule
import com.developersphere.healthpulse.domain.model.DailySteps
import com.developersphere.healthpulse.domain.model.HealthConnectAvailability
import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.WorkoutType
import com.developersphere.healthpulse.domain.usecase.CheckHealthConnectAvailabilityUseCase
import com.developersphere.healthpulse.domain.usecase.GetWeeklySummaryUseCase
import com.developersphere.healthpulse.domain.usecase.LogWorkoutUseCase
import com.developersphere.healthpulse.fake.FakeHealthRepository
import com.developersphere.healthpulse.fake.MutableClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeHealthRepository()
    private val clock = MutableClock(Instant.parse("2025-03-14T10:00:00Z"))

    private fun createViewModel() = DashboardViewModel(
        checkHealthConnectAvailability = CheckHealthConnectAvailabilityUseCase(repository),
        getWeeklySummary = GetWeeklySummaryUseCase(repository, clock),
        logWorkout = LogWorkoutUseCase(repository, clock),
        clock = clock
    )

    private fun TestScope.collectEvents(viewModel: DashboardViewModel): List<DashboardEvent> {
        val events = mutableListOf<DashboardEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { events += it }
        }
        return events
    }

    @Test
    fun `shows unavailable when health connect is not supported`() {
        repository.availability = HealthConnectAvailability.NOT_SUPPORTED

        val viewModel = createViewModel()

        assertEquals(
            DashboardUiState.HealthConnectUnavailable(needsUpdate = false),
            viewModel.uiState.value
        )
        assertEquals(0, repository.healthDataCalls)
    }

    @Test
    fun `shows update needed when provider is outdated`() {
        repository.availability = HealthConnectAvailability.UPDATE_REQUIRED

        val viewModel = createViewModel()

        assertEquals(
            DashboardUiState.HealthConnectUnavailable(needsUpdate = true),
            viewModel.uiState.value
        )
    }

    @Test
    fun `asks for permissions before reading data`() {
        repository.permissionsGranted = false

        val viewModel = createViewModel()

        assertEquals(DashboardUiState.PermissionsRequired, viewModel.uiState.value)
        assertEquals(0, repository.healthDataCalls)
    }

    @Test
    fun `shows weekly summary when ready`() {
        repository.healthDataResult = HealthResult.Success(weekWithSteps(4_200))

        val viewModel = createViewModel()

        val state = viewModel.uiState.value as DashboardUiState.Success
        assertEquals(4_200L, state.summary.totalSteps)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `shows error when reading fails`() {
        repository.healthDataResult = HealthResult.Failure(HealthError.ServiceUnavailable)

        val viewModel = createViewModel()

        assertEquals(
            DashboardUiState.Error(HealthError.ServiceUnavailable),
            viewModel.uiState.value
        )
    }

    @Test
    fun `revoked permission while reading goes back to permission screen`() {
        repository.healthDataResult = HealthResult.Failure(HealthError.PermissionDenied)

        val viewModel = createViewModel()

        assertEquals(DashboardUiState.PermissionsRequired, viewModel.uiState.value)
    }

    @Test
    fun `loads data after permissions are granted`() {
        repository.permissionsGranted = false
        val viewModel = createViewModel()

        repository.permissionsGranted = true
        viewModel.onPermissionsResult(repository.requiredPermissions)

        assertTrue(viewModel.uiState.value is DashboardUiState.Success)
        assertEquals(1, repository.healthDataCalls)
    }

    @Test
    fun `partial grant keeps permission screen`() {
        repository.permissionsGranted = false
        val viewModel = createViewModel()

        viewModel.onPermissionsResult(setOf(FakeHealthRepository.READ_STEPS))

        assertEquals(DashboardUiState.PermissionsRequired, viewModel.uiState.value)
        assertEquals(0, repository.healthDataCalls)
    }

    @Test
    fun `resume skips reload while data is fresh`() {
        val viewModel = createViewModel()

        viewModel.onResume()
        assertEquals(1, repository.healthDataCalls)

        clock.advanceBy(Duration.ofMinutes(2))
        viewModel.onResume()
        assertEquals(2, repository.healthDataCalls)
    }

    @Test
    fun `resume rechecks permissions when they were missing`() {
        repository.permissionsGranted = false
        val viewModel = createViewModel()

        repository.permissionsGranted = true
        viewModel.onResume()

        assertTrue(viewModel.uiState.value is DashboardUiState.Success)
    }

    @Test
    fun `refresh always reloads`() {
        val viewModel = createViewModel()
        repository.healthDataResult = HealthResult.Success(weekWithSteps(9_000))

        viewModel.refresh()

        val state = viewModel.uiState.value as DashboardUiState.Success
        assertEquals(9_000L, state.summary.totalSteps)
        assertEquals(2, repository.healthDataCalls)
    }

    @Test
    fun `saving workout closes form, notifies and refreshes`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        viewModel.openWorkoutForm()
        viewModel.onWorkoutTypeChange(WorkoutType.HIKING)
        viewModel.onDurationChange("90")
        viewModel.onCaloriesChange("450")
        repository.healthDataResult = HealthResult.Success(weekWithSteps(12_000))
        viewModel.saveWorkout()

        assertNull(viewModel.workoutForm.value)
        assertEquals(listOf(DashboardEvent.WorkoutSaved), events)
        assertEquals(WorkoutType.HIKING, repository.loggedWorkouts.single().type)
        assertEquals(2, repository.healthDataCalls)
        val state = viewModel.uiState.value as DashboardUiState.Success
        assertEquals(12_000L, state.summary.totalSteps)
    }

    @Test
    fun `failed save keeps form open and reports error`() = runTest {
        repository.logWorkoutResult = HealthResult.Failure(HealthError.ServiceUnavailable)
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        viewModel.openWorkoutForm()
        viewModel.onDurationChange("30")
        viewModel.saveWorkout()

        val form = assertNotNullForm(viewModel)
        assertFalse(form.isSaving)
        assertEquals(
            listOf(DashboardEvent.WorkoutSaveFailed(HealthError.ServiceUnavailable)),
            events
        )
        assertEquals(1, repository.healthDataCalls)
    }

    @Test
    fun `invalid input shows field errors without saving`() {
        val viewModel = createViewModel()

        viewModel.openWorkoutForm()
        viewModel.onDurationChange("")
        viewModel.onCaloriesChange("99999")
        viewModel.saveWorkout()

        val form = assertNotNullForm(viewModel)
        assertTrue(form.isDurationError)
        assertTrue(form.isCaloriesError)
        assertTrue(repository.loggedWorkouts.isEmpty())
    }

    @Test
    fun `non digit input is filtered`() {
        val viewModel = createViewModel()

        viewModel.openWorkoutForm()
        viewModel.onDurationChange("4a5.")

        assertEquals("45", assertNotNullForm(viewModel).duration)
    }

    @Test
    fun `double tap on save inserts only once`() {
        val gate = CompletableDeferred<Unit>()
        repository.logWorkoutGate = gate
        val viewModel = createViewModel()

        viewModel.openWorkoutForm()
        viewModel.onDurationChange("20")
        viewModel.saveWorkout()
        viewModel.saveWorkout()
        assertTrue(assertNotNullForm(viewModel).isSaving)

        // can't dismiss mid save either
        viewModel.dismissWorkoutForm()
        assertNotNull(viewModel.workoutForm.value)

        gate.complete(Unit)

        assertEquals(1, repository.loggedWorkouts.size)
        assertNull(viewModel.workoutForm.value)
    }

    private fun assertNotNullForm(viewModel: DashboardViewModel): WorkoutFormState {
        val form = viewModel.workoutForm.value
        assertNotNull(form)
        return requireNotNull(form)
    }

    private fun weekWithSteps(steps: Long) = FakeHealthRepository.emptyWeek().copy(
        steps = listOf(DailySteps(LocalDate.of(2025, 3, 14), steps))
    )
}
