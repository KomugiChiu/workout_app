package com.komugi.workout.util

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

/**
 * 台灣國定假日（離線資產 taiwan_holidays.json，取自 class_calendar）。
 */
class Holidays(private val map: Map<LocalDate, List<String>>) {
    fun names(date: LocalDate): List<String> = map[date].orEmpty()
    fun isHoliday(date: LocalDate): Boolean = map.containsKey(date)

    companion object {
        val Empty = Holidays(emptyMap())

        fun load(context: Context): Holidays {
            return try {
                val text = context.assets.open("taiwan_holidays.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(text)
                val out = HashMap<LocalDate, List<String>>(root.length())
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
                    val arr = root.optJSONArray(key) ?: continue
                    val names = ArrayList<String>(arr.length())
                    for (i in 0 until arr.length()) {
                        val n = arr.optString(i)
                        if (n.isNotBlank()) names.add(n)
                    }
                    if (names.isNotEmpty()) out[date] = names
                }
                Holidays(out)
            } catch (_: Exception) {
                Empty
            }
        }
    }
}
