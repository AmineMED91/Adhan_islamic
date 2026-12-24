package com.adhanislamic.app.data

import com.adhanislamic.core.Coordinates
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.PrayerSchedule
import com.adhanislamic.core.Wilayas
import java.time.ZoneId
import java.util.Locale

enum class Language(val tag: String, val locale: Locale) {
    FRENCH("fr", Locale.forLanguageTag("fr-DZ")),
    ARABIC("ar", Locale.forLanguageTag("ar-DZ"));

    companion object {
        fun ofDevice(): Language =
            if (Locale.getDefault().language == ARABIC.tag) ARABIC else FRENCH
    }
}

enum class AlertMode { ADHAN, NOTIFICATION, SILENT }

data class Settings(
    val onboarded: Boolean = false,
    val language: Language = Language.FRENCH,
    val place: Coordinates = Wilayas.algiers.place,
    /** Wilaya choisie dans la liste ; `null` quand le lieu vient de la position du téléphone. */
    val wilayaCode: Int? = Wilayas.algiers.code,
    val modes: Map<Prayer, AlertMode> = emptyMap(),
    val adjustments: Map<Prayer, Int> = emptyMap(),
    val hijriOffset: Int = 0,
    val soundUri: String? = null,
    val playInSilentMode: Boolean = false,
) {
    fun mode(prayer: Prayer): AlertMode = modes[prayer] ?: AlertMode.ADHAN

    fun schedule(zone: ZoneId = ZoneId.systemDefault()) = PrayerSchedule(place, zone, adjustments)
}
