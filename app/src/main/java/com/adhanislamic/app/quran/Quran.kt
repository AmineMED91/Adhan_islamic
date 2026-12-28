package com.adhanislamic.app.quran

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Surah(val number: Int, val arabic: String, val french: String, val ayahCount: Int, val firstPage: Int)

data class Ayah(val number: Int, val text: String)

/** Versets d'une même sourate sur une page ; [basmala] est présente quand la sourate commence ici. */
data class Passage(val surah: Surah, val basmala: String?, val ayahs: List<Ayah>) {
    val startsSurah: Boolean get() = ayahs.first().number == 1
}

data class QuranPage(val number: Int, val juz: Int, val passages: List<Passage>)

/** Pages du mushaf de Médine. */
const val PAGE_COUNT = 604

class Quran(val surahs: List<Surah>, val pages: List<QuranPage>)

/**
 * Lit le texte de Tanzil (une ligne « sourate|verset|texte » par verset, puis la notice de licence)
 * et le découpe selon les pages du mushaf de Médine. Le texte lui-même n'est jamais modifié.
 */
object QuranReader {
    private var cached: Quran? = null

    @Synchronized
    fun load(context: Context): Quran = cached ?: run {
        fun read(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
        parse(read("quran-uthmani.txt"), JSONObject(read("quran-index.json"))).also { cached = it }
    }

    fun parse(text: String, index: JSONObject): Quran {
        val lines = text.lineSequence()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('|', limit = 3) }
            .toList()
        val pageStarts = index.getJSONArray("pages").ints()
        val juzStarts = index.getJSONArray("juz").ints()
        val surahs = readSurahs(index.getJSONArray("surahs"), pageStarts)
        check(lines.size == surahs.sumOf { it.ayahCount }) { "Texte incomplet : ${lines.size} versets" }

        val pages = pageStarts.mapIndexed { i, first ->
            val end = pageStarts.getOrNull(i + 1) ?: (lines.size + 1)
            val passages = lines.subList(first - 1, end - 1).groupBy { it[0].toInt() }.map { (number, ayahs) ->
                passage(surahs[number - 1], ayahs.map { Ayah(it[1].toInt(), it[2]) })
            }
            QuranPage(i + 1, juzStarts.indexOfLast { it <= first } + 1, passages)
        }
        return Quran(surahs, pages)
    }

    private fun readSurahs(json: JSONArray, pageStarts: List<Int>): List<Surah> {
        var firstAyah = 1
        return List(json.length()) { i ->
            val item = json.getJSONObject(i)
            val count = item.getInt("ayahs")
            val page = pageStarts.indexOfLast { it <= firstAyah } + 1
            firstAyah += count
            Surah(i + 1, item.getString("ar"), item.getString("fr"), count, page)
        }
    }

    /**
     * Tanzil place la basmala au début du premier verset. Elle s'affiche sur sa propre ligne, sauf dans
     * al-Fatiha, où elle est un verset, et at-Tawba, qui n'en a pas.
     */
    private fun passage(surah: Surah, ayahs: List<Ayah>): Passage {
        val first = ayahs.first()
        if (first.number != 1 || surah.number == 1 || surah.number == 9) return Passage(surah, null, ayahs)
        val end = first.text.split(' ', limit = 5).take(4).joinToString(" ").length
        return Passage(
            surah,
            first.text.substring(0, end),
            listOf(first.copy(text = first.text.substring(end + 1))) + ayahs.drop(1),
        )
    }

    private fun JSONArray.ints() = List(length()) { getInt(it) }
}
