package com.example.tikiscanner

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.tikiscanner.ui.components.CustomBottomNavigation
import com.example.tikiscanner.ui.components.TikiSplashOverlay
import com.example.tikiscanner.ui.navigation.TikiRoute
import com.example.tikiscanner.ui.screens.HeatmapScreen
import com.example.tikiscanner.ui.screens.HistoryScreen
import com.example.tikiscanner.ui.screens.HomeScreen
import com.example.tikiscanner.ui.screens.MobileNetworkScreen
import com.example.tikiscanner.ui.screens.ScannerScreen
import com.example.tikiscanner.ui.screens.SettingsScreen
import com.example.tikiscanner.ui.screens.SpeedTestScreen
import com.example.tikiscanner.ui.screens.WifiAnalysisScreen
import com.example.tikiscanner.ui.state.MainViewModel
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiscannerTheme
import com.example.tikiscanner.ui.theme.isThemeDark
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val app = application as TikiscannerApp
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.repository)
            )
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val darkTheme = isThemeDark(preferences.themeMode)

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            TikiscannerTheme(
                themeMode = preferences.themeMode,
                reducedMotion = preferences.reducedMotion
            ) {
                TikiscannerRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun TikiscannerRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val palette = TikiColors.current

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val selectedSessionId by viewModel.selectedSessionId.collectAsStateWithLifecycle()
    val allMeasurements by viewModel.allMeasurements.collectAsStateWithLifecycle()
    val recentMeasurements by viewModel.recentMeasurements.collectAsStateWithLifecycle()
    val speedTestState by viewModel.speedTestState.collectAsStateWithLifecycle()
    val speedTestHistory by viewModel.speedTestHistory.collectAsStateWithLifecycle()

    // Non-blocking branded splash screen while telemetry warms up
    var showBrandedSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1050L)
        showBrandedSplash = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val rfPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val requestRfPermissions = remember {
        {
            val list = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                add(Manifest.permission.READ_PHONE_STATE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.NEARBY_WIFI_DEVICES)
                }
            }.toTypedArray()
            rfPermissionsLauncher.launch(list)
        }
    }

    val requestAllPermissions = remember {
        {
            val list = buildList {
                add(Manifest.permission.CAMERA)
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                add(Manifest.permission.READ_PHONE_STATE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.NEARBY_WIFI_DEVICES)
                }
            }.toTypedArray()
            rfPermissionsLauncher.launch(list)
        }
    }

    val navigateTo: (TikiRoute) -> Unit = remember(navController) {
        { target ->
            if (target in TikiRoute.bottomDestinations) {
                navController.navigate(target.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(target.route) {
                    launchSingleTop = true
                }
            }
        }
    }

    val showBottomBar = !showBrandedSplash &&
        TikiRoute.bottomDestinations.any { it.route == currentRoute }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.deepMidnight)
    ) {
        NavHost(
            navController = navController,
            startDestination = TikiRoute.HOME.route,
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
            popEnterTransition = { fadeIn(animationSpec = tween(220)) },
            popExitTransition = { fadeOut(animationSpec = tween(180)) },
            modifier = Modifier.fillMaxSize()
        ) {
            composable(TikiRoute.HOME.route) {
                HomeScreen(
                    telemetry = telemetry,
                    permissions = permissions,
                    preferences = preferences,
                    recentMeasurements = recentMeasurements,
                    onNavigate = navigateTo,
                    onRequestPermissions = requestRfPermissions
                )
            }
            composable(TikiRoute.SCANNER.route) {
                ScannerScreen(
                    telemetry = telemetry,
                    orientationFlow = viewModel.orientation,
                    permissions = permissions,
                    preferences = preferences,
                    onRequestCameraPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onSavePoint = { label, notes ->
                        viewModel.saveScanPoint(
                            locationLabel = label,
                            mapX = null,
                            mapY = null,
                            isManualPlacement = false,
                            notes = notes
                        )
                    }
                )
            }
            composable(TikiRoute.HEATMAP.route) {
                HeatmapScreen(
                    telemetry = telemetry,
                    sessions = sessions,
                    selectedSessionId = selectedSessionId,
                    allMeasurements = allMeasurements,
                    defaultFloorLayout = preferences.defaultFloorLayout,
                    onSelectSession = viewModel::selectSession,
                    onCreateSession = viewModel::createSession,
                    onPlaceManualPoint = { label, nx, ny ->
                        viewModel.saveScanPoint(
                            locationLabel = label,
                            mapX = nx,
                            mapY = ny,
                            isManualPlacement = true
                        )
                    },
                    onAssignMeasurementCoordinates = viewModel::assignMeasurementCoordinates,
                    onDeleteMeasurement = viewModel::deleteMeasurement
                )
            }
            composable(TikiRoute.HISTORY.route) {
                HistoryScreen(
                    sessions = sessions,
                    measurements = allMeasurements,
                    onDeleteMeasurement = viewModel::deleteMeasurement,
                    onDeleteSession = viewModel::deleteSession
                )
            }
            composable(TikiRoute.WIFI_ANALYSIS.route) {
                WifiAnalysisScreen(
                    telemetry = telemetry,
                    onBack = { navController.popBackStack() },
                    onRequestPermissions = requestRfPermissions
                )
            }
            composable(TikiRoute.MOBILE_NETWORK.route) {
                MobileNetworkScreen(
                    telemetry = telemetry,
                    onBack = { navController.popBackStack() },
                    onRequestPermissions = requestRfPermissions
                )
            }
            composable(TikiRoute.SPEED_TEST.route) {
                SpeedTestScreen(
                    speedTestState = speedTestState,
                    telemetry = telemetry,
                    history = speedTestHistory,
                    onStartTest = viewModel::startSpeedTest,
                    onCancelTest = viewModel::cancelSpeedTest,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TikiRoute.SETTINGS.route) {
                SettingsScreen(
                    preferences = preferences,
                    permissions = permissions,
                    onBack = { navController.popBackStack() },
                    onSetOperatorAlias = viewModel::setOperatorAlias,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetScanIntervalMs = viewModel::setScanIntervalMs,
                    onSetReducedMotion = viewModel::setReducedMotion,
                    onSetCameraReticleGrid = viewModel::setCameraReticleGrid,
                    onSetPreferBackCamera = viewModel::setPreferBackCamera,
                    onSetAutoTriggerWifiScan = viewModel::setAutoTriggerWifiScan,
                    onSetDefaultFloorLayout = viewModel::setDefaultFloorLayout,
                    onRequestPermissions = requestAllPermissions,
                    onClearAllRecords = viewModel::clearAllRecords
                )
            }
        }

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            CustomBottomNavigation(
                currentRoute = currentRoute,
                onNavigate = navigateTo
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 58.dp, start = 20.dp, end = 20.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(16.dp),
                containerColor = palette.secondaryBackground,
                contentColor = palette.textPrimary
            ) {
                Text(
                    text = data.visuals.message,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        TikiSplashOverlay(visible = showBrandedSplash)
    }
}
