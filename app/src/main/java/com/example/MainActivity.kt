package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppLanguage
import com.example.system.RadioInfoLauncher
import com.example.ui.NetLockViewModel
import com.example.ui.components.StatusPill
import com.example.ui.screens.AutomateScreen
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignalScreen
import com.example.ui.theme.NetLockTheme

enum class NetLockTab(
    val labelEn: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    CONTROL("Control", "কন্ট্রোল", Icons.Rounded.CellTower, Icons.Outlined.CellTower, "nav_control"),
    AUTOMATE("Automate", "অটোমেট", Icons.Rounded.AutoMode, Icons.Outlined.AutoMode, "nav_automate"),
    SIGNAL("Signal", "সিগন্যাল", Icons.Rounded.Speed, Icons.Outlined.Speed, "nav_signal"),
    SETTINGS("Settings", "সেটিংস", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NetLockViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            NetLockTheme(themeMode = state.prefs.themeMode) {
                NetLockApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun NetLockApp(viewModel: NetLockViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(NetLockTab.CONTROL) }

    val phonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshSystemState()
        viewModel.showToastMessage(
            if (granted) "Phone state access granted for Dual-SIM telemetry"
            else "Phone state denied — basic network status still works"
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshSystemState()
        viewModel.showToastMessage(
            if (granted) "Notification alerts enabled for timers & app rules"
            else "Notifications disabled — enable in Settings for alerts"
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dismissBanner()
    }

    BackHandler(enabled = currentTab != NetLockTab.CONTROL) {
        currentTab = NetLockTab.CONTROL
    }

    val lang = state.prefs.language
    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                NetLockTopBar(
                    radioBadge = state.telemetry.radioBadge,
                    isValidated = state.telemetry.isInternetValidated,
                    onOpenRadioInfo = { viewModel.openRadioInfoNow() },
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        NetLockTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag(tab.tag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelEn,
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (lang == AppLanguage.BN) tab.labelBn else tab.labelEn,
                                        maxLines = 1,
                                    )
                                },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWide) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Spacer(Modifier.size(12.dp))
                        NetLockTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag(tab.tag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelEn,
                                    )
                                },
                                label = {
                                    Text(if (lang == AppLanguage.BN) tab.labelBn else tab.labelEn)
                                },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Crossfade(
                        targetState = currentTab,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            NetLockTab.CONTROL -> ControlScreen(
                                state = state,
                                onSelectMode = { viewModel.selectNetworkMode(it) },
                                onOpenRadioInfo = { viewModel.openRadioInfoNow() },
                                onResetAuto = { viewModel.resetToAutoMode() },
                                onExtendTimer = { viewModel.extendTimerBy15Minutes() },
                                onCancelTimer = { viewModel.cancelTimer() },
                                onJumpToPing = {
                                    currentTab = NetLockTab.SIGNAL
                                    viewModel.runPingTest()
                                },
                                onJumpToAutomate = { currentTab = NetLockTab.AUTOMATE },
                            )
                            NetLockTab.AUTOMATE -> AutomateScreen(
                                state = state,
                                onStartTimer = { mins, target, revert ->
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !state.permissions.notifications
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.startTimer(mins, target, revert)
                                },
                                onCancelTimer = { viewModel.cancelTimer() },
                                onExtendTimer = { viewModel.extendTimerBy15Minutes() },
                                onToggleMonitor = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !state.permissions.notifications
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.toggleAppMonitor(enable)
                                },
                                onGrantUsageAccess = { RadioInfoLauncher.openUsageAccessSettings(context) },
                                onSaveAppRule = { app, target, revert ->
                                    viewModel.saveAppRule(app, target, revert)
                                },
                                onToggleRule = { pkg, enabled -> viewModel.toggleRuleEnabled(pkg, enabled) },
                                onDeleteRule = { pkg -> viewModel.deleteRule(pkg) },
                                onUpdateSchedule = { enabled, sh, sm, eh, em, night, day ->
                                    viewModel.updateSchedule(enabled, sh, sm, eh, em, night, day)
                                },
                            )
                            NetLockTab.SIGNAL -> SignalScreen(
                                state = state,
                                onRefreshTelemetry = { viewModel.refreshSystemState() },
                                onRequestPhonePermission = {
                                    phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                },
                                onRunPingTest = { viewModel.runPingTest() },
                                onClearHistory = { viewModel.clearHistory() },
                            )
                            NetLockTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onRequestPhonePermission = {
                                    phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                },
                                onRequestNotificationPermission = requestNotifications,
                                onToggleVoLteWarning = { viewModel.setVoLteWarningEnabled(it) },
                                onToggleAutoOpen4636 = { viewModel.setAutoOpenRadioInfo(it) },
                                onSelectTheme = { viewModel.setThemeMode(it) },
                                onSelectLanguage = { viewModel.setLanguage(it) },
                                onShowMessage = { viewModel.showToastMessage(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetLockTopBar(
    radioBadge: String,
    isValidated: Boolean,
    onOpenRadioInfo: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CellTower,
                    contentDescription = "NetLock logo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column {
                Text(
                    text = "NetLock",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            StatusPill(
                text = radioBadge,
                tint = if (isValidated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(2.dp))
            IconButton(
                onClick = onOpenRadioInfo,
                modifier = Modifier.testTag("topbar_open_4636_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open 4636 Radio Info",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
