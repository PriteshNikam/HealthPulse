package com.developersphere.healthpulse.presentation.dashboard.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.developersphere.healthpulse.R

private const val AREA_ALPHA = 0.3f

@Composable
fun WeeklyLineChart(
    values: List<Float>,
    labels: List<String>,
    lineColor: Color,
    chartDescription: String,
    modifier: Modifier = Modifier
) {
    if (values.isEmpty()) return

    val animationMillis = integerResource(R.integer.chart_animation_millis)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(animationMillis, easing = LinearOutSlowInEasing))
    }

    val maxValue = remember(values) { chartMaxValue(values) }
    val chartHeight = dimensionResource(R.dimen.chart_height)
    val lineStroke = dimensionResource(R.dimen.chart_line_stroke)
    val pointRadius = dimensionResource(R.dimen.chart_point_radius)

    Column(modifier = modifier.clearAndSetSemantics { contentDescription = chartDescription }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .padding(vertical = pointRadius)
        ) {
            val points = values.mapIndexed { index, value ->
                Offset(
                    x = xForIndex(index, values.size, size.width),
                    y = yForValue(value, maxValue, size.height)
                )
            }

            val line = Path().apply {
                points.forEachIndexed { index, point ->
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }

            // reveal left to right instead of morphing the path
            clipRect(right = size.width * progress.value) {
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = AREA_ALPHA), Color.Transparent)
                    )
                )
                drawPath(
                    path = line,
                    color = lineColor,
                    style = Stroke(
                        width = lineStroke.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                points.forEach { point ->
                    drawCircle(color = lineColor, radius = pointRadius.toPx(), center = point)
                }
            }
        }
        ChartDayLabels(labels = labels)
    }
}
