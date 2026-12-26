package com.developersphere.healthpulse.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.developersphere.healthpulse.R
import com.developersphere.healthpulse.domain.model.WeeklySummary
import com.developersphere.healthpulse.presentation.common.formatCount
import com.developersphere.healthpulse.presentation.common.hoursPart
import com.developersphere.healthpulse.presentation.common.minutesPart
import com.developersphere.healthpulse.presentation.common.toHoursFloat
import com.developersphere.healthpulse.presentation.dashboard.chart.WeeklyBarChart
import com.developersphere.healthpulse.presentation.dashboard.chart.WeeklyLineChart
import com.developersphere.healthpulse.presentation.dashboard.components.ChartCard
import com.developersphere.healthpulse.presentation.dashboard.components.StatusMessage
import com.developersphere.healthpulse.presentation.dashboard.components.SummaryCard
import com.developersphere.healthpulse.presentation.dashboard.components.WorkoutRow
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyDashboardContent(
    summary: WeeklySummary,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
    ) {
        if (summary.isEmpty) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    StatusMessage(
                        icon = Icons.Filled.DateRange,
                        title = stringResource(R.string.empty_title),
                        message = stringResource(R.string.empty_message)
                    )
                }
            }
        } else {
            WeeklyDashboardList(summary = summary)
        }
    }
}

@Composable
private fun WeeklyDashboardList(summary: WeeklySummary) {
    val stepGoal = integerResource(R.integer.daily_step_goal)
    val sleepGoal = integerResource(R.integer.sleep_goal_hours)
    val spacingLarge = dimensionResource(R.dimen.spacing_large)
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)

    val dayLabels = remember(summary.steps) {
        summary.steps.map { it.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    }
    val stepValues = remember(summary.steps) { summary.steps.map { it.count.toFloat() } }
    val calorieValues = remember(summary.calories) { summary.calories.map { it.kilocalories.toFloat() } }
    val sleepValues = remember(summary.sleep) { summary.sleep.map { it.duration.toHoursFloat() } }

    val stepsDescription = chartDescription(
        dayLabels,
        summary.steps.map { stringResource(R.string.steps_value, formatCount(it.count)) }
    )
    val caloriesDescription = chartDescription(
        dayLabels,
        summary.calories.map {
            stringResource(R.string.calories_value, formatCount(it.kilocalories.toLong()))
        }
    )
    val sleepDescription = chartDescription(
        dayLabels,
        summary.sleep.map {
            stringResource(R.string.sleep_duration, it.duration.hoursPart(), it.duration.minutesPart())
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacingLarge,
            end = spacingLarge,
            top = spacingMedium,
            bottom = dimensionResource(R.dimen.list_bottom_padding)
        ),
        verticalArrangement = Arrangement.spacedBy(spacingLarge)
    ) {
        item(key = "summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacingMedium)
            ) {
                SummaryCard(
                    title = stringResource(R.string.summary_steps),
                    value = formatCount(summary.totalSteps),
                    caption = stringResource(R.string.summary_steps_avg, formatCount(summary.averageSteps)),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = stringResource(R.string.summary_sleep),
                    value = stringResource(
                        R.string.sleep_duration,
                        summary.averageSleep.hoursPart(),
                        summary.averageSleep.minutesPart()
                    ),
                    caption = stringResource(R.string.summary_sleep_caption),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "summary_secondary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacingMedium)
            ) {
                SummaryCard(
                    title = stringResource(R.string.summary_calories),
                    value = formatCount(summary.totalCalories.toLong()),
                    caption = stringResource(R.string.summary_calories_caption),
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = stringResource(R.string.summary_workouts),
                    value = formatCount(summary.workouts.size),
                    caption = pluralStringResource(
                        R.plurals.summary_workouts_caption,
                        summary.workouts.size
                    ),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "steps_chart") {
            ChartCard(
                title = stringResource(R.string.chart_steps_title),
                subtitle = stringResource(R.string.chart_steps_subtitle, formatCount(stepGoal))
            ) {
                WeeklyBarChart(
                    values = stepValues,
                    labels = dayLabels,
                    barColor = MaterialTheme.colorScheme.primary,
                    goal = stepGoal.toFloat(),
                    chartDescription = stepsDescription
                )
            }
        }

        item(key = "calories_chart") {
            ChartCard(
                title = stringResource(R.string.chart_calories_title),
                subtitle = stringResource(R.string.chart_calories_subtitle)
            ) {
                WeeklyLineChart(
                    values = calorieValues,
                    labels = dayLabels,
                    lineColor = MaterialTheme.colorScheme.tertiary,
                    chartDescription = caloriesDescription
                )
            }
        }

        item(key = "sleep_chart") {
            ChartCard(
                title = stringResource(R.string.chart_sleep_title),
                subtitle = stringResource(R.string.chart_sleep_subtitle, sleepGoal)
            ) {
                WeeklyBarChart(
                    values = sleepValues,
                    labels = dayLabels,
                    barColor = MaterialTheme.colorScheme.secondary,
                    goal = sleepGoal.toFloat(),
                    chartDescription = sleepDescription
                )
            }
        }

        item(key = "workouts_header") {
            Text(
                text = stringResource(R.string.workouts_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
        }

        if (summary.workouts.isEmpty()) {
            item(key = "workouts_empty") {
                Text(
                    text = stringResource(R.string.workouts_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(items = summary.workouts, key = { it.id }) { workout ->
                WorkoutRow(workout = workout)
            }
        }
    }
}

@Composable
private fun chartDescription(labels: List<String>, values: List<String>): String {
    val entries = labels.zip(values) { day, value ->
        stringResource(R.string.chart_entry, day, value)
    }
    return entries.joinToString(separator = ", ")
}
