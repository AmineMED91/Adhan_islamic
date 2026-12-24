package com.adhanislamic.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.qibla.Compass
import com.adhanislamic.app.qibla.CompassReading
import com.adhanislamic.core.Qibla
import kotlin.math.abs
import kotlin.math.roundToInt

/** Écart toléré : la boussole d'un téléphone n'est pas plus précise que cela. */
private const val ALIGNED_WITHIN = 4.0

@Composable
fun QiblaScreen(settings: Settings) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val compass = remember { Compass(context) }
    var reading by remember { mutableStateOf<CompassReading?>(null) }
    if (compass.available) {
        LaunchedEffect(settings.place, lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                compass.readings(settings.place, view.display.rotation).collect { reading = it }
            }
        }
    }
    QiblaContent(settings, reading, compass.available)
}

@Composable
fun QiblaContent(settings: Settings, reading: CompassReading?, hasCompass: Boolean) {
    val bearing = remember(settings.place) { Qibla.bearing(settings.place) }
    val turn = reading?.let { Qibla.turn(it.heading, bearing) }
    val aligned = turn != null && abs(turn) <= ALIGNED_WITHIN
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(aligned) {
        if (aligned) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    ScreenColumn {
        Text(stringResource(R.string.qibla_title), style = MaterialTheme.typography.headlineSmall)
        Help(stringResource(R.string.qibla_place, settings.placeName()))
        Dial(
            // Sans boussole, le cadran reste fixe, le nord en haut.
            heading = reading?.heading ?: 0.0,
            bearing = bearing,
            aligned = aligned,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(8.dp),
        )
        val instruction = when {
            turn == null -> stringResource(R.string.qibla_angle, bearing.roundToInt().toString())
            aligned -> stringResource(R.string.qibla_aligned)
            turn < 0 -> stringResource(R.string.qibla_left, abs(turn).roundToInt().toString())
            else -> stringResource(R.string.qibla_right, turn.roundToInt().toString())
        }
        Text(
            instruction,
            Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        if (turn != null) {
            Text(
                stringResource(R.string.qibla_angle, bearing.roundToInt().toString()),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        when {
            !hasCompass -> Notice(stringResource(R.string.qibla_no_sensor))
            reading?.reliable == false -> Notice(stringResource(R.string.qibla_calibrate))
        }
        if (hasCompass) Help(stringResource(R.string.qibla_flat))
    }
}

@Composable
private fun Dial(heading: Double, bearing: Double, aligned: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val needle = if (aligned) colors.primary else colors.onSurface
    val north = rememberTextMeasurer().measure(
        stringResource(R.string.qibla_north),
        MaterialTheme.typography.titleMedium.copy(color = colors.onSurfaceVariant),
    )
    Canvas(modifier) {
        val radius = size.minDimension / 2
        drawCircle(if (aligned) colors.primaryContainer else colors.surfaceContainer, radius)
        drawCircle(colors.outlineVariant, radius - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
        rotate(-heading.toFloat()) {
            for (angle in 0 until 360 step 15) {
                // La lettre du nord prend la place de sa graduation.
                if (angle == 0) continue
                rotate(angle.toFloat()) {
                    val length = if (angle % 90 == 0) 14.dp.toPx() else 7.dp.toPx()
                    val top = center.y - radius + 10.dp.toPx()
                    drawLine(colors.outline, Offset(center.x, top), Offset(center.x, top + length), 2.dp.toPx())
                }
            }
            drawText(north, topLeft = Offset(center.x - north.size.width / 2, center.y - radius + 8.dp.toPx()))
            rotate(bearing.toFloat()) {
                val kaaba = 34.dp.toPx()
                val kaabaTop = center.y - radius + 34.dp.toPx()
                drawLine(
                    needle,
                    center,
                    Offset(center.x, kaabaTop + kaaba + 18.dp.toPx()),
                    6.dp.toPx(),
                    StrokeCap.Round,
                )
                val tip = kaabaTop + kaaba + 6.dp.toPx()
                drawPath(
                    Path().apply {
                        moveTo(center.x, tip)
                        lineTo(center.x - 11.dp.toPx(), tip + 18.dp.toPx())
                        lineTo(center.x + 11.dp.toPx(), tip + 18.dp.toPx())
                        close()
                    },
                    needle,
                )
                val left = center.x - kaaba / 2
                drawRoundRect(KaabaBlack, Offset(left, kaabaTop), Size(kaaba, kaaba), CornerRadius(3.dp.toPx()))
                drawRoundRect(
                    colors.outline,
                    Offset(left, kaabaTop),
                    Size(kaaba, kaaba),
                    CornerRadius(3.dp.toPx()),
                    Stroke(1.dp.toPx()),
                )
                drawRect(KaabaGold, Offset(left, kaabaTop + kaaba * 0.24f), Size(kaaba, kaaba * 0.12f))
            }
        }
        drawCircle(needle, 8.dp.toPx())
        // Repère fixe : le haut du téléphone.
        drawLine(
            colors.primary,
            Offset(center.x, center.y - radius - 6.dp.toPx()),
            Offset(center.x, center.y - radius + 6.dp.toPx()),
            4.dp.toPx(),
            StrokeCap.Round,
        )
    }
}
