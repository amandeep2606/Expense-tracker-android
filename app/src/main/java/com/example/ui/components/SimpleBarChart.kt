package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.SlateMedium
import com.example.ui.theme.SmoothWhite
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.LavenderGlow

@Composable
fun SimpleBarChart(
    trend: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₹"
) {
    if (trend.isEmpty() || trend.all { it.second == 0.0 }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No metrics reported for recent months.",
                color = MutedSlate,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val maxVal = trend.maxOfOrNull { it.second } ?: 1.0
    val displayMax = if (maxVal == 0.0) 100.0 else maxVal

    // Scrollable track preventing squished bars
    val scrollState = rememberScrollState()

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(vertical = 12.dp)
        ) {
            val barWidthDp = 38.dp
            val spaceBetweenDp = 16.dp
            val canvasHeightDp = 200.dp

            val totalWidthDp = (barWidthDp + spaceBetweenDp) * trend.size + spaceBetweenDp

            Box(
                modifier = Modifier
                    .width(totalWidthDp)
                    .height(canvasHeightDp)
            ) {
                // Secondary grid theme lines
                val gridColor = SlateMedium
                val primaryColor = ElectricTeal
                val secondaryColor = EmeraldNeon

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val widthPx = size.width
                    val heightPx = size.height

                    val chartBottomY = heightPx - 32f // Reserve for label space
                    val chartTopY = 32f
                    val chartHeight = chartBottomY - chartTopY

                    // Draw horizontal rule grids
                    val steps = 3
                    for (i in 0..steps) {
                        val gridY = chartTopY + (chartHeight * i / steps)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, gridY),
                            end = Offset(widthPx, gridY),
                            strokeWidth = 2f
                        )
                        // Label representation grid lines
                        val gridAmt = displayMax * (steps - i) / steps
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint().apply {
                                color = MutedSlate.toArgb() // light muted slate
                                textSize = 24f // 8sp space
                                isAntiAlias = true
                            }
                            canvas.nativeCanvas.drawText(
                                String.format("%s%.0f", currencySymbol, gridAmt),
                                10f,
                                gridY - 8f,
                                paint
                            )
                        }
                    }

                    // Draw the Bars
                    var currentX = spaceBetweenDp.toPx()
                    val barWidthPx = barWidthDp.toPx()

                    trend.forEach { (label, value) ->
                        val ratio = if (displayMax > 0) (value / displayMax) else 0.0
                        val barHeightPx = (chartHeight * ratio).toFloat()
                        // Ensure a tiny flat bar when zero for empty state representation beauty
                        val visualBarHeight = if (barHeightPx > 0f) barHeightPx else 6f
                        val barTopY = chartBottomY - visualBarHeight

                        // Create neon green-blue gradient brush for financial growth aesthetics
                        val gradient = Brush.verticalGradient(
                            colors = listOf(secondaryColor, primaryColor),
                            startY = barTopY,
                            endY = chartBottomY
                        )

                        // Draw Bar
                        drawRoundRect(
                            brush = if (value > 0.0) gradient else Brush.verticalGradient(listOf(gridColor, gridColor)),
                            topLeft = Offset(currentX, barTopY),
                            size = Size(barWidthPx, visualBarHeight),
                            cornerRadius = CornerRadius(12f, 12f)
                        )

                        // Draw value overlay
                        if (value > 0.0) {
                            val amtText = String.format("%s%.0f", currencySymbol, value)
                            drawIntoCanvas { canvas ->
                                val paint = android.graphics.Paint().apply {
                                    color = SmoothWhite.toArgb() // crisp reading text color
                                    textSize = 22f
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                                    isAntiAlias = true
                                }
                                canvas.nativeCanvas.drawText(
                                    amtText,
                                    currentX + (barWidthPx / 2f),
                                    barTopY - 10f,
                                    paint
                                )
                            }
                        }

                        // Draw month text label directly beneath the card axis
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint().apply {
                                color = LavenderGlow.toArgb() // beautiful soft text helper
                                textSize = 22f
                                textAlign = android.graphics.Paint.Align.CENTER
                                isAntiAlias = true
                            }
                            canvas.nativeCanvas.drawText(
                                label,
                                currentX + (barWidthPx / 2f),
                                chartBottomY + 28f,
                                paint
                            )
                        }

                        currentX += barWidthPx + spaceBetweenDp.toPx()
                    }
                }
            }
        }
    }
}
