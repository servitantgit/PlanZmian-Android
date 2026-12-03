package com.grafik.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grafik.data.PersonalRepository
import com.grafik.data.RemoteScheduleRepository
import com.grafik.domain.AppView
import com.grafik.domain.Brigade
import com.grafik.domain.OvertimeEntry
import com.grafik.domain.otKey
import com.grafik.domain.overtime.OvertimeCalculator
import com.grafik.domain.ScheduleEngine
import com.grafik.sync.GoogleDriveService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

class GrafikViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PersonalRepository(application)
    private val remoteSchedule = RemoteScheduleRepository(application)
    private val scheduleVersion = MutableStateFlow(0L)
    private val driveSync = GoogleDriveService(application)

    private val _syncEvents = MutableSharedFlow<SyncEvent>()
    val syncEvents = _syncEvents.asSharedFlow()

    sealed class SyncEvent {
        object LaunchSignIn : SyncEvent()
        data class ShowMessage(val key: String, val extra: String? = null) : SyncEvent()
    }

    private val view = MutableStateFlow(AppView.DASHBOARD)
    private val year = MutableStateFlow(LocalDate.now().year)
    private val month = MutableStateFlow(LocalDate.now().monthValue)
    private val selectedDay = MutableStateFlow<Int?>(null)
    private val vacationWarning = MutableStateFlow<String?>(null)
    private val isYearMode = MutableStateFlow(false)
    private val isEditMode = MutableStateFlow(false)
    private val editBrush = MutableStateFlow<String?>(null)
    private val isOvertimeEditMode = MutableStateFlow(false)
    private val otDefaultWeekend = MutableStateFlow<Double?>(null)
    private val otDefaultBefore = MutableStateFlow<Double?>(null)
    private val otDefaultAfter = MutableStateFlow<Double?>(null)
    private val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    private val userEmail = MutableStateFlow<String?>(null)
    private val settingsSubScreen = MutableStateFlow("main")

    init {
        val cachedScheduleApplied = remoteSchedule.applyCached()
        if (cachedScheduleApplied) scheduleVersion.value++
        viewModelScope.launch {
            val remoteScheduleUpdated = remoteSchedule.refresh()
            if (remoteScheduleUpdated) scheduleVersion.value++
            if (cachedScheduleApplied || remoteScheduleUpdated) {
                com.grafik.widget.WidgetUpdateHelper.updateAllWidgets(getApplication())
            }
        }
        @Suppress("DEPRECATION")
        viewModelScope.launch {
            val account = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(getApplication())
            userEmail.value = account?.email
        }
    }

    data class Nav(val view: AppView, val year: Int, val month: Int, val day: Int?)

    private data class OtUi(val enabled: Boolean, val before: Double?, val after: Double?, val weekend: Double?)
    private data class EditUi(val yearMode: Boolean, val editMode: Boolean, val brush: String?, val ot: OtUi)

    private val nav: Flow<Nav> = combine(view, year, month, selectedDay) { v, y, m, d ->
        Nav(v, y, m, d)
    }

    val state: StateFlow<UiState> = combine(
        combine(repo.selectedBrigade, repo.personalData, repo.language) { b, p, l -> Triple(b, p, l) },
        nav,
        vacationWarning,
        combine(
            combine(isYearMode, isEditMode, editBrush) { y, e, b -> Triple(y, e, b) },
            combine(isOvertimeEditMode, otDefaultBefore, otDefaultAfter, otDefaultWeekend) { o, b, a, w -> OtUi(o, b, a, w) }
        ) { (y, e, b), ot -> EditUi(y, e, b, ot) },
        combine(themeMode, userEmail, settingsSubScreen, scheduleVersion) { t, e, s, _ -> Triple(t, e, s) }
    ) { basic, n, warn, yrEdit, extra ->
        val (brigade, personal, language) = basic
        val (yrMode, edit, brush, ot) = yrEdit
        val (thm, email, subScreen) = extra
        UiState(
            brigade = brigade,
            personal = personal,
            language = language,
            view = n.view,
            year = n.year,
            month = n.month,
            selectedDay = n.day,
            vacationWarning = warn,
            isYearMode = yrMode,
            isEditMode = edit,
            editBrush = brush,
            isOvertimeEditMode = ot.enabled,
            otDefaultWeekend = ot.weekend,
            otDefaultBefore = ot.before,
            otDefaultAfter = ot.after,
            themeMode = thm,
            userEmail = email,
            settingsSubScreen = subScreen
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private var noteJob: Job? = null

    fun setView(v: AppView) {
        view.value = v
    }

    fun setBrigade(b: Brigade) {
        viewModelScope.launch { repo.setBrigade(b) }
    }

    fun setLanguage(l: String) {
        viewModelScope.launch { repo.setLanguage(l) }
    }

    fun toggleYearMode() {
        isYearMode.value = !isYearMode.value
    }

    /** Enter shift edit mode (paint brush for shifts). Exits overtime edit mode. */
    fun enterEditMode() {
        isOvertimeEditMode.value = false
        isEditMode.value = true
        editBrush.value = null
    }

    /** Enter overtime edit mode for the selected day. Exits shift edit mode and loads that day's overtime. */
    fun enterOvertimeEditMode() {
        isEditMode.value = false
        isOvertimeEditMode.value = true
        val day = selectedDay.value
        if (day != null) {
            loadOvertimeForDay(day)
        } else {
            otDefaultBefore.value = null
            otDefaultAfter.value = null
            otDefaultWeekend.value = null
        }
    }

    /** Exit edit mode via the palette's Done button; also clears the paint brush. */
    fun finishEditMode() {
        isEditMode.value = false
        editBrush.value = null
    }

    /** Save the current overtime editor values to the selected day and exit overtime edit mode. */
    fun finishOvertimeEditMode() {
        val day = selectedDay.value
        if (day == null) {
            isOvertimeEditMode.value = false
            return
        }
        viewModelScope.launch {
            val s = state.value
            val factoryFree = ScheduleEngine.factoryShift(s.year, s.month, day, s.brigade) == com.grafik.domain.ShiftType.FREE
            val scheduledWorking = ScheduleEngine.scheduledShift(s.personal, s.year, s.month, day, s.brigade).isWorking
            val weekendOnly = factoryFree && !scheduledWorking
            val before = otDefaultBefore.value
            val after = otDefaultAfter.value
            val weekend = otDefaultWeekend.value
            val valid = if (weekendOnly) {
                OvertimeCalculator.isValidWeekendHours(weekend)
            } else {
                OvertimeCalculator.isValidBeforeAfterHours(before) &&
                    OvertimeCalculator.isValidBeforeAfterHours(after)
            }
            if (!valid) {
                _syncEvents.emit(SyncEvent.ShowMessage("overtimeInvalid"))
                return@launch
            }
            val entry = if (weekendOnly) {
                OvertimeEntry(weekendHours = weekend)
            } else {
                OvertimeEntry(before, after)
            }
            repo.setOvertime(s.year, s.month, day, s.brigade, entry.takeIf { it.hasAny })
            isOvertimeEditMode.value = false
        }
    }

    /** Select the shift code used by the paint brush: "R"/"P"/"N", "" (day off), "U" (vacation) or "RESET". */
    fun setEditBrush(code: String?) {
        editBrush.value = code
    }

    /** Set the "before" hours for the day being edited, or null to leave empty. */
    fun setOtDefaultBefore(h: Double?) {
        otDefaultBefore.value = h
    }

    /** Set the "after" hours for the day being edited, or null to leave empty. */
    fun setOtDefaultAfter(h: Double?) {
        otDefaultAfter.value = h
    }

    /** Set hours worked on a factory-free day without adding a full shift. */
    fun setOtDefaultWeekend(h: Double?) {
        otDefaultWeekend.value = h
    }

    /** In edit mode, apply the currently selected brush to a day. If no brush is selected, just select the day. */
    fun paintDay(day: Int) {
        if (!isEditMode.value) return
        val brush = editBrush.value
        if (brush == null) {
            selectedDay.value = day
            return
        }
        if (brush == "U") {
            toggleVacation(day)
            selectedDay.value = day
            return
        }
        viewModelScope.launch {
            val s = state.value
            val code = when (brush) {
                "R", "P", "N", "" -> brush
                "RESET" -> null
                else -> return@launch
            }
            repo.setCustomShift(s.year, s.month, day, s.brigade, code)
            clearWeekendHours(s, day)
            selectedDay.value = day
        }
    }

    /** In overtime edit mode, select a day and load its existing overtime into the editor. */
    fun selectDayForOvertime(day: Int) {
        selectedDay.value = day
        loadOvertimeForDay(day)
    }

    /** Load the selected day's existing overtime into the overtime editor fields. */
    private fun loadOvertimeForDay(day: Int) {
        val s = state.value
        val info = ScheduleEngine.dayInfo(s.personal, s.year, s.month, day, s.brigade)
        val ot = info.overtime
        otDefaultBefore.value = ot?.beforeHours
        otDefaultAfter.value = ot?.afterHours
        otDefaultWeekend.value = ot?.weekendHours
    }

    // --- Google Drive Sync ---
    fun startSignIn() {
        viewModelScope.launch { _syncEvents.emit(SyncEvent.LaunchSignIn) }
    }

    @Suppress("DEPRECATION")
    fun handleSignInResult(account: com.google.android.gms.auth.api.signin.GoogleSignInAccount?, error: String? = null) {
        viewModelScope.launch {
            if (account != null) {
                userEmail.value = account.email
                _syncEvents.emit(SyncEvent.ShowMessage("syncSuccess"))
            } else {
                _syncEvents.emit(SyncEvent.ShowMessage("syncError", error))
            }
        }
    }

    @Suppress("DEPRECATION")
    fun signOut() {
        viewModelScope.launch {
            val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN).build()
            val client = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(getApplication(), gso)
            client.signOut().addOnCompleteListener {
                userEmail.value = null
                viewModelScope.launch { _syncEvents.emit(SyncEvent.ShowMessage("signOutSuccess")) }
            }
        }
    }

    fun backupToDrive() {
        viewModelScope.launch {
            val success = runCatching {
                val json = repo.getRawJson() ?: return@launch
                driveSync.backup(json)
            }.getOrDefault(false)
            _syncEvents.emit(SyncEvent.ShowMessage(if (success) "syncSuccess" else "syncError"))
        }
    }

    fun restoreFromDrive() {
        viewModelScope.launch {
            val success = runCatching {
                val json = driveSync.restore() ?: return@runCatching false
                repo.restoreFromJson(json)
                true
            }.getOrDefault(false)
            _syncEvents.emit(SyncEvent.ShowMessage(if (success) "syncSuccess" else "syncError"))
        }
    }

    fun setThemeMode(m: ThemeMode) {
        themeMode.value = m
    }

    fun setSettingsSubScreen(screen: String) {
        settingsSubScreen.value = screen
    }

    fun prevMonth() {
        if (month.value == 1) {
            month.value = 12
            year.value--
        } else {
            month.value--
        }
    }

    fun nextMonth() {
        if (month.value == 12) {
            month.value = 1
            year.value++
        } else {
            month.value++
        }
    }

    fun selectDay(day: Int) {
        selectedDay.value = day
        vacationWarning.value = null
    }

    fun toggleVacation(day: Int) {
        viewModelScope.launch {
            val s = state.value
            if (ScheduleEngine.wouldExceedVacationLimit(s.personal, s.year, s.month, day, s.brigade)) {
                vacationWarning.value = "limit"
                delay(2000.milliseconds)
                if (vacationWarning.value == "limit") vacationWarning.value = null
            } else {
                repo.toggleVacation(s.year, s.month, day, s.brigade)
            }
        }
    }

    fun setVacationLimit(limit: Int) {
        viewModelScope.launch { repo.setVacationLimit(state.value.brigade, limit) }
    }

    fun setVacationPreUsed(days: Int) {
        viewModelScope.launch { repo.setVacationPreUsed(state.value.brigade, days) }
    }

    fun onNoteChanged(day: Int, text: String) {
        noteJob?.cancel()
        noteJob = viewModelScope.launch {
            delay(500.milliseconds)
            repo.setNote(state.value.year, state.value.month, day, text)
        }
    }

    fun setOvertime(day: Int, before: Double?, after: Double?, weekend: Double?) {
        viewModelScope.launch {
            val entry = OvertimeEntry(before, after, weekend)
            repo.setOvertime(state.value.year, state.value.month, day, state.value.brigade, entry.takeIf { it.hasAny })
        }
    }

    fun cycleCustomShift(day: Int) {
        viewModelScope.launch {
            val s = state.value
            val current = ScheduleEngine.effectiveShift(s.personal, s.year, s.month, day, s.brigade)
            val codes = listOf("R", "P", "N", "")
            val idx = codes.indexOf(current.code)
            val next = codes[(idx + 1) % codes.size]
            repo.setCustomShift(s.year, s.month, day, s.brigade, if (next.isEmpty()) null else next)
            clearWeekendHours(s, day)
        }
    }

    /** Set a specific shift code ("R"/"P"/"N") for the day, or null to reset to factory. */
    fun setCustomShift(day: Int, code: String?) {
        viewModelScope.launch {
            val s = state.value
            repo.setCustomShift(s.year, s.month, day, s.brigade, code)
            clearWeekendHours(s, day)
        }
    }

    private suspend fun clearWeekendHours(s: UiState, day: Int) {
        val overtime = s.personal.overtimes[otKey(s.year, s.month, day, s.brigade.id)]
        if ((overtime?.weekendHours ?: 0.0) > 0.0) {
            val remaining = OvertimeEntry(overtime?.beforeHours, overtime?.afterHours)
            repo.setOvertime(s.year, s.month, day, s.brigade, remaining.takeIf { it.hasAny })
        }
    }

    fun setCountry(country: String) {
        viewModelScope.launch { repo.setCountry(country) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setNotificationsEnabled(enabled) }
    }

    fun setNotifyLeadHours(hours: Int) {
        viewModelScope.launch { repo.setNotifyLeadHours(hours) }
    }

    fun setNotificationSound(sound: String) {
        viewModelScope.launch {
            repo.setNotificationSound(sound)
            com.grafik.notify.ShiftNotifier.ensureChannel(
                getApplication(),
                sound,
                state.value.personal.notificationVibration,
            )
        }
    }

    fun setNotificationVibration(vibrate: Boolean) {
        viewModelScope.launch {
            repo.setNotificationVibration(vibrate)
            com.grafik.notify.ShiftNotifier.ensureChannel(
                getApplication(),
                state.value.personal.notificationSound,
                vibrate,
            )
        }
    }

    fun setMyBrigade(id: String) {
        viewModelScope.launch { repo.setMyBrigade(id) }
    }

    fun setCellSkin(skin: String) {
        viewModelScope.launch { repo.setCellSkin(skin) }
    }

    fun setCellOpacity(opacity: Float) {
        viewModelScope.launch { repo.setCellOpacity(opacity) }
    }

    fun setPrivacyMode(enabled: Boolean) {
        viewModelScope.launch { repo.setPrivacyMode(enabled) }
    }

    fun setShiftColor(code: String, hex: Long) {
        viewModelScope.launch { repo.setShiftColor(code, hex) }
    }

    fun resetColors() {
        viewModelScope.launch { repo.resetColors() }
    }
}
