package com.grafik.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.grafik.domain.Brigade
import com.grafik.notify.ShiftNotifier
import com.grafik.domain.Country
import com.grafik.domain.ShiftType
import com.grafik.ui.GrafikViewModel
import com.grafik.ui.UiState
import com.grafik.util.I18n
import com.grafik.update.UpdateChecker
import com.grafik.update.UpdateCheckResult

@Composable
fun SettingsScreen(state: UiState, vm: GrafikViewModel) {
    val subScreen = state.settingsSubScreen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (subScreen) {
            "main" -> MainSettingsList(state, onNavigate = { vm.setSettingsSubScreen(it) })
            "colors" -> ColorSettings(state, vm)
            "skin" -> SkinSettings(state, vm)
            "vacation" -> VacationSettings(state, vm)
            "notifications" -> NotificationSettings(state, vm)
            "language" -> LanguageSettings(state, vm)
            "myBrigade" -> MyBrigadeSettings(state, vm)
            "country" -> CountrySettings(state, vm)
            "cloud" -> CloudSyncSettings(state, vm)
            "updates" -> AppUpdatesSettings(state.language)
        }
    }
}

@Composable
private fun MainSettingsList(state: UiState, onNavigate: (String) -> Unit) {
    val lang = state.language
    Text(I18n.t(lang, "settings"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp))

    SettingsItem(
        icon = Icons.Default.ColorLens,
        title = I18n.t(lang, "cellColors"),
        subtitle = I18n.t(lang, "cellColorsDesc"),
        onClick = { onNavigate("colors") }
    )
    SettingsItem(
        icon = Icons.Default.Image,
        title = I18n.t(lang, "cellSkin"),
        subtitle = I18n.t(lang, "cellSkinDesc"),
        onClick = { onNavigate("skin") }
    )
    SettingsItem(
        icon = Icons.Default.BeachAccess,
        title = I18n.t(lang, "vacation"),
        subtitle = I18n.t(lang, "vacationLimitDesc"),
        onClick = { onNavigate("vacation") }
    )
    SettingsItem(
        icon = Icons.Default.Notifications,
        title = I18n.t(lang, "notifications"),
        subtitle = I18n.t(lang, "notifyLead"),
        onClick = { onNavigate("notifications") }
    )
    SettingsItem(
        icon = Icons.Default.Badge,
        title = I18n.t(lang, "myBrigade"),
        subtitle = I18n.t(lang, "myBrigadeDesc"),
        onClick = { onNavigate("myBrigade") }
    )
    SettingsItem(
        icon = Icons.Default.Public,
        title = I18n.t(lang, "country"),
        subtitle = Country.fromId(state.personal.country).let { "${it.flag} ${I18n.t(lang, it.labelKey)}" },
        onClick = { onNavigate("country") }
    )
    SettingsItem(
        icon = Icons.Default.Cloud,
        title = I18n.t(lang, "cloudSync"),
        subtitle = I18n.t(lang, "cloudSyncDesc"),
        onClick = { onNavigate("cloud") }
    )
    SettingsItem(
        icon = Icons.Default.CloudDownload,
        title = I18n.t(lang, "appUpdates"),
        subtitle = I18n.t(lang, "appUpdatesDesc"),
        onClick = { onNavigate("updates") }
    )
    SettingsItem(
        icon = Icons.Default.Language,
        title = I18n.t(lang, "language"),
        subtitle = when(state.language) {
            "uk" -> "🇺🇦 Українська"
            "en" -> "🇺🇸 English"
            "pl" -> "🇵🇱 Polski"
            else -> ""
        },
        onClick = { onNavigate("language") }
    )
}

@Composable
private fun SettingsItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
        }
    }
}

