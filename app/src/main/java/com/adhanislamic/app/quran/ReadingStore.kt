package com.adhanislamic.app.quran

import android.content.Context
import androidx.core.content.edit

/** Dernière page lue et taille du texte. */
class ReadingStore(context: Context) {
    private val preferences = context.getSharedPreferences("quran", Context.MODE_PRIVATE)

    /** `null` tant que rien n'a été lu. */
    var page: Int?
        get() = preferences.getInt("page", 0).takeIf { it > 0 }
        set(value) = preferences.edit { putInt("page", value ?: 0) }

    var textSize: Int
        get() = preferences.getInt("text_size", DEFAULT_SIZE).coerceIn(SIZES)
        set(value) = preferences.edit { putInt("text_size", value.coerceIn(SIZES)) }

    companion object {
        val SIZES = 20..44
        const val SIZE_STEP = 4
        private const val DEFAULT_SIZE = 28
    }
}
