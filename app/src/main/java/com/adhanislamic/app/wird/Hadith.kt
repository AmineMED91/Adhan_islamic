package com.adhanislamic.app.wird

import android.content.Context
import com.adhanislamic.app.adhkar.Source
import com.adhanislamic.app.adhkar.readSources
import java.time.LocalDate
import org.json.JSONArray

/** [number] : numéro dans les Quarante hadiths d'an-Nawawi. */
data class Hadith(val number: Int, val text: String, val sources: List<Source>)

/** Textes livrés avec l'application ; leur choix est expliqué dans tools/hadiths.py. */
fun loadHadiths(context: Context): List<Hadith> {
    val json = JSONArray(context.assets.open("hadiths.json").bufferedReader().use { it.readText() })
    return List(json.length()) { index ->
        val item = json.getJSONObject(index)
        Hadith(item.getInt("number"), item.getString("text"), item.readSources())
    }
}

fun List<Hadith>.of(date: LocalDate): Hadith = this[Math.floorMod(date.toEpochDay(), size)]
