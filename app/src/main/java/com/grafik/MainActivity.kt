package com.grafik

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grafik.domain.AppView
import com.grafik.domain.Brigade
import com.grafik.notify.ShiftNotifier
import com.grafik.ui.GrafikViewModel
import com.grafik.ui.ThemeMode
import com.grafik.ui.screens.DashboardScreen
import com.grafik.ui.screens.FaqScreen
import com.grafik.ui.screens.MonthScreen
import com.grafik.ui.screens.SettingsScreen
import com.grafik.ui.screens.TableScreen
import com.grafik.ui.share.ShareLinkBuilder
import com.grafik.ui.export.SchedulePrintHtml
import com.grafik.domain.export.IcsExporter
import com.grafik.ui.theme.GrafikTheme
import com.grafik.util.I18n
import com.grafik.widget.publishWidgetPreviews
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GrafikViewModel = viewModel()
            val state by vm.state.collectAsState()
            
            GrafikTheme(
                darkTheme = when(state.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                }
            ) {
                GrafikApp(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrafikApp(vm: GrafikViewModel) {
    val state by vm.state.collectAsState()
    val lang = state.language
    val context = LocalContext.current
    var drawerOpen by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showEditChoice by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    val icsLauncher = rememberLauncherForActivityResult(CreateDocument("text/calendar")) { uri ->
        if (uri != null) {
            val ics = IcsExporter.build(state.personal, state.year, state.brigade)
            runCatching {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("Unable to open export destination")
                output.bufferedWriter(Charsets.UTF_8).use { it.write(ics) }
            }.onSuccess {
                android.widget.Toast.makeText(context, I18n.t(lang, "exportSuccess"), android.widget.Toast.LENGTH_LONG).show()
            }.onFailure {
                android.widget.Toast.makeText(context, I18n.t(lang, "exportFailed"), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    val driveSync = remember { com.grafik.sync.GoogleDriveService(context) }
    @Suppress("DEPRECATION")
    val signInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            vm.handleSignInResult(account)
        } catch (e: com.google.android.gms.common.api.ApiException) {
            vm.handleSignInResult(null, "Code: ${e.statusCode}")
        } catch (e: Exception) {
            vm.handleSignInResult(null, e.message)
        }
    }

    LaunchedEffect(vm.syncEvents) {
        vm.syncEvents.collect { event ->
            when (event) {
                is GrafikViewModel.SyncEvent.LaunchSignIn -> {
                    signInLauncher.launch(driveSync.getSignInIntent())
                }
                is GrafikViewModel.SyncEvent.ShowMessage -> {
                    val text = if (event.extra != null) "${I18n.t(lang, event.key)} (${event.extra})" 
                               else I18n.t(lang, event.key)
                    android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        ShiftNotifier.schedulePeriodic(context)
        // Publish generated widget previews (Android 15+) so the widget picker renders the real
        // Glance layout instead of the static previewImage vector fallback.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            publishWidgetPreviews(context)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        val titleKey = when {
                            state.view == AppView.DASHBOARD -> "dashboard"
                            state.view == AppView.MONTH -> "month"
                            state.view == AppView.TABLE -> "table"
                            state.view == AppView.FAQ -> "faq"
                            state.view == AppView.SETTINGS -> {
                                when(state.settingsSubScreen) {
                                    "colors" -> "cellColors"
                                    "skin" -> "cellSkin"
                                    "vacation" -> "vacation"
                                    "notifications" -> "notifications"
                                    "privacy" -> "privacyMode"
                                    "language" -> "language"
                                    "myBrigade" -> "myBrigade"
                                    "country" -> "country"
                                    "cloud" -> "cloudSync"
                                    "updates" -> "appUpdates"
                                    else -> "settings"
                                }
                            }
                            else -> "appName"
                        }
                        Text(
                            I18n.t(lang, titleKey),
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = {
                                val next = when (lang) {
                                    "uk" -> "en"
                                    "en" -> "pl"
                                    else -> "uk"
                                }
                                vm.setLanguage(next)
                            }) {
                                val info = when(lang) {
                                    "uk" -> "🇺🇦 UK"
                                    "en" -> "🇺🇸 EN"
                                    "pl" -> "🇵🇱 PL"
                                    else -> ""
                                }
                                Text(info, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = {
                                val next = when(state.themeMode) {
                                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.SYSTEM
                                }
                                vm.setThemeMode(next)
                            }) {
                                Text(when(state.themeMode) {
                                    ThemeMode.LIGHT -> "☀️"
                                    ThemeMode.DARK -> "🌙"
                                    else -> "🌗"
                                })
                            }
                        }
                    },
                    actions = {
                        val isMainView = state.view in listOf(AppView.DASHBOARD, AppView.MONTH, AppView.TABLE)

                        if (isMainView) {
                            if (state.view == AppView.MONTH) {
                                val anyEdit = state.isEditMode || state.isOvertimeEditMode
                                IconButton(onClick = {
                                    when {
                                        state.isEditMode -> vm.finishEditMode()
                                        state.isOvertimeEditMode -> vm.finishOvertimeEditMode()
                                        else -> showEditChoice = true
                                    }
                                }) {
                                    Icon(
                                        imageVector = if (anyEdit) Icons.Default.Done else Icons.Default.Edit,
                                        contentDescription = if (anyEdit) I18n.t(lang, "exitEditMode") else I18n.t(lang, "enterEditMode"),
                                    )
                                }
                            }
                            IconButton(onClick = { drawerOpen = true }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu")
                            }
                        } else {
                            IconButton(onClick = {
                                vm.setView(AppView.DASHBOARD)
                            }) {
                                Icon(Icons.Default.Close, contentDescription = I18n.t(lang, "close"))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = state.view == AppView.DASHBOARD,
                        onClick = { vm.setView(AppView.DASHBOARD) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text(I18n.t(lang, "dashboard")) },
                    )
                    NavigationBarItem(
                        selected = state.view == AppView.MONTH,
                        onClick = { vm.setView(AppView.MONTH) },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        label = { Text(I18n.t(lang, "month")) },
                    )
                    NavigationBarItem(
                        selected = state.view == AppView.TABLE,
                        onClick = { vm.setView(AppView.TABLE) },
                        icon = { Icon(Icons.Default.TableRows, contentDescription = null) },
                        label = { Text(I18n.t(lang, "table")) },
                    )
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (state.view in listOf(AppView.DASHBOARD, AppView.MONTH, AppView.TABLE)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BrigadePicker(
                            selected = state.brigade,
                            onSelect = { vm.setBrigade(it) },
                            modifier = Modifier.weight(1f)
                        )
                        if (state.view == AppView.MONTH || state.view == AppView.TABLE) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
                                Text(I18n.t(lang, "year"), style = MaterialTheme.typography.labelSmall)
                                Switch(
                                    checked = state.isYearMode,
                                    onCheckedChange = { vm.toggleYearMode() },
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }
                when (state.view) {
                    AppView.DASHBOARD -> DashboardScreen(state)
                    AppView.MONTH -> MonthScreen(state, vm)
                    AppView.TABLE -> TableScreen(state)
                    AppView.FAQ -> FaqScreen(state)
                    AppView.SETTINGS -> SettingsScreen(state, vm)
                }
            }
        }

        // Scrim behind the drawer
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { drawerOpen = false }
            )
        }

        // Drawer that slides in from the right side
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            ModalDrawerSheet(modifier = Modifier.fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(I18n.t(lang, "appName"), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { drawerOpen = false }) {
                        Icon(Icons.Default.Close, contentDescription = I18n.t(lang, "close"))
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                
                NavigationDrawerItem(
                    label = { Text(I18n.t(lang, "cloudSync")) },
                    selected = state.view == AppView.SETTINGS && state.settingsSubScreen == "cloud",
                    onClick = { vm.setView(AppView.SETTINGS); vm.setSettingsSubScreen("cloud"); drawerOpen = false },
                    icon = { Icon(Icons.Default.Cloud, null) }
                )
                NavigationDrawerItem(
                    label = { Text(I18n.t(lang, "settings")) },
                    selected = state.view == AppView.SETTINGS && state.settingsSubScreen == "main",
                    onClick = { vm.setView(AppView.SETTINGS); vm.setSettingsSubScreen("main"); drawerOpen = false },
                    icon = { Icon(Icons.Default.Settings, null) }
                )
                NavigationDrawerItem(
                    label = { Text(I18n.t(lang, "faq")) },
                    selected = state.view == AppView.FAQ,
                    onClick = { vm.setView(AppView.FAQ); drawerOpen = false },
                    icon = { Icon(Icons.Default.QuestionMark, null) }
                )
                NavigationDrawerItem(
                    label = { Text(I18n.t(lang, "shareCenterTitle")) },
                    selected = false,
                    onClick = { showShareDialog = true; drawerOpen = false },
                    icon = { Icon(Icons.Default.Share, null) }
                )
                NavigationDrawerItem(
                    label = { Text(I18n.t(lang, "exportCenterTitle")) },
                    selected = false,
                    onClick = { showExportDialog = true; drawerOpen = false },
                    icon = { Icon(Icons.Default.FileDownload, null) }
                )
            }
        }
    }

    if (showEditChoice) {
        EditModeChooserDialog(
            lang = lang,
            onEditShifts = { vm.enterEditMode(); showEditChoice = false },
            onEditOvertime = { vm.enterOvertimeEditMode(); showEditChoice = false },
            onDismiss = { showEditChoice = false },
        )
    }

    if (showShareDialog) {
        ShareAppDialog(state, onDismiss = { showShareDialog = false })
    }
    if (showExportDialog) {
        ExportCenterDialog(
            state = state,
            onExportIcs = {
                showExportDialog = false
                icsLauncher.launch("planzmian_${state.brigade.id}_${state.year}.ics")
            },
            onPrint = {
                showExportDialog = false
                printCurrentSchedule(context, state)
            },
            onDismiss = { showExportDialog = false },
        )
    }
}

@Composable
private fun EditModeChooserDialog(
    lang: String,
    onEditShifts: () -> Unit,
    onEditOvertime: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t(lang, "editMode")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEditShifts,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Schedule, null)
                    Spacer(Modifier.width(6.dp))
                    Text(I18n.t(lang, "editShifts"))
                }
                Button(
                    onClick = onEditOvertime,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Timer, null)
                    Spacer(Modifier.width(6.dp))
                    Text(I18n.t(lang, "editOvertime"))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onPrint) { Text(I18n.t(lang, "printCurrentTitle")) }
                TextButton(onClick = onDismiss) { Text(I18n.t(lang, "close")) }
            }
        },
    )
}


