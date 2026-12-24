package com.adhanislamic.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhanislamic.app.R
import com.adhanislamic.app.alarm.AdhanService
import com.adhanislamic.app.alarm.AdhanSound
import com.adhanislamic.app.alarm.PrayerAlarms
import com.adhanislamic.app.data.AlertMode
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.label
import com.adhanislamic.core.Prayer
import java.time.Instant

@Composable
fun AdhanScreen(settings: Settings, change: ChangeSettings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    ScreenColumn {
        TextButton(onBack) { Text(stringResource(R.string.back)) }
        PermissionWarnings()
        Section(stringResource(R.string.adhan_title)) {
            val modes = listOf(
                AlertMode.ADHAN to stringResource(R.string.mode_adhan),
                AlertMode.NOTIFICATION to stringResource(R.string.mode_notification),
                AlertMode.SILENT to stringResource(R.string.mode_silent),
            )
            Prayer.withAdhan.forEach { prayer ->
                Text(stringResource(prayer.label), style = MaterialTheme.typography.bodyLarge)
                Choice(modes, settings.mode(prayer)) { mode ->
                    change { it.copy(modes = it.modes + (prayer to mode)) }
                }
            }
        }
        SoundSection(settings, change)
        TestSection()
    }
}

@Composable
fun PermissionWarnings() {
    val context = LocalContext.current
    var exact by remember { mutableStateOf(true) }
    var notifications by remember { mutableStateOf(true) }
    // Relu à chaque retour : l'utilisateur vient peut-être de changer les réglages d'Android.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        exact = PrayerAlarms(context).canBeExact
        notifications = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    if (!exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Warning(stringResource(R.string.exact_blocked)) {
            context.open(
                Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()),
            )
        }
    }
    if (!notifications) {
        Warning(stringResource(R.string.notifications_blocked)) {
            context.open(
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }
}

@Composable
private fun SoundSection(settings: Settings, change: ChangeSettings) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            // Garde l'accès au fichier après la fermeture de l'application.
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            change { it.copy(soundUri = uri.toString()) }
        }
    }
    val current = when {
        settings.soundUri != null -> R.string.sound_custom
        AdhanSound.builtIn(context) != null -> R.string.sound_builtin
        else -> R.string.sound_default
    }
    Section(stringResource(R.string.sound_title)) {
        Help(stringResource(current))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                Text(stringResource(R.string.choose_file))
            }
            if (settings.soundUri != null) {
                TextButton(onClick = { change { it.copy(soundUri = null) } }) {
                    Text(stringResource(R.string.remove_file))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().toggleable(settings.playInSilentMode, role = Role.Switch) { on ->
                change { it.copy(playInSilentMode = on) }
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.play_in_silent), style = MaterialTheme.typography.bodyLarge)
                Help(stringResource(R.string.play_in_silent_help))
            }
            Switch(settings.playInSilentMode, onCheckedChange = null)
        }
    }
}

@Composable
private fun TestSection() {
    val context = LocalContext.current
    val playing by AdhanService.isPlaying.collectAsStateWithLifecycle()
    var scheduled by remember { mutableStateOf(false) }
    Section(stringResource(R.string.test_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (playing) {
                Button(onClick = { AdhanService.stop(context) }) { Text(stringResource(R.string.stop_adhan)) }
            } else {
                Button(onClick = { AdhanService.play(context, prayer = null) }) {
                    Text(stringResource(R.string.test_now))
                }
            }
            OutlinedButton(
                onClick = {
                    PrayerAlarms(context).scheduleTest(Instant.now().plusSeconds(60))
                    scheduled = true
                },
            ) { Text(stringResource(R.string.test_soon)) }
        }
        if (scheduled) Help(stringResource(R.string.test_soon_help))
    }
}

/** Certains constructeurs retirent des écrans de réglages : on ouvre alors les réglages généraux. */
fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(AndroidSettings.ACTION_SETTINGS))
    }
}
