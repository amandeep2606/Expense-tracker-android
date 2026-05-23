package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpenseCategory
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.SlateDark
import com.example.ui.theme.SlateMedium
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.SmoothWhite
import com.example.ui.theme.MutedSlate

@Composable
fun AnimatedPieChart(
    shares: List<Pair<ExpenseCategory, Double>>,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₹"
) {
    val total = shares.sumOf { it.second }
    
    // Smooth transition entry animation
    val animateFraction = remember { Animatable(0f) }
    LaunchedEffect(shares) {
        animateFraction.snapTo(0f)
        animateFraction.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (total == 0.0) {
            // Empty State with Neon-edged Glass Circle
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = SlateMedium,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx())
                    )
                }
                Text(
                    text = "Empty",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "No recorded expenses",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Add transactions to populate the analytics insights.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            }
        } else {
            // Custom-drawn Neon Donut with Smooth Sweep Animation
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val chartSize = size.minDimension
                    val strokeWidth = 14.dp.toPx()
                    val radius = (chartSize - strokeWidth) / 2f
                    var startAngle = -90f

                    // Draw Background dim track
                    drawCircle(
                        color = SlateMedium,
                        radius = radius,
                        style = Stroke(width = strokeWidth)
                    )

                    shares.forEach { (category, amount) ->
                        val targetSweep = ((amount / total) * 360f).toFloat()
                        // Apply animation transition factor
                        val sweepAngle = targetSweep * animateFraction.value
                        val color = try {
                            Color(android.graphics.Color.parseColor(category.colorHex))
                        } catch (e: Exception) {
                            Color.Gray
                        }

                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            size = Size(chartSize - strokeWidth, chartSize - strokeWidth),
                            style = Stroke(width = strokeWidth),
                            topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2f, strokeWidth / 2f)
                        )
                        startAngle += targetSweep
                    }
                }

                // Inner core statistics
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "100%",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Allocated",
                        fontSize = 9.sp,
                        color = LavenderGlow,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Premium glass-morphic list legends
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = 185.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                shares.take(4).forEach { (category, amount) ->
                    val percent = (amount / total) * 100
                    val color = try {
                        Color(android.graphics.Color.parseColor(category.colorHex))
                    } catch (e: Exception) {
                        Color.Gray
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateMedium, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SmoothWhite,
                                maxLines = 1
                            )
                            Text(
                                text = "${currencySymbol}${String.format("%.2f", amount)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MutedSlate
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(color.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = String.format("%.1f%%", percent),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = color
                            )
                        }
                    }
                }
                
                if (shares.size > 4) {
                    val remainingSum = shares.drop(4).sumOf { it.second }
                    val percent = (remainingSum / total) * 100
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateMedium, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.Gray, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Others",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SmoothWhite
                            )
                            Text(
                                text = "${currencySymbol}${String.format("%.2f", remainingSum)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MutedSlate
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = String.format("%.1f%%", percent),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.LightGray
                            )
                        }
                    }
                }
            }
        }
    }
}
