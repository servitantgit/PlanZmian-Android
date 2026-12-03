package com.grafik.data

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.grafik.domain.PersonalData

/**
 * Strict boundary for persisted and restored personal data.
 * Invalid or unrecognized JSON must never be converted into an empty profile.
 */
internal object PersonalDataJson {
    private val gson = Gson()
    private val knownFields = setOf(
        "vacations", "notes", "overtimes", "customShifts", "vacationLimits", "vacationPreUsed",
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
        val fields = root.asJsonObject
        require(knownFields.any(fields::has)) {
            "Personal data JSON does not contain recognized fields"
        }
        validateFieldTypes(fields)
        return try {
            gson.fromJson(root, PersonalData::class.java)
                ?: throw IllegalArgumentException("Personal data is empty")
        } catch (error: Exception) {
            throw IllegalArgumentException("Personal data has an invalid structure", error)
        }
    }

    private fun validateFieldTypes(fields: com.google.gson.JsonObject) {
        val objectFields = setOf("vacations", "notes", "overtimes", "customShifts", "vacationLimits", "vacationPreUsed", "customColors")
        val stringFields = setOf("notificationSound", "myBrigadeId", "cellSkin", "country")
        val booleanFields = setOf("notificationsEnabled", "notificationVibration", "privacyMode")
        val numberFields = setOf("notifyLeadHours", "cellOpacity")

        for ((name, value) in fields.entrySet()) {
            if (value.isJsonNull) continue
            when (name) {
                in objectFields -> require(value.isJsonObject) { "Personal data field '$name' must be an object" }
                in stringFields -> require(value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                    "Personal data field '$name' must be a string"
                }
                in booleanFields -> require(value.isJsonPrimitive && value.asJsonPrimitive.isBoolean) {
                    "Personal data field '$name' must be a boolean"
                }
                in numberFields -> require(value.isJsonPrimitive && value.asJsonPrimitive.isNumber) {
                    "Personal data field '$name' must be a number"
                }
            }
        }

        validateStringMap(fields, "notes")
        validateStringMap(fields, "customShifts")
        validateStringMap(fields, "vacations", valuesAreStringArrays = true)
        validateStringMap(fields, "vacationLimits", valuesAreNumbers = true)
        validateStringMap(fields, "vacationPreUsed", valuesAreNumbers = true)
        validateStringMap(fields, "customColors", valuesAreNumbers = true)
        validateOvertimes(fields)
    }

    private fun validateOvertimes(fields: com.google.gson.JsonObject) {
        val records = fields.get("overtimes")?.takeUnless(JsonElement::isJsonNull) ?: return
        for ((key, record) in records.asJsonObject.entrySet()) {
            require(record.isJsonObject) { "Personal data field 'overtimes.$key' must be an object" }
            for ((field, value) in record.asJsonObject.entrySet()) {
                require(field in setOf("beforeHours", "afterHours", "weekendHours")) {
                    "Personal data field 'overtimes.$key.$field' is not recognized"
                }
                if (!value.isJsonNull) {
                    require(value.isJsonPrimitive && value.asJsonPrimitive.isNumber) {
                        "Personal data field 'overtimes.$key.$field' must be a number"
                    }
                    val hours = value.asDouble
                    require(hours.isFinite()) {
                        "Personal data field 'overtimes.$key.$field' must be finite"
                    }
                    val validDuration = when (field) {
                        "weekendHours" -> hours in 0.5..24.0
                        else -> hours > 0.0 && hours <= 5.0
                    }
                    require(validDuration) {
                        "Personal data field 'overtimes.$key.$field' is outside the allowed duration"
                    }
                }
            }
        }
    }
    private fun validateStringMap(
        fields: com.google.gson.JsonObject,
        name: String,
        valuesAreStringArrays: Boolean = false,
        valuesAreNumbers: Boolean = false,
    ) {
        val map = fields.get(name)?.takeUnless(JsonElement::isJsonNull) ?: return
        for ((key, value) in map.asJsonObject.entrySet()) {
            val valid = when {
                valuesAreStringArrays -> value.isJsonArray && value.asJsonArray.all {
                    it.isJsonPrimitive && it.asJsonPrimitive.isString
                }
                valuesAreNumbers -> value.isJsonPrimitive && value.asJsonPrimitive.isNumber
                else -> value.isJsonPrimitive && value.asJsonPrimitive.isString
            }
            require(valid) { "Personal data field '$name.$key' has an invalid value type" }
        }
    }
}
