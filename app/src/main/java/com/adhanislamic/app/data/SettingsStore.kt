package com.adhanislamic.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.adhanislamic.core.Coordinates
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.Wilayas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Réglages gardés sur le téléphone, dans le stockage lisible avant le premier déverrouillage :
 * l'adhan du Fajr doit sonner même si le téléphone a redémarré pendant la nuit.
 */
class SettingsStore(context: Context) {
    private val preferences: SharedPreferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val state = MutableStateFlow(read())
    val settings: StateFlow<Settings> = state.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val next = change(state.value)
        write(next)
        state.value = next
    }

    private fun read(): Settings {
        val defaults = Settings(language = Language.ofDevice())
        return Settings(
            onboarded = preferences.getBoolean("onboarded", false),
            language = Language.entries.find { it.tag == preferences.getString("language", null) }
                ?: defaults.language,
            place = Coordinates(
                preferences.getString("latitude", null)?.toDoubleOrNull() ?: defaults.place.latitude,
                preferences.getString("longitude", null)?.toDoubleOrNull() ?: defaults.place.longitude,
            ),
            wilayaCode = preferences.getInt("wilaya", Wilayas.algiers.code).takeIf { it > 0 },
            modes = Prayer.withAdhan.mapNotNull { prayer ->
                AlertMode.entries.find { it.name == preferences.getString("mode_$prayer", null) }
                    ?.let { prayer to it }
            }.toMap(),
            adjustments = Prayer.entries.associateWith { preferences.getInt("adjust_$it", 0) }
                .filterValues { it != 0 },
            hijriOffset = preferences.getInt("hijri_offset", 0),
            soundUri = preferences.getString("sound", null),
            playInSilentMode = preferences.getBoolean("play_in_silent", false),
        )
    }

    private fun write(settings: Settings) = preferences.edit {
        putBoolean("onboarded", settings.onboarded)
        putString("language", settings.language.tag)
        putString("latitude", settings.place.latitude.toString())
        putString("longitude", settings.place.longitude.toString())
        putInt("wilaya", settings.wilayaCode ?: 0)
        Prayer.withAdhan.forEach { putString("mode_$it", settings.mode(it).name) }
        Prayer.entries.forEach { putInt("adjust_$it", settings.adjustments[it] ?: 0) }
        putInt("hijri_offset", settings.hijriOffset)
        putString("sound", settings.soundUri)
        putBoolean("play_in_silent", settings.playInSilentMode)
    }
}
