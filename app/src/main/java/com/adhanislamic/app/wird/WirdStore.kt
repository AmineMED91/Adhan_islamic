package com.adhanislamic.app.wird

import android.content.Context
import androidx.core.content.edit
import com.adhanislamic.app.quran.PAGE_COUNT
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lisible avant le premier déverrouillage, comme les réglages : le rappel survit à un redémarrage. */
class WirdStore(context: Context) {
    private val preferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("wird", Context.MODE_PRIVATE)

    private val state = MutableStateFlow(read())
    val wird: StateFlow<Wird> = state.asStateFlow()

    /** Passe d'abord au jour [today], pour ne jamais modifier la portion de la veille. */
    fun update(today: LocalDate = LocalDate.now(), change: (Wird) -> Wird = { it }) {
        val next = change(state.value.on(today))
        if (next == state.value) return
        write(next)
        state.value = next
    }

    private fun read(): Wird {
        val defaults = Wird()
        fun parts(key: String) = preferences.getStringSet(key, null)
            ?.let { names -> WirdPart.entries.filter { it.name in names }.toSet() }
        return Wird(
            active = preferences.getBoolean("active", false),
            parts = parts("parts") ?: defaults.parts,
            pages = preferences.getInt("pages", defaults.pages),
            startPage = preferences.getInt("start", defaults.startPage).coerceIn(1, PAGE_COUNT),
            reminder = LocalTime.ofSecondOfDay(
                preferences.getInt("reminder", defaults.reminder.toSecondOfDay()).toLong(),
            ),
            date = LocalDate.ofEpochDay(preferences.getLong("date", 0)),
            done = parts("done") ?: defaults.done,
            readTo = preferences.getInt("read_to", 0).takeIf { it > 0 },
            personal = preferences.getString("personal", null)?.let(::readPersonalWirds).orEmpty(),
            prayerReminder = preferences.getBoolean("prayer_reminder", true),
        )
    }

    private fun write(wird: Wird) = preferences.edit {
        putBoolean("active", wird.active)
        putStringSet("parts", wird.parts.map { it.name }.toSet())
        putInt("pages", wird.pages)
        putInt("start", wird.startPage)
        putInt("reminder", wird.reminder.toSecondOfDay())
        putLong("date", wird.date.toEpochDay())
        putStringSet("done", wird.done.map { it.name }.toSet())
        putInt("read_to", wird.readTo ?: 0)
        putString("personal", wird.personal.toJson())
        putBoolean("prayer_reminder", wird.prayerReminder)
    }
}
