package com.grafik.data

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.grafik.domain.PersonalData

/**
 * Strict boundary for persisted and restored personal data.
 * Invalid or unrecognized JSON must never be converted into an empty profile.
 */
internal object PersonalDataJson {
    private val gson = Gson()
    private val knownFields = setOf(
        "vacations", "notes", "overtimes", "customShifts", "vacationLimits",
        "notifyLeadHours", "notificationsEnabled", "notificationSound",
        "notificationVibration", "myBrigadeId", "cellSkin", "cellOpacity",
        "privacyMode", "customColors", "country"
    )

    fun decode(raw: String): PersonalData {
        val root = try {
            JsonParser.parseString(raw)
        } catch (error: Exception) {
            throw IllegalArgumentException("Personal data is not valid JSON", error)
        }
        require(root.isJsonObject) { "Personal data must be a JSON object" }
        require(knownFields.any(root.asJsonObject::has)) {
            "Personal data JSON does not contain recognized fields"
        }
        return try {
            gson.fromJson(root, PersonalData::class.java)
                ?: throw IllegalArgumentException("Personal data is empty")
        } catch (error: Exception) {
            throw IllegalArgumentException("Personal data has an invalid structure", error)
        }
    }
}
