package com.developersphere.healthpulse.presentation.dashboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developersphere.healthpulse.R
import com.developersphere.healthpulse.presentation.common.messageRes
import com.developersphere.healthpulse.presentation.dashboard.components.LogWorkoutSheet
import com.developersphere.healthpulse.presentation.dashboard.components.StatusMessage

private const val TAG = "DashboardScreen"
private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
private const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val PLAY_STORE_URI =
    "market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
private const val PLAY_STORE_WEB_URI =
    "https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE"

@Composable
fun DashboardRoute(
    onPrivacyPolicyClick: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val workoutForm by viewModel.workoutForm.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onPermissionsResult(granted)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
    }

    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            val message = when (event) {
                DashboardEvent.WorkoutSaved -> context.getString(R.string.log_workout_success)
                is DashboardEvent.WorkoutSaveFailed -> context.getString(
                    R.string.log_workout_failed,
                    context.getString(event.error.messageRes())
                )
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    DashboardScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::refresh,
        onRequestPermissions = { permissionLauncher.launch(viewModel.permissions) },
        onOpenHealthConnect = { context.openHealthConnectSettings() },
        onInstallHealthConnect = { context.openHealthConnectInPlayStore() },
        onLogWorkoutClick = viewModel::openWorkoutForm,
        onPrivacyPolicyClick = onPrivacyPolicyClick
    )

    workoutForm?.let { form ->
        LogWorkoutSheet(
            form = form,
            onTypeChange = viewModel::onWorkoutTypeChange,
            onDurationChange = viewModel::onDurationChange,
            onCaloriesChange = viewModel::onCaloriesChange,
            onSave = viewModel::saveWorkout,
            onDismiss = viewModel::dismissWorkoutForm
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onLogWorkoutClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit
) {
    val isReady = uiState is DashboardUiState.Success

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dashboard_title)) },
                actions = {
                    if (isReady) {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh)
                            )
                        }
                    }
                    IconButton(onClick = onPrivacyPolicyClick) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.privacy_policy_title)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (isReady) {
                ExtendedFloatingActionButton(
                    onClick = onLogWorkoutClick,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.log_workout_title)) }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            DashboardUiState.Loading -> Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is DashboardUiState.HealthConnectUnavailable -> CenteredScrollable(contentModifier) {
                if (uiState.needsUpdate) {
                    StatusMessage(
                        icon = Icons.Filled.Warning,
                        title = stringResource(R.string.hc_update_title),
                        message = stringResource(R.string.hc_update_message),
                        actionLabel = stringResource(R.string.hc_update_action),
                        onAction = onInstallHealthConnect,
                        secondaryActionLabel = stringResource(R.string.action_try_again),
                        onSecondaryAction = onRefresh
                    )
                } else {
                    StatusMessage(
                        icon = Icons.Filled.Warning,
                        title = stringResource(R.string.hc_unsupported_title),
                        message = stringResource(R.string.hc_unsupported_message)
                    )
                }
            }

            DashboardUiState.PermissionsRequired -> CenteredScrollable(contentModifier) {
                StatusMessage(
                    icon = Icons.Filled.Lock,
                    title = stringResource(R.string.permissions_title),
                    message = stringResource(R.string.permissions_message),
                    actionLabel = stringResource(R.string.permissions_action),
                    onAction = onRequestPermissions,
                    secondaryActionLabel = stringResource(R.string.permissions_open_settings),
                    onSecondaryAction = onOpenHealthConnect
                )
            }

            is DashboardUiState.Error -> CenteredScrollable(contentModifier) {
                StatusMessage(
                    icon = Icons.Filled.Warning,
                    title = stringResource(R.string.error_title),
                    message = stringResource(uiState.error.messageRes()),
                    actionLabel = stringResource(R.string.action_try_again),
                    onAction = onRefresh
                )
            }

            is DashboardUiState.Success -> WeeklyDashboardContent(
                summary = uiState.summary,
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = contentModifier
            )
        }
    }
}

// scrollable so status messages still fit in landscape and with large fonts
@Composable
private fun CenteredScrollable(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun Context.openHealthConnectSettings() {
    try {
        startActivity(HealthConnectClient.getHealthConnectManageDataIntent(this))
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "health connect settings not found", e)
    }
}

private fun Context.openHealthConnectInPlayStore() {
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URI)).apply {
        setPackage(PLAY_STORE_PACKAGE)
        putExtra("overlay", true)
        putExtra("callerId", packageName)
    }
    try {
        startActivity(marketIntent)
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "play store not available, falling back to browser", e)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_WEB_URI)))
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "no app can open play store link", e)
        }
    }
}

