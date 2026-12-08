package com.carplay.obd

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carplay.obd.obd.Gt86CockpitTheme
import com.carplay.obd.ui.components.BluetoothPickerDialog
import com.carplay.obd.ui.components.CarPlayDock
import com.carplay.obd.ui.components.CarPlayQuickMenuDialog
import com.carplay.obd.ui.components.CarPlayTopPillNavBar
import com.carplay.obd.ui.components.GaugeCustomizerDialog
import com.carplay.obd.ui.screens.DiagnosticsScreen
import com.carplay.obd.ui.screens.EcoCoachScreen
import com.carplay.obd.ui.screens.Fa20HealthScreen
import com.carplay.obd.ui.screens.GaugesDashboardScreen
import com.carplay.obd.ui.screens.SettingsScreen
import com.carplay.obd.ui.theme.CarPlayObdTheme
import com.carplay.obd.ui.theme.Gt86LiquidGlassBackdrop
import com.carplay.obd.viewmodel.CarPlayTab
import com.carplay.obd.viewmodel.TelemetryViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TelemetryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableImmersiveCarPlayMode()

        setContent {
            CarPlayObdApp(viewModel = viewModel)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveCarPlayMode()
        }
    }

    private fun enableImmersiveCarPlayMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

@Composable
fun CarPlayObdApp(viewModel: TelemetryViewModel) {
    val context = LocalContext.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val ecoState by viewModel.ecoState.collectAsStateWithLifecycle()
    val healthState by viewModel.healthState.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val peaks by viewModel.peaks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val showDevicePicker by viewModel.showDevicePicker.collectAsStateWithLifecycle()
    val showGaugeCustomizer by viewModel.showGaugeCustomizer.collectAsStateWithLifecycle()
    val ecuStatus by viewModel.ecuStatus.collectAsStateWithLifecycle()
    val dtcs by viewModel.dtcs.collectAsStateWithLifecycle()
    val isDtcLoading by viewModel.isDtcLoading.collectAsStateWithLifecycle()
    val dtcFeedback by viewModel.dtcFeedback.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val lastDeviceName by viewModel.lastDeviceName.collectAsStateWithLifecycle()

    var showQuickMenu by remember { mutableStateOf(false) }
    var customizerInitPrimary by remember { mutableStateOf(true) }
    var customizerInitSlot by remember { mutableIntStateOf(0) }

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun checkPermissions(): Boolean = requiredPermissions.all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    var hasBtPermissions by remember { mutableStateOf(checkPermissions()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasBtPermissions = results.values.all { it } || checkPermissions()
        if (hasBtPermissions) {
            viewModel.refreshPairedDevices()
        }
    }

    fun openBluetoothWithPermissionCheck() {
        hasBtPermissions = checkPermissions()
        if (!hasBtPermissions) {
            permissionLauncher.launch(requiredPermissions)
        }
        viewModel.openDevicePicker()
    }

    val isAlertActive = telemetry.rpm >= settings.redlineRpm ||
        (telemetry.hasCoolant && telemetry.coolantTempC >= settings.coolantWarnC) ||
        (telemetry.hasOil && telemetry.oilTempC >= settings.oilWarnC) ||
        (telemetry.hasBattery && (telemetry.batteryVoltage < settings.lowBatteryV || telemetry.batteryVoltage > 15.0f)) ||
        (telemetry.hasIntake && telemetry.intakeTempC >= 55f)

    CarPlayObdTheme(cockpitTheme = settings.cockpitTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            Gt86LiquidGlassBackdrop(
                cockpitTheme = settings.cockpitTheme,
                isAlert = isAlertActive
            )

            Row(modifier = Modifier.fillMaxSize()) {
                // Minimalist Apple CarPlay Left Dock (GT86 -> ECO -> Salute -> 9-square Quick Menu)
                CarPlayDock(
                    selectedTab = selectedTab,
                    connectionState = connectionState,
                    batteryVoltage = telemetry.batteryVoltage,
                    cockpitTheme = settings.cockpitTheme,
                    onTapGt86Home = { viewModel.selectTab(CarPlayTab.GAUGES) },
                    onTapEcoCoach = { viewModel.selectTab(CarPlayTab.ECO) },
                    onTapHealth = { viewModel.selectTab(CarPlayTab.HEALTH) },
                    onOpenBluetoothPicker = ::openBluetoothWithPermissionCheck,
                    onOpenQuickMenu = { showQuickMenu = true }
                )

                // Right Area: Floating CarPlay Top Pill Nav ("Blennay") + Full-Width Active Screen
                Column(modifier = Modifier.weight(1f)) {
                    CarPlayTopPillNavBar(
                        selectedTab = selectedTab,
                        dtcCount = dtcs.size,
                        connectionState = connectionState,
                        pollingHz = telemetry.pollingHz,
                        cockpitTheme = settings.cockpitTheme,
                        onSelectTab = viewModel::selectTab,
                        onOpenBluetoothPicker = ::openBluetoothWithPermissionCheck
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        Crossfade(targetState = selectedTab, label = "gt86_clean_crossfade") { tab ->
                            when (tab) {
                                CarPlayTab.GAUGES -> GaugesDashboardScreen(
                                    telemetry = telemetry,
                                    peaks = peaks,
                                    connectionState = connectionState,
                                    settings = settings,
                                    onOpenCustomizer = { isPrimary, slotIndex ->
                                        customizerInitPrimary = isPrimary
                                        customizerInitSlot = slotIndex
                                        viewModel.openGaugeCustomizer()
                                    }
                                )

                                CarPlayTab.ECO -> EcoCoachScreen(
                                    ecoState = ecoState,
                                    telemetry = telemetry
                                )

                                CarPlayTab.HEALTH -> Fa20HealthScreen(
                                    health = healthState,
                                    telemetry = telemetry,
                                    onOpenDiagnostics = { viewModel.selectTab(CarPlayTab.DIAGNOSTICS) }
                                )

                                CarPlayTab.DIAGNOSTICS -> DiagnosticsScreen(
                                    connectionState = connectionState,
                                    ecuStatus = ecuStatus,
                                    dtcs = dtcs,
                                    isDtcLoading = isDtcLoading,
                                    dtcFeedback = dtcFeedback,
                                    logs = logs,
                                    settings = settings,
                                    onReadDtcs = viewModel::readDtcs,
                                    onClearDtcs = viewModel::clearDtcs,
                                    onSendAtCommand = viewModel::sendManualAtCommand,
                                    onClearLogs = viewModel::clearLogs
                                )

                                CarPlayTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    connectionState = connectionState,
                                    lastDeviceName = lastDeviceName,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onOpenGaugeCustomizer = {
                                        customizerInitPrimary = true
                                        customizerInitSlot = 0
                                        viewModel.openGaugeCustomizer()
                                    },
                                    onOpenBluetoothPicker = ::openBluetoothWithPermissionCheck,
                                    onReconnectLast = {
                                        hasBtPermissions = checkPermissions()
                                        if (!hasBtPermissions) {
                                            permissionLauncher.launch(requiredPermissions)
                                        } else {
                                            viewModel.reconnectLastDevice()
                                        }
                                    },
                                    onStartDemo = viewModel::startDemoMode,
                                    onDisconnect = viewModel::disconnect
                                )
                            }
                        }
                    }
                }
            }

            // 9-Square Quick Menu Dialog (Gauges, BT OBD, GT86 Theme, Picchi)
            if (showQuickMenu) {
                CarPlayQuickMenuDialog(
                    connectionState = connectionState,
                    cockpitTheme = settings.cockpitTheme,
                    onOpenCustomizer = {
                        customizerInitPrimary = true
                        customizerInitSlot = 0
                        viewModel.openGaugeCustomizer()
                    },
                    onOpenBluetoothPicker = ::openBluetoothWithPermissionCheck,
                    onCycleTheme = {
                        val entries = Gt86CockpitTheme.entries
                        val nextIdx = (entries.indexOf(settings.cockpitTheme) + 1) % entries.size
                        viewModel.updateSettings { it.copy(cockpitTheme = entries[nextIdx]) }
                    },
                    onResetPeaks = viewModel::resetPeaks,
                    onDismiss = { showQuickMenu = false }
                )
            }

            if (showGaugeCustomizer) {
                GaugeCustomizerDialog(
                    settings = settings,
                    initialIsPrimary = customizerInitPrimary,
                    initialSlotIndex = customizerInitSlot,
                    onSelectPrimaryMetric = viewModel::setPrimaryGauge,
                    onSelectSecondaryMetric = viewModel::setSecondaryWidget,
                    onResetDefault = viewModel::resetDefaultGauges,
                    onDismiss = viewModel::closeGaugeCustomizer
                )
            }

            if (showDevicePicker) {
                BluetoothPickerDialog(
                    devices = pairedDevices,
                    hasPermissions = hasBtPermissions,
                    isBluetoothEnabled = viewModel.isBluetoothEnabled(),
                    accent = settings.cockpitTheme,
                    onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                    onRefresh = {
                        hasBtPermissions = checkPermissions()
                        viewModel.refreshPairedDevices()
                    },
                    onSelectDevice = { device ->
                        viewModel.connectToDevice(device)
                    },
                    onStartDemoMode = viewModel::startDemoMode,
                    onDismiss = viewModel::closeDevicePicker
                )
            }
        }
    }
}
