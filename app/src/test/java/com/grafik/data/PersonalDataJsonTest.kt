package com.grafik.data

import com.google.gson.Gson
import com.grafik.domain.PersonalData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PersonalDataJsonTest {
    private val gson = Gson()

    @Test
    fun decodesExistingPersonalData() {
        val expected = PersonalData(
            notes = mapOf("2026-12-3" to "Important"),
            vacations = mapOf("A" to listOf("2026-12-4")),
        )

        assertEquals(expected, PersonalDataJson.decode(gson.toJson(expected)))
    }

    @Test
    fun rejectsMalformedJson() {
        assertThrows(IllegalArgumentException::class.java) {
            PersonalDataJson.decode("{not-json")
        }
    }

    @Test
    fun rejectsNonObjectJson() {
        assertThrows(IllegalArgumentException::class.java) {
            PersonalDataJson.decode("[]")
        }
    }

    @Test
    fun rejectsEmptyOrUnknownObjectInsteadOfCreatingAnEmptyProfile() {
        assertThrows(IllegalArgumentException::class.java) {
            PersonalDataJson.decode("{}")
        }
        assertThrows(IllegalArgumentException::class.java) {
            PersonalDataJson.decode("""{"unexpected":"value"}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            PersonalDataJson.decode("""{"privacyMode":true}""")
        }
    }

    @Test
    fun rejectsFieldsWithWrongTypes() {
        val invalidJson = listOf(
            """{"notes":[]}""",
            """{"notes":{"2026-12-3":42}}""",
            """{"notificationsEnabled":"true"}""",
            """{"vacations":{"A":["2026-12-4",false]}}""",
            """{"vacationPreUsed":[]}""",
            """{"overtimes":{"2026-12-3-A":{"weekendHours":"4"}}}""",
            """{"overtimes":{"2026-12-3-A":{"ratePercent":100}}}""",
            """{"overtimes":{"2026-12-3-A":{"beforeHours":6}}}""",
            """{"overtimes":{"2026-12-3-A":{"weekendHours":0.25}}}""",
            """{"overtimes":{"2026-12-3-A":{"weekendHours":25}}}"""
        )

        invalidJson.forEach { json ->
            assertThrows(IllegalArgumentException::class.java) {
                PersonalDataJson.decode(json)
            }
        }
    }
    @Test
    fun decodesSeparateOvertimePositionsAndPriorVacationUse() {
        val decoded = PersonalDataJson.decode(
            """{"overtimes":{"2026-12-3-A":{"beforeHours":1.5,"afterHours":2,"weekendHours":0.5}},"vacationPreUsed":{"A":4}}"""
        )

        assertEquals(1.5, decoded.overtimes["2026-12-3-A"]?.beforeHours)
        assertEquals(2.0, decoded.overtimes["2026-12-3-A"]?.afterHours)
        assertEquals(0.5, decoded.overtimes["2026-12-3-A"]?.weekendHours)
        assertEquals(4, decoded.vacationPreUsed["A"])
    }

}
