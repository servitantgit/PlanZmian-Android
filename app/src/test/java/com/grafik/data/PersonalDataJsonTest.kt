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
    }

    @Test
    fun rejectsFieldsWithWrongTypes() {
        val invalidJson = listOf(
            """{"notes":[]}""",
            """{"notes":{"2026-12-3":42}}""",
            """{"notificationsEnabled":"true"}""",
            """{"vacations":{"A":["2026-12-4",false]}}"""
        )

        invalidJson.forEach { json ->
            assertThrows(IllegalArgumentException::class.java) {
                PersonalDataJson.decode(json)
            }
        }
    }
}
