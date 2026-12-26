package com.developersphere.healthpulse.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developersphere.healthpulse.domain.model.HealthConnectStatus
import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.HealthResult
import com.developersphere.healthpulse.domain.model.WorkoutType
import com.developersphere.healthpulse.domain.usecase.CheckHealthConnectAvailabilityUseCase
import com.developersphere.healthpulse.domain.usecase.GetWeeklySummaryUseCase
import com.developersphere.healthpulse.domain.usecase.LogWorkoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val checkHealthConnectAvailability: CheckHealthConnectAvailabilityUseCase,
    private val getWeeklySummary: GetWeeklySummaryUseCase,
    private val logWorkout: LogWorkoutUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _workoutForm = MutableStateFlow<WorkoutFormState?>(null)
    val workoutForm: StateFlow<WorkoutFormState?> = _workoutForm.asStateFlow()

    private val _events = Channel<DashboardEvent>(Channel.BUFFERED)
    val events: Flow<DashboardEvent> = _events.receiveAsFlow()

    val permissions: Set<String>
        get() = checkHealthConnectAvailability.requiredPermissions

    private var loadJob: Job? = null
    private var lastLoadedAt: Long? = null

    init {
        load()
    }

    // resume fires after rotation and after the permission dialog too, skip if data is still fresh
    fun onResume() {
        val loadedAt = lastLoadedAt
        if (loadedAt != null && clock.millis() - loadedAt < STALE_AFTER_MILLIS) return
        load()
    }

    fun refresh() = load(force = true)

    fun onPermissionsResult(granted: Set<String>) {
        if (granted.containsAll(permissions)) {
            load(force = true)
        } else {
            _uiState.value = DashboardUiState.PermissionsRequired
        }
    }

    private fun load(force: Boolean = false) {
        if (loadJob?.isActive == true) {
            if (!force) return
            loadJob?.cancel()
        }

        _uiState.update { current ->
            if (current is DashboardUiState.Success) {
                current.copy(isRefreshing = true)
            } else {
                DashboardUiState.Loading
            }
        }

        loadJob = viewModelScope.launch {
            _uiState.value = when (checkHealthConnectAvailability()) {
                HealthConnectStatus.NOT_SUPPORTED ->
                    DashboardUiState.HealthConnectUnavailable(needsUpdate = false)

                HealthConnectStatus.UPDATE_REQUIRED ->
                    DashboardUiState.HealthConnectUnavailable(needsUpdate = true)

                HealthConnectStatus.PERMISSIONS_REQUIRED -> DashboardUiState.PermissionsRequired
                HealthConnectStatus.READY -> loadSummary()
            }
        }
    }

    private suspend fun loadSummary(): DashboardUiState =
        when (val result = getWeeklySummary()) {
            is HealthResult.Success -> {
                lastLoadedAt = clock.millis()
                DashboardUiState.Success(result.data)
            }

            is HealthResult.Failure -> {
                lastLoadedAt = null
                if (result.error == HealthError.PermissionDenied) {
                    DashboardUiState.PermissionsRequired
                } else {
                    DashboardUiState.Error(result.error)
                }
            }
        }

    fun openWorkoutForm() {
        if (_workoutForm.value == null) {
            _workoutForm.value = WorkoutFormState()
        }
    }

    fun dismissWorkoutForm() {
        if (_workoutForm.value?.isSaving == true) return
        _workoutForm.value = null
    }

    fun onWorkoutTypeChange(type: WorkoutType) {
        _workoutForm.update { it?.copy(type = type) }
    }

    fun onDurationChange(value: String) {
        val digits = value.filter(Char::isDigit).take(MAX_DURATION_DIGITS)
        _workoutForm.update { it?.copy(duration = digits, isDurationError = false) }
    }

    fun onCaloriesChange(value: String) {
        val digits = value.filter(Char::isDigit).take(MAX_CALORIES_DIGITS)
        _workoutForm.update { it?.copy(calories = digits, isCaloriesError = false) }
    }

    fun saveWorkout() {
        val form = _workoutForm.value ?: return
        if (form.isSaving) return

        val minutes = form.duration.toIntOrNull()
        val kilocalories = form.calories.ifBlank { "0" }.toDoubleOrNull()
        val isDurationValid = minutes != null && LogWorkoutUseCase.isValidDuration(minutes)
        val isCaloriesValid = kilocalories != null && LogWorkoutUseCase.isValidCalories(kilocalories)

        if (minutes == null || kilocalories == null || !isDurationValid || !isCaloriesValid) {
            _workoutForm.value = form.copy(
                isDurationError = !isDurationValid,
                isCaloriesError = !isCaloriesValid
            )
            return
        }

        _workoutForm.value = form.copy(isSaving = true)
        viewModelScope.launch {
            when (val result = logWorkout(form.type, minutes, kilocalories)) {
                is HealthResult.Success -> {
                    _workoutForm.value = null
                    _events.send(DashboardEvent.WorkoutSaved)
                    load(force = true)
                }

                is HealthResult.Failure -> {
                    _workoutForm.update { it?.copy(isSaving = false) }
                    _events.send(DashboardEvent.WorkoutSaveFailed(result.error))
                }
            }
        }
    }

    private companion object {
        const val STALE_AFTER_MILLIS = 60_000L
        const val MAX_DURATION_DIGITS = 4
        const val MAX_CALORIES_DIGITS = 5
    }
}
