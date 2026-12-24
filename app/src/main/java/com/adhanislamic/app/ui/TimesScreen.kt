package com.adhanislamic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.adhanislamic.app.R
import com.adhanislamic.app.clock
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.label
import com.adhanislamic.core.HijriDate
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.Wilayas
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun TimesScreen(settings: Settings) {
    var now by remember { mutableStateOf(Instant.now()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = Instant.now()
                delay(1000L - now.toEpochMilli() % 1000)
            }
        }
    }
    TimesContent(settings, now, ZoneId.systemDefault())
}

@Composable
fun TimesContent(settings: Settings, now: Instant, zone: ZoneId) {
    val today = now.atZone(zone).toLocalDate()
    val schedule = remember(settings, zone) { settings.schedule(zone) }
    val times = remember(schedule, today) { schedule.on(today) }
    val next = checkNotNull(schedule.next(now))
    val highlighted = next.prayer.takeIf { next.time == times[it] }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(skyAt(now, times))
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_place), null, Modifier.size(18.dp), tint = Color.White)
                Text(
                    settings.placeName(),
                    Modifier.padding(start = 6.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                dateLine(today, settings),
                Modifier.padding(top = 4.dp),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.next_prayer, stringResource(next.prayer.label)),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                countdown(Duration.between(now, next.time)),
                color = Color.White,
                style = TextStyle(fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.Light)
                    .tabular(),
            )
            SunPath(now, times, Modifier.fillMaxWidth().height(96.dp).padding(top = 12.dp))
        }
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Prayer.entries.forEach { PrayerRow(it, times[it].clock(zone), it == highlighted) }
        }
    }
}

@Composable
private fun PrayerRow(prayer: Prayer, time: String, highlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    val color = when {
        highlighted -> colors.onPrimaryContainer
        prayer.hasAdhan -> colors.onSurface
        else -> colors.onSurfaceVariant
    }
    val weight = if (highlighted) FontWeight.Bold else FontWeight.Normal
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) colors.primaryContainer else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = weight)
        Text(stringResource(prayer.label), color = color, style = style)
        Text(time, color = color, style = style.tabular())
    }
}

/** Chiffres de même largeur : le compte à rebours ne tremble pas. */
private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

private fun countdown(left: Duration): String =
    String.format(Locale.ROOT, "%02d:%02d:%02d", left.toHours(), left.toMinutes() % 60, left.seconds % 60)

@Composable
fun Settings.placeName(): String {
    val wilaya = wilayaCode?.let(Wilayas::find) ?: Wilayas.nearest(place)
    return when {
        wilaya == null -> stringResource(R.string.my_position)
        language == Language.ARABIC -> wilaya.arabic
        else -> wilaya.french
    }
}

@Composable
private fun dateLine(date: LocalDate, settings: Settings): String {
    val gregorian = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", settings.language.locale))
        .replaceFirstChar { it.titlecase(settings.language.locale) }
    return "$gregorian\n${hijriText(date, settings.hijriOffset)}"
}

@Composable
fun hijriText(date: LocalDate, offset: Int): String {
    val hijri = HijriDate.of(date, offset)
    val month = stringArrayResource(R.array.hijri_months)[hijri.month - 1]
    return stringResource(R.string.hijri_date, hijri.day.toString(), month, hijri.year.toString())
}