@Composable
private fun ColorSettings(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    Text(I18n.t(lang, "personalSettingsSaved"), style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(16.dp))

    var opacity by remember { mutableFloatStateOf(state.personal.cellOpacity) }
    LaunchedEffect(state.personal.cellOpacity) { opacity = state.personal.cellOpacity }

    // Cell fill opacity — affects the FULL_FILL skin on in-app Month & Table screens.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(I18n.t(lang, "cellOpacity"), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("${(opacity * 100).toInt()}%", fontWeight = FontWeight.Bold)
    }
    Text(
        I18n.t(lang, "cellOpacityDesc"),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    )
    Slider(
        value = opacity,
        onValueChange = { opacity = it; vm.setCellOpacity(it) },
        valueRange = 0f..1f,
    )
    Spacer(Modifier.height(8.dp))

    listOf(ShiftType.MORNING, ShiftType.AFTERNOON, ShiftType.NIGHT, ShiftType.VACATION).forEach { type ->
        val label = when(type) {
            ShiftType.MORNING -> "${I18n.t(lang, "morning")} (R)"
            ShiftType.AFTERNOON -> "${I18n.t(lang, "afternoon")} (P)"
            ShiftType.NIGHT -> "${I18n.t(lang, "night")} (N)"
            ShiftType.VACATION -> I18n.t(lang, "vacation")
            else -> ""
        }
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.size(24.dp, 16.dp).background(state.shiftColor(type), RoundedCornerShape(2.dp)))
            }
            Spacer(Modifier.height(8.dp))
            val colors = listOf(
                0xFFF1C40FL, 0xFFF39C12L, 0xFFE67E22L, 0xFFE74C3CL, 0xFFC0392BL,
                0xFF2ECC71L, 0xFF27AE60L, 0xFF1ABC9CL, 0xFF16A085L, 0xFF27AE60L,
                0xFF3498DBL, 0xFF2980B9L, 0xFF9B59B6L, 0xFF8E44ADL, 0xFF34495EL
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                colors.take(8).forEach { hex ->
                    ColorOption(hex, state.personal.customColors[type.code] == hex) { vm.setShiftColor(type.code, hex) }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                colors.drop(8).forEach { hex ->
                    ColorOption(hex, state.personal.customColors[type.code] == hex) { vm.setShiftColor(type.code, hex) }
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    }

    Button(onClick = { vm.resetColors() }, modifier = Modifier.fillMaxWidth()) {
        Text(I18n.t(lang, "resetColors"))
    }
}

@Composable
private fun ColorOption(hex: Long, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(hex))
            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp)) else Modifier)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun SkinSettings(state: UiState, vm: GrafikViewModel) {
    val current = state.personal.cellSkin
    val lang = state.language
    SkinOption(I18n.t(lang, "skinFullFill"), I18n.t(lang, "skinFullFillDesc"), current == "FULL_FILL") { vm.setCellSkin("FULL_FILL") }
    SkinOption(I18n.t(lang, "skinCalmStrip"), I18n.t(lang, "skinCalmStripDesc"), current == "CALM_STRIP") { vm.setCellSkin("CALM_STRIP") }
    SkinOption(I18n.t(lang, "skinColoredOutline"), I18n.t(lang, "skinColoredOutlineDesc"), current == "COLORED_OUTLINE") { vm.setCellSkin("COLORED_OUTLINE") }
}

