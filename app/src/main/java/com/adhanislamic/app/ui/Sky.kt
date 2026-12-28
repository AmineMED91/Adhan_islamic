package com.adhanislamic.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.adhanislamic.app.R
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.PrayerTimes
import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.cos

/** Moments du ciel ; couleurs assez sombres pour un texte blanc. */
enum class SkyPeriod(val top: Int, val bottom: Int, val background: Int) {
    NIGHT(R.color.sky_night_top, R.color.sky_night_bottom, R.drawable.widget_sky_night),
    DAWN(R.color.sky_dawn_top, R.color.sky_dawn_bottom, R.drawable.widget_sky_dawn),
    DAY(R.color.sky_day_top, R.color.sky_day_bottom, R.drawable.widget_sky_day),
    GOLDEN(R.color.sky_golden_top, R.color.sky_golden_bottom, R.drawable.widget_sky_golden),
    DUSK(R.color.sky_dusk_top, R.color.sky_dusk_bottom, R.drawable.widget_sky_dusk);

    companion object {
        fun at(now: Instant, times: PrayerTimes): SkyPeriod = when {
            now < times[Prayer.FAJR] -> NIGHT
            now < times[Prayer.SUNRISE] -> DAWN
            now < times[Prayer.ASR] -> DAY
            now < times[Prayer.MAGHRIB] -> GOLDEN
            now < times[Prayer.ISHA] -> DUSK
            else -> NIGHT
        }
    }
}

@Composable
fun skyAt(now: Instant, times: PrayerTimes): Brush {
    val period = SkyPeriod.at(now, times)
    return Brush.verticalGradient(listOf(colorResource(period.top), colorResource(period.bottom)))
}

private val SUN = Color(0xFFFFD58A)

/**
 * Course du soleil sur 24 heures : la courbe passe sous la ligne d'horizon la nuit.
 * Les points marquent les prières, le disque marque l'heure actuelle.
 */
@Composable
fun SunPath(now: Instant, times: PrayerTimes, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val noon = times[Prayer.DHUHR]
        fun phase(time: Instant) =
            (Duration.between(noon, time).seconds / DAY_SECONDS).coerceIn(-0.5f, 0.5f)
        fun height(phase: Float) = cos(2 * PI * phase).toFloat()

        val margin = 10.dp.toPx()
        val mirrored = layoutDirection == LayoutDirection.Rtl
        fun point(phase: Float): Offset {
            val x = margin + (phase + 0.5f) * (size.width - 2 * margin)
            val y = margin + (1 - height(phase)) / 2 * (size.height - 2 * margin)
            return Offset(if (mirrored) size.width - x else x, y)
        }

        val curve = Path().apply {
            for (step in 0..STEPS) {
                val p = point(step / STEPS.toFloat() - 0.5f)
                if (step == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        drawPath(curve, Color.White.copy(alpha = 0.45f), style = Stroke(1.5.dp.toPx()))

        val horizon = point(phase(times[Prayer.SUNRISE])).y
        drawLine(
            Color.White.copy(alpha = 0.3f), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx(),
        )
        Prayer.withAdhan.forEach {
            drawCircle(Color.White, 3.dp.toPx(), point(phase(times[it])))
        }
        val current = point(phase(now))
        drawCircle(SUN.copy(alpha = 0.3f), 10.dp.toPx(), current)
        drawCircle(SUN, 6.dp.toPx(), current)
    }
}

private const val DAY_SECONDS = 86_400f
private const val STEPS = 96