private fun printCurrentSchedule(context: Context, state: com.grafik.ui.UiState) {
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.isVerticalScrollBarEnabled = false
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            runCatching {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val jobName = "PlanZmian_${state.year}"
                val adapter = view.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    adapter,
                    PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build(),
                )
            }.onFailure {
                android.widget.Toast.makeText(
                    context,
                    I18n.t(state.language, "printFailed"),
                    android.widget.Toast.LENGTH_LONG,
                ).show()
            }
        }
    }
    webView.loadDataWithBaseURL(
        null,
        SchedulePrintHtml.build(state),
        "text/html",
        "UTF-8",
        null,
    )
}

@Composable
fun ExportCenterDialog(
    state: com.grafik.ui.UiState,
    onExportIcs: () -> Unit,
    onPrint: () -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = state.language
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t(lang, "exportCenterTitle")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(I18n.t(lang, "exportIcsDesc"))
                Text(
                    "${I18n.t(lang, "brigade")} ${state.brigade.id} · ${state.year}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(I18n.t(lang, "printCurrentDesc"))
            }
        },
        confirmButton = {
            Button(onClick = onExportIcs) {
                Text(I18n.t(lang, "exportIcsTitle"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t(lang, "close")) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareAppDialog(state: com.grafik.ui.UiState, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val lang = state.language
    val contextUrl = remember(state.view, state.year, state.month, state.selectedDay, state.brigade, state.isYearMode) {
        ShareLinkBuilder.build(state)
    }
    val appUrl = ShareLinkBuilder.BASE_URL
    var selectedTab by remember { mutableStateOf(1) }
    val qrBitmap = remember(appUrl) { createQrBitmap(appUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t(lang, "shareCenterTitle")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(I18n.t(lang, "shareCurrentView")) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(I18n.t(lang, "shareApplication")) },
                    )
                }

                if (selectedTab == 0) {
                    Text(
                        I18n.t(lang, "shareContextPreview"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(contextUrl, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            copyShareValue(context, contextUrl, lang, "shareLinkCopied", "shareLinkFailed")
                        }) {
                            Text(I18n.t(lang, "shareCopyCurrentLink"))
                        }
                        TextButton(onClick = {
                            shareShareValue(context, contextUrl, lang, I18n.t(lang, "shareCurrentView"))
                        }) {
                            Text(I18n.t(lang, "shareAppShare"))
                        }
                    }
                } else {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = I18n.t(lang, "shareApplication"),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(220.dp)
                                .background(Color.White)
                                .padding(8.dp),
                        )
                    } else {
                        Text(I18n.t(lang, "shareAppQrError"), color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        I18n.t(lang, "shareApplication"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(appUrl, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            copyShareValue(context, appUrl, lang, "shareAppCopied", "shareCopyFailed")
                        }) {
                            Text(I18n.t(lang, "shareCopyAppLink"))
                        }
                        TextButton(onClick = {
                            shareShareValue(context, appUrl, lang, I18n.t(lang, "shareAppText"))
                        }) {
                            Text(I18n.t(lang, "shareAppShare"))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t(lang, "close")) }
        },
    )
}