@Composable
private fun SkinOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun VacationSettings(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    var limitText by remember(state.vacationLimit) { mutableStateOf(state.vacationLimit.toString()) }
    var preUsedText by remember(state.vacationPreUsed) { mutableStateOf(state.vacationPreUsed.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(I18n.t(lang, "vacLimitHint"))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${I18n.t(lang, "daysForBrigade")} ${state.brigade.id}",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = limitText,
                onValueChange = {
                    limitText = it.filter(Char::isDigit)
                    it.toIntOrNull()?.let(vm::setVacationLimit)
                },
                modifier = Modifier.width(88.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                I18n.t(lang, "vacationPreUsed"),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = preUsedText,
                onValueChange = {
                    preUsedText = it.filter(Char::isDigit)
                    it.toIntOrNull()?.let(vm::setVacationPreUsed)
                },
                modifier = Modifier.width(88.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
        Text(
            "${I18n.t(lang, "vacUsed")}: ${state.vacationUsedTotal} / ${state.vacationLimit} · " +
                "${I18n.t(lang, "vacLeft")}: ${state.vacationLeft}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationSettings(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    val context = LocalContext.current
    val selectedSound = state.personal.notificationSound
    val vibrate = state.personal.notificationVibration
    val lifecycleOwner = LocalLifecycleOwner.current
    var canPostNotifications by remember(context) {
        mutableStateOf(ShiftNotifier.canPostNotifications(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canPostNotifications = ShiftNotifier.canPostNotifications(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var permissionAction by remember { mutableStateOf<String?>(null) }

    fun sendTestNotification() {
        ShiftNotifier.show(
            context = context,
            title = I18n.t(lang, "notificationTestTitle"),
            body = I18n.t(lang, "notificationTestBody"),
            id = 3001,
            sound = selectedSound,
            vibrate = vibrate,
            language = lang,
        )
        Toast.makeText(context, I18n.t(lang, "notificationTestSent"), Toast.LENGTH_SHORT).show()
    }

    val permissionLauncher = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        val action = permissionAction
        permissionAction = null
        canPostNotifications = ShiftNotifier.canPostNotifications(context)
        if (granted) {
            when (action) {
                "enable" -> vm.setNotificationsEnabled(true)
                "test" -> sendTestNotification()
            }
        } else {
            if (action == "enable") vm.setNotificationsEnabled(false)
            Toast.makeText(context, I18n.t(lang, "notificationPermissionDenied"), Toast.LENGTH_LONG).show()
        }
    }

    fun runNotificationAction(action: String) {
        if (!ShiftNotifier.hasRuntimePermission(context)) {
            permissionAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (!ShiftNotifier.areAppNotificationsEnabled(context)) {
            if (action == "enable") vm.setNotificationsEnabled(true)
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent)
            return
        }
        if (action == "enable") vm.setNotificationsEnabled(true) else sendTestNotification()
    }

    val tones = remember { mutableStateListOf<ToneItem>() }
    LaunchedEffect(lang) {
        val specials = listOf(
            ToneItem("default", I18n.t(lang, "soundDefault"), Settings.System.DEFAULT_NOTIFICATION_URI),
            ToneItem("silent", I18n.t(lang, "soundSilent"), null),
        )
        val device = withContext(Dispatchers.IO) { loadDeviceTones(context) }
        tones.clear()
        tones.addAll(specials)
        tones.addAll(device)
    }

    val activeRingtone = remember { arrayOfNulls<Ringtone>(1) }
    var playingKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeRingtone[0]?.stop()
            activeRingtone[0] = null
        }
    }

    fun playPreview(item: ToneItem) {
        activeRingtone[0]?.stop()
        activeRingtone[0] = null
        if (playingKey == item.key) {
            playingKey = null
            return
        }
        val uri = item.uri ?: return
        val r = runCatching { RingtoneManager.getRingtone(context, uri) }.getOrNull()
        if (r != null) {
            r.play()
            activeRingtone[0] = r
            playingKey = item.key
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(I18n.t(lang, "enableNotif"), fontWeight = FontWeight.Bold)
        Switch(
            checked = state.personal.notificationsEnabled,
            onCheckedChange = { enabled ->
                if (enabled) runNotificationAction("enable") else vm.setNotificationsEnabled(false)
            },
        )
    }
    if (state.personal.notificationsEnabled && !canPostNotifications) {
        Text(
            I18n.t(lang, "notificationPermissionMissing"),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
        Button(onClick = { runNotificationAction("enable") }) {
            Text(I18n.t(lang, "openNotificationSettings"))
        }
    }
    Button(
        onClick = { runNotificationAction("test") },
        enabled = canPostNotifications,
    ) {
        Text(I18n.t(lang, "notificationTestButton"))
    }

    Text(I18n.t(lang, "notifyLeadTime"), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0, 1, 2, 3).forEach { h ->
            FilterChip(
                selected = state.personal.notifyLeadHours == h,
                onClick = { vm.setNotifyLeadHours(h) },
                label = { Text(if (h == 0) I18n.t(lang, "off") else "${h}h") }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(I18n.t(lang, "notifyVibration"), fontWeight = FontWeight.Bold)
        Switch(checked = vibrate, onCheckedChange = { vm.setNotificationVibration(it) })
    }

    Text(I18n.t(lang, "notifySound"), style = MaterialTheme.typography.titleSmall)
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(tones) { item ->
            val selected = selectedSound == item.key
            Row(
                modifier = Modifier.fillMaxWidth().clickable { vm.setNotificationSound(item.key) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected, onClick = { vm.setNotificationSound(item.key) })
                Text(
                    text = item.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { playPreview(item) }) {
                    Icon(
                        imageVector = if (playingKey == item.key) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (playingKey == item.key) I18n.t(lang, "stop") else I18n.t(lang, "preview"),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun loadDeviceTones(context: Context): List<ToneItem> {
    val result = LinkedHashMap<String, ToneItem>()
    val types = intArrayOf(
        RingtoneManager.TYPE_ALARM,
        RingtoneManager.TYPE_RINGTONE,
        RingtoneManager.TYPE_NOTIFICATION,
    )
    for (type in types) {
        val mgr = RingtoneManager(context)
        mgr.setType(type)
        val cursor = mgr.cursor ?: continue
        try {
            while (cursor.moveToNext()) {
                val pos = cursor.position
                val uri = mgr.getRingtoneUri(pos) ?: continue
                val key = uri.toString()
                if (result.containsKey(key)) continue
                val title = runCatching { mgr.getRingtone(pos)?.getTitle(context) }.getOrNull() ?: key
                result[key] = ToneItem(key, title, uri)
            }
        } finally {
            cursor.close()
        }
    }
    return result.values.toList()
}

private data class ToneItem(val key: String, val title: String, val uri: Uri?)

@Composable
private fun MyBrigadeSettings(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    Text(I18n.t(lang, "myBrigadeDesc"))
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Brigade.entries.forEach { b ->
            FilterChip(
                selected = state.personal.myBrigadeId == b.id,
                onClick = { vm.setMyBrigade(b.id) },
                label = { Text(b.id) }
            )
        }
    }
}

@Composable
private fun CountrySettings(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    Text(I18n.t(lang, "holidays"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Text(
        I18n.t(lang, "country") + " → " + I18n.t(lang, "holidays"),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    )
    Spacer(Modifier.height(12.dp))
    Country.entries.forEach { c ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.setCountry(c.id) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${c.flag} ${I18n.t(lang, c.labelKey)}", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
            if (state.personal.country == c.id) {
                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    }
}

@Composable
private fun LanguageSettings(state: UiState, vm: GrafikViewModel) {
    listOf("uk" to "🇺🇦 Українська", "en" to "🇺🇸 English", "pl" to "🇵🇱 Polski").forEach { (code, name) ->
        Row(
            modifier = Modifier.fillMaxWidth().clickable { vm.setLanguage(code) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, modifier = Modifier.weight(1f), fontWeight = if (state.language == code) FontWeight.Bold else FontWeight.Normal)
            if (state.language == code) {
                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    }
}


@Composable
private fun AppUpdatesSettings(lang: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        }.getOrDefault("?")
    }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UpdateCheckResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${I18n.t(lang, "currentVersion")}: $currentVersion")
        Button(
            onClick = {
                checking = true
                result = null
                scope.launch {
                    result = UpdateChecker.check(context)
                    checking = false
                }
            },
            enabled = !checking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(I18n.t(lang, if (checking) "checkingUpdates" else "checkForUpdates"))
        }

        when (val checked = result) {
            is UpdateCheckResult.Available -> {
                Text(
                    "${I18n.t(lang, "updateAvailable")}: ${checked.version}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (checked.notes.isNotBlank()) {
                    Text(I18n.t(lang, "releaseNotes"), fontWeight = FontWeight.Bold)
                    Text(checked.notes, style = MaterialTheme.typography.bodySmall)
                }
                Text(I18n.t(lang, "updateInstallHint"), style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checked.downloadUrl))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudDownload, null)
                    Spacer(Modifier.width(8.dp))
                    Text(I18n.t(lang, "downloadUpdate"))
                }
            }
            UpdateCheckResult.UpToDate -> Text(I18n.t(lang, "noUpdatesAvailable"))
            UpdateCheckResult.NoRelease -> Text(I18n.t(lang, "noPublishedRelease"))
            UpdateCheckResult.Failed -> Text(
                I18n.t(lang, "updateCheckFailed"),
                color = MaterialTheme.colorScheme.error
            )
            null -> Unit
        }
    }
}

@Composable
private fun CloudSyncSettings(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(I18n.t(lang, "cloudSyncDesc"))
        
        if (state.userEmail == null) {
            Button(
                onClick = { vm.startSignIn() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Cloud, null)
                Spacer(Modifier.width(8.dp))
                Text(I18n.t(lang, "signIn"))
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, null, tint = Color(0xFF2ECC71L))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(state.userEmail, fontWeight = FontWeight.Bold)
                        Text(I18n.t(lang, "total") + ": ${state.personal.myBrigadeId}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.backupToDrive() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudUpload, null)
                    Spacer(Modifier.width(4.dp))
                    Text(I18n.t(lang, "backup"))
                }
                Button(
                    onClick = { vm.restoreFromDrive() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudDownload, null)
                    Spacer(Modifier.width(4.dp))
                    Text(I18n.t(lang, "restore"))
                }
            }

            androidx.compose.material3.TextButton(
                onClick = { vm.signOut() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(I18n.t(lang, "signOut"), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
