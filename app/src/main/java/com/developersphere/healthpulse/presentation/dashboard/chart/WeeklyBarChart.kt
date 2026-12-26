package com.developersphere.healthpulse.presentation.dashboard.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.developersphere.healthpulse.R

private const val BAR_WIDTH_FRACTION = 0.55f

@Composable
fun WeeklyBarChart(
    values: List<Float>,
    labels: List<String>,
    barColor: Color,
    chartDescription: String,
    modifier: Modifier = Modifier,
    goal: Float? = null,
    goalColor: Color = MaterialTheme.colorScheme.outline
) {
    if (values.isEmpty()) return

    val animationMillis = integerResource(R.integer.chart_animation_millis)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(animationMillis, easing = FastOutSlowInEasing))
    }

    val maxValue = remember(values, goal) { chartMaxValue(values, goal) }
    val chartHeight = dimensionResource(R.dimen.chart_height)
    val cornerRadius = dimensionResource(R.dimen.chart_bar_corner)
    val goalStroke = dimensionResource(R.dimen.chart_goal_stroke)
    val goalDash = dimensionResource(R.dimen.chart_goal_dash)

    Column(modifier = modifier.clearAndSetSemantics { contentDescription = chartDescription }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val barWidth = size.width / values.size * BAR_WIDTH_FRACTION
            val corner = CornerRadius(cornerRadius.toPx())

            values.forEachIndexed { index, value ->
                val barHeight = scaledHeight(value, maxValue, size.height) * progress.value
                if (barHeight <= 0f) return@forEachIndexed
                val left = xForIndex(index, values.size, size.width) - barWidth / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner
                )
            }

            goal?.let {
                val y = yForValue(it, maxValue, size.height)
                val dash = goalDash.toPx()
                drawLine(
                    color = goalColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = goalStroke.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
                )
            }
        }
        ChartDayLabels(labels = labels)
    }
}
