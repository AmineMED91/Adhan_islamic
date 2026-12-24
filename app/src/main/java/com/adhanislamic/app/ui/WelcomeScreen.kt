package com.adhanislamic.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Settings

@Composable
fun WelcomeScreen(settings: Settings, change: ChangeSettings) {
    // Un refus n'empêche pas de continuer : l'écran Adhan le rappellera.
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        change { it.copy(onboarded = true) }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        ScreenColumn {
            LanguageChoice(settings.language) { language -> change { it.copy(language = language) } }
            Text(
                stringResource(R.string.welcome_title),
                Modifier.padding(vertical = 16.dp),
                style = MaterialTheme.typography.headlineMedium,
            )
            Section(stringResource(R.string.welcome_place)) { PlacePicker(settings, change) }
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        change { it.copy(onboarded = true) }
                    }
                },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            ) { Text(stringResource(R.string.start)) }
        }
    }
}
