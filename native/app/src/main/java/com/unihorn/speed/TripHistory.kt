package com.unihorn.speed

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Historique des trajets réinitialisés (les plus récents d'abord, 20 au maximum). */
class TripHistory(private val prefs: SharedPreferences) {
    data class Entry(val date: Long, val distanceM: Double, val maxMps: Float, val elapsedMs: Long)

    fun all(): List<Entry> {
        val raw = prefs.getString("list", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Entry(o.getLong("d"), o.getDouble("dist"), o.getDouble("max").toFloat(), o.getLong("t"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(entry: Entry) {
        val list = (listOf(entry) + all()).take(MAX)
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("d", it.date)
                    .put("dist", it.distanceM)
                    .put("max", it.maxMps.toDouble())
                    .put("t", it.elapsedMs)
            )
        }
        prefs.edit().putString("list", arr.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove("list").apply()
    }

    companion object {
        const val MAX = 20
    }
}
