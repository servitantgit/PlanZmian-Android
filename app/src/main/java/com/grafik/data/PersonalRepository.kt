package com.grafik.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.grafik.domain.Brigade
import com.grafik.domain.OvertimeEntry
import com.grafik.domain.PersonalData
import com.grafik.domain.dayKey
import com.grafik.domain.otKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "grafik_prefs")

class PersonalRepository(private val context: Context) {

    private val gson = Gson()
    private val keyData = stringPreferencesKey("personal_data_json")
    private val keyBrigade = stringPreferencesKey("selected_brigade")
    private val keyLang = stringPreferencesKey("lang")

    val personalData: Flow<PersonalData> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyData]
        if (raw.isNullOrBlank()) PersonalData()
        else PersonalDataJson.decode(raw)
    }

    val selectedBrigade: Flow<Brigade> = context.dataStore.data.map { prefs ->
        Brigade.fromId(prefs[keyBrigade] ?: "A")
    }

    val language: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyLang] ?: "uk"
    }

    suspend fun setBrigade(brigade: Brigade) {
        context.dataStore.edit { it[keyBrigade] = brigade.id }
        com.grafik.widget.WidgetUpdateHelper.updateAllWidgets(context)
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[keyLang] = lang }
        com.grafik.widget.WidgetUpdateHelper.updateAllWidgets(context)
    }

    suspend fun update(
        refreshWidgets: Boolean = true,
        transform: (PersonalData) -> PersonalData,
    ) {
        context.dataStore.edit { prefs ->
            val current = prefs[keyData]?.let { PersonalDataJson.decode(it) } ?: PersonalData()
            prefs[keyData] = gson.toJson(transform(current))
        }
        if (refreshWidgets) {
            com.grafik.widget.WidgetUpdateHelper.updateAllWidgets(context)
        }
    }

    suspend fun toggleVacation(year: Int, month: Int, day: Int, brigade: Brigade) {
        update { data ->
            val key = dayKey(year, month, day)
            val list = (data.vacations[brigade.id] ?: emptyList()).toMutableList()
            if (list.contains(key)) list.remove(key) else list.add(key)
            data.copy(vacations = data.vacations + (brigade.id to list))
        }
    }

    // refreshWidgets = false: `vacationLimits` isn't rendered by any widget.
    // If a widget starts showing the vacation quota, flip this back to true.
    suspend fun setVacationLimit(brigade: Brigade, limit: Int) {
        update(refreshWidgets = false) { data ->
            data.copy(vacationLimits = data.vacationLimits + (brigade.id to limit.coerceAtLeast(0)))
        }
    }

    suspend fun setVacationPreUsed(brigade: Brigade, days: Int) {
        update(refreshWidgets = false) { data ->
            val limit = data.vacationLimits[brigade.id] ?: 26
            data.copy(vacationPreUsed = data.vacationPreUsed + (brigade.id to days.coerceIn(0, limit.coerceAtLeast(0))))
        }
    }

    // refreshWidgets = false: `notes` isn't rendered by any widget (see DayInfo.note usage).
    // If a widget starts showing notes, flip this back to true.
    suspend fun setNote(year: Int, month: Int, day: Int, text: String) {
        update(refreshWidgets = false) { data ->
            val key = dayKey(year, month, day)
            val notes = data.notes.toMutableMap()
            if (text.isBlank()) notes.remove(key) else notes[key] = text.trim()
            data.copy(notes = notes)
        }
    }

    suspend fun setOvertime(
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
        entry: OvertimeEntry?,
    ) {
        update { data ->
            val key = otKey(year, month, day, brigade.id)
            val map = data.overtimes.toMutableMap()
            if (entry == null || !entry.hasAny) map.remove(key) else map[key] = entry
            data.copy(overtimes = map)
        }
    }

    suspend fun setCustomShift(
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
        code: String?,
    ) {
        update { data ->
            val key = "${dayKey(year, month, day)}-${brigade.id}"
            val map = data.customShifts.toMutableMap()
            if (code == null) map.remove(key) else map[key] = code
            data.copy(customShifts = map)
        }
    }

    // refreshWidgets = false: `notificationsEnabled` isn't rendered by any widget (only ShiftNotifier reads it).
    // If a widget ever shows notification state, flip this back to true.
    suspend fun setNotificationsEnabled(enabled: Boolean) {
        update(refreshWidgets = false) { it.copy(notificationsEnabled = enabled) }
    }

    // refreshWidgets = false: `notificationSound` isn't rendered by any widget (only ShiftNotifier reads it).
    // If a widget ever shows the notification sound, flip this back to true.
    suspend fun setNotificationSound(sound: String) {
        update(refreshWidgets = false) { it.copy(notificationSound = sound) }
    }

    // refreshWidgets = false: `notificationVibration` isn't rendered by any widget (only ShiftNotifier reads it).
    // If a widget ever shows vibration state, flip this back to true.
    suspend fun setNotificationVibration(vibrate: Boolean) {
        update(refreshWidgets = false) { it.copy(notificationVibration = vibrate) }
    }

    // refreshWidgets = false: `notifyLeadHours` isn't rendered by any widget (only ShiftNotifier reads it).
    // If a widget ever shows lead-time, flip this back to true.
    suspend fun setNotifyLeadHours(hours: Int) {
        update(refreshWidgets = false) { it.copy(notifyLeadHours = hours.coerceIn(0, 12)) }
    }

    suspend fun setMyBrigade(brigadeId: String) {
        update { it.copy(myBrigadeId = brigadeId) }
    }

    // refreshWidgets = false: `cellSkin` isn't rendered by any widget (glance cells use a fixed fill).
    // If a widget adopts the cell skin, flip this back to true.
    suspend fun setCellSkin(skin: String) {
        update(refreshWidgets = false) { it.copy(cellSkin = skin) }
    }

    // refreshWidgets = true: `cellOpacity` is read by in-app screens (Month/Table) AND the Month widget.
    suspend fun setCellOpacity(opacity: Float) {
        update(refreshWidgets = true) { it.copy(cellOpacity = opacity.coerceIn(0f, 1f)) }
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        update { it.copy(privacyMode = enabled) }
    }

    // refreshWidgets = false: widgets hardcode getShiftColor(), they don't read `customColors`.
    // If widgets ever support custom shift colors, flip this back to true.
    suspend fun setShiftColor(code: String, hex: Long) {
        update(refreshWidgets = false) { data ->
            val colors = data.customColors.toMutableMap()
            colors[code] = hex
            data.copy(customColors = colors)
        }
    }

    // refreshWidgets = false: widgets hardcode getShiftColor(), they don't read `customColors`.
    // If widgets ever support custom shift colors, flip this back to true.
    suspend fun resetColors() {
        update(refreshWidgets = false) { it.copy(customColors = emptyMap()) }
    }

    // refreshWidgets = false: `country` only feeds DayInfo.holiday, and no widget renders holidays yet.
    // If a holiday badge is added to a widget, flip this back to true.
    suspend fun setCountry(country: String) {
        update(refreshWidgets = false) { it.copy(country = country) }
    }

    suspend fun getRawJson(): String? {
        val raw = context.dataStore.data.first()[keyData] ?: return null
        PersonalDataJson.decode(raw)
        return raw
    }

    suspend fun restoreFromJson(json: String) {
        // Validate before entering the write transaction: invalid backups never replace local data.
        PersonalDataJson.decode(json)
        context.dataStore.edit { prefs ->
            prefs[keyData] = json
        }
        com.grafik.widget.WidgetUpdateHelper.updateAllWidgets(context)
    }
}
