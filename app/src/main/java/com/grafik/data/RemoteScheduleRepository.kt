package com.grafik.data

import android.content.Context
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.YearMonth

/**
 * Read-only client for the public factory schedule API.
 * The bundled 2026 schedule remains the fallback when the API is unavailable.
 */
class RemoteScheduleRepository(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                preferences.getString(KEY_ETAG, null)?.let { setRequestProperty("If-None-Match", it) }
            }
            when (connection.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> false
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val updates = parseYears(JsonParser.parseString(body).asJsonObject)
                    if (updates.isEmpty()) return@withContext false
                    FactoryScheduleCatalog.applyRemote(updates)
                    preferences.edit()
                        .putString(KEY_CACHE, body)
                        .putString(KEY_ETAG, connection.getHeaderField("ETag"))
                        .apply()
                    true
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    fun applyCached(): Boolean {
        val body = preferences.getString(KEY_CACHE, null) ?: return false
        return runCatching {
            val updates = parseYears(JsonParser.parseString(body).asJsonObject)
            if (updates.isEmpty()) return@runCatching false
            FactoryScheduleCatalog.applyRemote(updates)
            true
        }.getOrDefault(false)
    }

    private fun parseYears(root: JsonObject): Map<Int, FactoryScheduleYear> {
        if (root.get("scheduleId")?.asString != "gillette") return emptyMap()
        val yearsObject = root.getAsJsonObject("years") ?: return emptyMap()
        val expectedMonths = (1..12).map(Int::toString).toSet()
        if (yearsObject.entrySet().isEmpty()) return emptyMap()
        val result = mutableMapOf<Int, FactoryScheduleYear>()
        for ((yearKey, rawEntry) in yearsObject.entrySet()) {
            val year = yearKey.toIntOrNull() ?: continue
            if (year !in 2000..2100 || !rawEntry.isJsonObject) continue
            val entry = rawEntry.asJsonObject
            val data = entry.getAsJsonObject("data") ?: continue
            val hours = entry.getAsJsonObject("hours") ?: continue
            if (data.keySet() != expectedMonths || hours.keySet() != expectedMonths) continue
            val shiftsByMonth = mutableMapOf<Int, Map<String, List<String>>>()
            val hoursByMonth = mutableMapOf<Int, Map<String, Int>>()
            var valid = true
            for (month in 1..12) {
                val monthKey = month.toString()
                val monthData = data.getAsJsonObject(monthKey)
                val monthHours = hours.getAsJsonObject(monthKey)
                if (monthData == null || monthHours == null ||
                    monthData.keySet() != BRIGADES.toSet() || monthHours.keySet() != BRIGADES.toSet()
                ) {
                    valid = false
                    break
                }
                val days = YearMonth.of(year, month).lengthOfMonth()
                val brigadeShifts = mutableMapOf<String, List<String>>()
                val brigadeHours = mutableMapOf<String, Int>()
                for (brigade in BRIGADES) {
                    val array = monthData.getAsJsonArray(brigade)
                    if (array == null || array.size() != days) {
                        valid = false
                        break
                    }
                    val codes = array.map {
                        if (!it.isJsonPrimitive || !it.asJsonPrimitive.isString) return@map INVALID_CODE
                        it.asString
                    }
                    if (codes.any { it !in ALLOWED_CODES }) {
                        valid = false
                        break
                    }
                    val hourElement = monthHours.get(brigade)
                    if (hourElement == null || !hourElement.isJsonPrimitive ||
                        !hourElement.asJsonPrimitive.isNumber
                    ) {
                        valid = false
                        break
                    }
                    val hourValue = hourElement.asInt
                    if (hourValue !in 0..744 || hourElement.asDouble != hourValue.toDouble()) {
                        valid = false
                        break
                    }
                    brigadeShifts[brigade] = codes
                    brigadeHours[brigade] = hourValue
                }
                if (!valid) break
                shiftsByMonth[month] = brigadeShifts
                hoursByMonth[month] = brigadeHours
            }
            if (valid) {
                val revisionElement = entry.get("revision")
                if (revisionElement == null || !revisionElement.isJsonPrimitive ||
                    !revisionElement.asJsonPrimitive.isNumber
                ) continue
                val revision = revisionElement.asInt
                if (revision < 0 || revisionElement.asDouble != revision.toDouble()) continue
                result[year] = FactoryScheduleYear(year, revision, shiftsByMonth, hoursByMonth)
            }
        }
        return result
    }

    companion object {
        private const val ENDPOINT = "https://planzmian.pages.dev/api/schedule"
        private const val PREFS = "remote_factory_schedule"
        private const val KEY_CACHE = "payload"
        private const val KEY_ETAG = "etag"
        private val BRIGADES = listOf("A", "B", "C", "D")
        private val ALLOWED_CODES = setOf("", "R", "P", "N")
        private const val INVALID_CODE = "\u0000"
    }
}
