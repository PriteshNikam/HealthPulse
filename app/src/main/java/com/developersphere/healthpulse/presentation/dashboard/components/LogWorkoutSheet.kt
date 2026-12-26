package com.developersphere.healthpulse.presentation.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.developersphere.healthpulse.R
import com.developersphere.healthpulse.domain.model.WorkoutType
import com.developersphere.healthpulse.domain.usecase.LogWorkoutUseCase
import com.developersphere.healthpulse.presentation.common.labelRes
import com.developersphere.healthpulse.presentation.dashboard.WorkoutFormState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogWorkoutSheet(
    form: WorkoutFormState,
    onTypeChange: (WorkoutType) -> Unit,
    onDurationChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val isSaving by rememberUpdatedState(form.isSaving)
    // block swipe to dismiss while the insert is running
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !isSaving }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimensionResource(R.dimen.spacing_xlarge))
                .padding(bottom = dimensionResource(R.dimen.spacing_xlarge))
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large))
        ) {
            Text(
                text = stringResource(R.string.log_workout_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )

            WorkoutTypeDropdown(
                selected = form.type,
                enabled = !form.isSaving,
                onSelect = onTypeChange
            )

            OutlinedTextField(
                value = form.duration,
                onValueChange = onDurationChange,
                label = { Text(stringResource(R.string.log_workout_duration)) },
                suffix = { Text(stringResource(R.string.unit_minutes)) },
                isError = form.isDurationError,
                supportingText = if (form.isDurationError) {
                    {
                        Text(
                            stringResource(
                                R.string.log_workout_duration_error,
                                LogWorkoutUseCase.MAX_DURATION_MINUTES
                            )
                        )
                    }
                } else {
                    null
                },
                enabled = !form.isSaving,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = form.calories,
                onValueChange = onCaloriesChange,
                label = { Text(stringResource(R.string.log_workout_calories)) },
                suffix = { Text(stringResource(R.string.unit_kcal)) },
                isError = form.isCaloriesError,
                supportingText = {
                    Text(
                        if (form.isCaloriesError) {
                            stringResource(
                                R.string.log_workout_calories_error,
                                LogWorkoutUseCase.MAX_KILOCALORIES.toInt()
                            )
                        } else {
                            stringResource(R.string.log_workout_calories_hint)
                        }
                    )
                },
                enabled = !form.isSaving,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = onSave,
                enabled = !form.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (form.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(dimensionResource(R.dimen.button_progress_size)),
                            strokeWidth = dimensionResource(R.dimen.button_progress_stroke)
                        )
                    } else {
                        Text(stringResource(R.string.log_workout_save))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutTypeDropdown(
    selected: WorkoutType,
    enabled: Boolean,
    onSelect: (WorkoutType) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val types = remember { WorkoutType.entries }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = stringResource(selected.labelRes()),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(stringResource(R.string.log_workout_type)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled)
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            types.forEach { type ->
                DropdownMenuItem(
                    text = { Text(stringResource(type.labelRes())) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
