package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CountdownBreakdown
import com.example.ui.theme.isChronosLightTheme
import com.example.ui.theme.readableOnSurface

@Composable
fun CountdownDigitBlock(
    value: Long,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    isCompactLarge: Boolean = false
) {
    val shape = RoundedCornerShape(
        when {
            isLarge && !isCompactLarge -> 16.dp
            isLarge -> 14.dp
            else -> 12.dp
        }
    )
    val formattedValue = if (value < 10 && value >= 0) "0$value" else value.toString()

    val isLight = isChronosLightTheme
    val displayAccent = accentColor.readableOnSurface()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .widthIn(
                    min = when {
                        isLarge && !isCompactLarge -> 68.dp
                        isLarge -> 56.dp
                        else -> 44.dp
                    }
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isLight) {
                            listOf(
                                displayAccent.copy(alpha = 0.14f),
                                displayAccent.copy(alpha = 0.07f)
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = 0.18f),
                                accentColor.copy(alpha = 0.06f)
                            )
                        }
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = if (isLight) {
                            listOf(
                                displayAccent.copy(alpha = 0.50f),
                                displayAccent.copy(alpha = 0.28f)
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = 0.45f),
                                accentColor.copy(alpha = 0.15f)
                            )
                        }
                    ),
                    shape = shape
                )
                .padding(
                    horizontal = when {
                        isLarge && !isCompactLarge -> 12.dp
                        isLarge -> 8.dp
                        else -> 6.dp
                    },
                    vertical = when {
                        isLarge && !isCompactLarge -> 14.dp
                        isLarge -> 9.dp
                        else -> 8.dp
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = formattedValue,
                transitionSpec = {
                    slideInVertically { height -> height } togetherWith
                            slideOutVertically { height -> -height }
                },
                label = "digit_anim"
            ) { targetText ->
                Text(
                    text = targetText,
                    style = when {
                        isLarge && !isCompactLarge -> MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        isLarge -> MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.6.sp
                        )
                        else -> MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    color = displayAccent,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }

        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = when {
                    isLarge && !isCompactLarge -> 11.sp
                    isLarge -> 10.sp
                    else -> 9.sp
                },
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun FullCountdownGrid(
    breakdown: CountdownBreakdown,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    isCompactLarge: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(
            when {
                isLarge && !isCompactLarge -> 12.dp
                else -> 8.dp
            }
        )
    ) {
        // Row 1: Years, Months, Days
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountdownDigitBlock(
                value = breakdown.years,
                label = "Years",
                accentColor = accentColor,
                isLarge = isLarge,
                isCompactLarge = isCompactLarge,
                modifier = Modifier.weight(1f)
            )
            CountdownDigitBlock(
                value = breakdown.months,
                label = "Months",
                accentColor = accentColor,
                isLarge = isLarge,
                isCompactLarge = isCompactLarge,
                modifier = Modifier.weight(1f)
            )
            CountdownDigitBlock(
                value = breakdown.days,
                label = "Days",
                accentColor = accentColor,
                isLarge = isLarge,
                isCompactLarge = isCompactLarge,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Hours, Minutes, Seconds
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountdownDigitBlock(
                value = breakdown.hours,
                label = "Hours",
                accentColor = accentColor,
                isLarge = isLarge,
                isCompactLarge = isCompactLarge,
                modifier = Modifier.weight(1f)
            )
            CountdownDigitBlock(
                value = breakdown.minutes,
                label = "Mins",
                accentColor = accentColor,
                isLarge = isLarge,
                isCompactLarge = isCompactLarge,
                modifier = Modifier.weight(1f)
            )
            CountdownDigitBlock(
                value = breakdown.seconds,
                label = "Secs",
                accentColor = accentColor,
                isLarge = isLarge,
                isCompactLarge = isCompactLarge,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Displays years, months, days, hours, mins, and secs all on the same single line for event cards.
 * Adapts spacing, digit size, and label brevity automatically for narrow 2-column landscape cards.
 */
@Composable
fun SingleLineCountdownRow(
    breakdown: CountdownBreakdown,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isNarrow = maxWidth < 290.dp
        val units = if (isNarrow) {
            listOf(
                Pair(breakdown.years, "Yrs"),
                Pair(breakdown.months, "Mos"),
                Pair(breakdown.days, "Days"),
                Pair(breakdown.hours, "Hrs"),
                Pair(breakdown.minutes, "Min"),
                Pair(breakdown.seconds, "Sec")
            )
        } else {
            listOf(
                Pair(breakdown.years, "Years"),
                Pair(breakdown.months, "Months"),
                Pair(breakdown.days, "Days"),
                Pair(breakdown.hours, "Hours"),
                Pair(breakdown.minutes, "Mins"),
                Pair(breakdown.seconds, "Secs")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 3.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            units.forEach { (value, label) ->
                SingleLineDigitBlock(
                    value = value,
                    label = label,
                    accentColor = accentColor,
                    isNarrow = isNarrow,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun SingleLineDigitBlock(
    value: Long,
    label: String,
    accentColor: Color,
    isNarrow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(if (isNarrow) 8.dp else 10.dp)
    val formattedValue = if (value < 10 && value >= 0) "0$value" else value.toString()

    val isLight = isChronosLightTheme
    val displayAccent = accentColor.readableOnSurface()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isLight) {
                            listOf(
                                displayAccent.copy(alpha = 0.14f),
                                displayAccent.copy(alpha = 0.07f)
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = 0.18f),
                                accentColor.copy(alpha = 0.06f)
                            )
                        }
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = if (isLight) {
                            listOf(
                                displayAccent.copy(alpha = 0.50f),
                                displayAccent.copy(alpha = 0.28f)
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = 0.45f),
                                accentColor.copy(alpha = 0.15f)
                            )
                        }
                    ),
                    shape = shape
                )
                .padding(vertical = if (isNarrow) 6.dp else 7.dp, horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = formattedValue,
                transitionSpec = {
                    slideInVertically { height -> height } togetherWith
                            slideOutVertically { height -> -height }
                },
                label = "single_line_digit_anim"
            ) { targetText ->
                Text(
                    text = targetText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (isNarrow) 14.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = displayAccent,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
            }
        }

        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (isNarrow) 8.sp else 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isNarrow) 0.1.sp else 0.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 4.dp),
            textAlign = TextAlign.Center
        )
    }
}
