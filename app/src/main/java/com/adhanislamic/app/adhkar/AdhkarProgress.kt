package com.adhanislamic.app.adhkar

import android.content.Context
import androidx.core.content.edit
import java.time.Instant

/** Récitations déjà comptées, gardées jusqu'à la période suivante même si l'application est fermée. */
class AdhkarProgress(context: Context) {
    private val preferences = context.getSharedPreferences("adhkar", Context.MODE_PRIVATE)

    fun read(collection: AdhkarCollection, period: Instant, size: Int): List<Int> {
        val saved = preferences.getString(collection.key, null)?.split('|')
        val counts = saved?.getOrNull(1)?.split(',')?.mapNotNull(String::toIntOrNull)
        return if (saved?.first() == period.toString() && counts?.size == size) counts else List(size) { 0 }
    }

    fun write(collection: AdhkarCollection, period: Instant, counts: List<Int>) = preferences.edit {
        putString(collection.key, "$period|${counts.joinToString(",")}")
    }
}