private fun createQrBitmap(value: String): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 512, 512)
    Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until 512) {
            for (y in 0 until 512) {
                setPixel(
                    x,
                    y,
                    if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
                )
            }
        }
    }
}.getOrNull()

private fun copyShareValue(
    context: Context,
    value: String,
    lang: String,
    successKey: String,
    failureKey: String,
) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("PlanZmian", value))
    }.onSuccess {
        android.widget.Toast.makeText(context, I18n.t(lang, successKey), android.widget.Toast.LENGTH_SHORT).show()
    }.onFailure {
        android.widget.Toast.makeText(context, I18n.t(lang, failureKey), android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun shareShareValue(context: Context, value: String, lang: String, description: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, I18n.t(lang, "appName"))
        putExtra(Intent.EXTRA_TEXT, "$description\n$value")
    }
    context.startActivity(Intent.createChooser(intent, I18n.t(lang, "shareAppShare")))
}

@Composable
private fun BrigadePicker(selected: Brigade, onSelect: (Brigade) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Brigade.entries.forEach { b ->
            FilterChip(
                selected = selected == b,
                onClick = { onSelect(b) },
                label = {
                    Text(
                        b.id,
                        fontWeight = if (selected == b) FontWeight.Bold else FontWeight.Normal,
                    )
                },
            )
        }
    }
}
