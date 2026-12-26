package com.developersphere.healthpulse.presentation.dashboard

import com.developersphere.healthpulse.domain.model.HealthError
import com.developersphere.healthpulse.domain.model.WeeklySummary
import com.developersphere.healthpulse.domain.model.WorkoutType

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data class HealthConnectUnavailable(val needsUpdate: Boolean) : DashboardUiState

    data object PermissionsRequired : DashboardUiState

    data class Success(
        val summary: WeeklySummary,
        val isRefreshing: Boolean = false
    ) : DashboardUiState

    data class Error(val error: HealthError) : DashboardUiState
}

data class WorkoutFormState(
    val type: WorkoutType = WorkoutType.RUNNING,
    val duration: String = "",
    val calories: String = "",
    val isSaving: Boolean = false,
    val isDurationError: Boolean = false,
    val isCaloriesError: Boolean = false
)

sealed interface DashboardEvent {
    data object WorkoutSaved : DashboardEvent
    data class WorkoutSaveFailed(val error: HealthError) : DashboardEvent
}
