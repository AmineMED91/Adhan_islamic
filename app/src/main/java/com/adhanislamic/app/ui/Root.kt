package com.adhanislamic.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Settings
import kotlinx.coroutines.flow.StateFlow

typealias ChangeSettings = ((Settings) -> Settings) -> Unit

private enum class Tab(val label: Int, val icon: Int) {
    TIMES(R.string.tab_times, R.drawable.ic_times),
    QURAN(R.string.tab_quran, R.drawable.ic_quran),
    ADHKAR(R.string.tab_adhkar, R.drawable.ic_adhkar),
    QIBLA(R.string.tab_qibla, R.drawable.ic_qibla),
    SETTINGS(R.string.tab_settings, R.drawable.ic_settings),
}

@Composable
fun AdhanRoot(
    settingsFlow: StateFlow<Settings>,
    wirdRequested: Boolean = false,
    onWirdOpened: () -> Unit = {},
    change: ChangeSettings,
) {
    val settings by settingsFlow.collectAsStateWithLifecycle()
    if (!settings.onboarded) {
        WelcomeScreen(settings, change)
        return
    }

    var tab by rememberSaveable { mutableStateOf(Tab.TIMES) }
    LaunchedEffect(wirdRequested) { if (wirdRequested) tab = Tab.QURAN }
    BackHandler(enabled = tab != Tab.TIMES) { tab = Tab.TIMES }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = it == tab,
                        onClick = { tab = it },
                        icon = { Icon(painterResource(it.icon), contentDescription = null) },
                        label = { Text(stringResource(it.label), maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        // Le ciel de l'accueil passe sous la barre d'état : chaque écran gère la marge du haut.
        Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            when (tab) {
                Tab.TIMES -> TimesScreen(settings)
                Tab.QURAN -> QuranScreen(settings, wirdRequested, onWirdOpened)
                Tab.QIBLA -> QiblaScreen(settings)
                Tab.ADHKAR -> AdhkarScreen(settings)
                Tab.SETTINGS -> SettingsScreen(settings, change)
            }
        }
    }
}
