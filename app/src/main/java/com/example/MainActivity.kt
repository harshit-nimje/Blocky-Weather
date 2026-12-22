package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.RefreshRateMode
import com.example.domain.model.WeatherConditionType
import com.example.gl.PixelGridController
import com.example.gl.PixelGridSurfaceView
import com.example.ui.WeatherViewModel
import com.example.ui.components.LocalReduceMotion
import com.example.ui.screens.DisplayRefreshCapabilities
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StationSelectorSheet
import com.example.ui.screens.WeatherDashboardScreen
import com.example.ui.theme.GridcastTheme
import com.example.ui.theme.LocalGridcastTokens
import com.example.util.BlockyNotificationManager

class MainActivity : ComponentActivity() {
  private val weatherViewModel: WeatherViewModel by viewModels {
    val app = application as GridcastApplication
    WeatherViewModel.Factory(
      repository = app.weatherRepository,
      preferencesRepository = app.preferencesRepository,
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { GridcastRoot(viewModel = weatherViewModel) }
  }
}

@Composable
private fun GridcastRoot(viewModel: WeatherViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val view = LocalView.current

  val isDarkMode = uiState.settings.isDarkMode
  val useDynamicTheme = uiState.settings.useDynamicTheme
  val useSolarDayNightTheme = uiState.settings.useSolarDayNightTheme
  val refreshRateMode = uiState.settings.refreshRateMode

  val liveCondition =
    uiState.forecast?.condition ?: WeatherConditionType.PARTLY_CLOUDY
  val livePrecipMm = uiState.forecast?.precipitationMm ?: 0.0
  val livePrecipProb =
    uiState.forecast?.hourly?.firstOrNull()?.precipProbPercent ?: 0
  val liveWindKmh = uiState.forecast?.windSpeedKmh ?: 0.0
  val liveIsDay = uiState.forecast?.isDay ?: true

  val effectiveDarkMode =
    if (useSolarDayNightTheme) {
      !liveIsDay
    } else {
      isDarkMode
    }

  var systemPowerSave by remember(context) { mutableStateOf(isPowerSaveOn(context)) }
  val effectiveEcoMode =
    (refreshRateMode == RefreshRateMode.BATTERY_SAVER) || systemPowerSave

  // Inspect hardware display modes for Default / Peak / Battery Saver refresh rate control
  val displayModeResolution =
    remember(context) {
      resolveDisplayRefreshModes(context)
    }

  LaunchedEffect(refreshRateMode, displayModeResolution) {
    val activity = view.context as? Activity ?: return@LaunchedEffect
    val window = activity.window ?: return@LaunchedEffect
    val params = window.attributes
    val desiredModeId =
      when (refreshRateMode) {
        RefreshRateMode.DEFAULT -> 0 // Let system adaptive VRR choose automatically
        RefreshRateMode.PEAK -> displayModeResolution.peakModeId
        RefreshRateMode.BATTERY_SAVER -> displayModeResolution.minModeId
      }
    if (params.preferredDisplayModeId != desiredModeId) {
      params.preferredDisplayModeId = desiredModeId
      window.attributes = params
    }
  }

  val targetGlFrameRateHz =
    when {
      effectiveEcoMode -> displayModeResolution.capabilities.minHz.coerceAtMost(30f)
      refreshRateMode == RefreshRateMode.PEAK -> displayModeResolution.capabilities.peakHz
      else -> 0f
    }

  val gridController = remember { PixelGridController() }
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasNotificationPermission by
    remember(context) {
      mutableStateOf(BlockyNotificationManager.hasNotificationPermission(context))
    }

  val initialPermissionsLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
      viewModel.markInitialPermissionsPrompted()
      hasNotificationPermission = BlockyNotificationManager.hasNotificationPermission(context)
      viewModel.refreshNotificationState()
      val locationGranted =
        results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
          viewModel.hasCoarseLocationPermission()
      if (locationGranted) {
        viewModel.useCurrentCoarseLocation()
      }
    }

  LaunchedEffect(uiState.settingsLoaded, uiState.settings.hasPromptedInitialPermissions) {
    if (uiState.settingsLoaded && !uiState.settings.hasPromptedInitialPermissions) {
      val missingPermissions = buildList {
        if (!viewModel.hasCoarseLocationPermission()) {
          add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BlockyNotificationManager.hasNotificationPermission(context)
        ) {
          add(Manifest.permission.POST_NOTIFICATIONS)
        }
      }
      if (missingPermissions.isNotEmpty()) {
        initialPermissionsLauncher.launch(missingPermissions.toTypedArray())
      } else {
        viewModel.markInitialPermissionsPrompted()
        viewModel.refreshNotificationState()
      }
    }
  }

  DisposableEffect(context, lifecycleOwner, viewModel) {
    val resumeObserver = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = BlockyNotificationManager.hasNotificationPermission(context)
        systemPowerSave = isPowerSaveOn(context)
        viewModel.refreshNotificationState()
      }
    }
    lifecycleOwner.lifecycle.addObserver(resumeObserver)
    onDispose { lifecycleOwner.lifecycle.removeObserver(resumeObserver) }
  }

  var lastCompletedSyncSeq by remember { mutableIntStateOf(uiState.syncCompletedSeq) }
  LaunchedEffect(uiState.syncCompletedSeq) {
    if (uiState.syncCompletedSeq > lastCompletedSyncSeq) {
      lastCompletedSyncSeq = uiState.syncCompletedSeq
      gridController.triggerPostSyncWave()
    }
  }

  // Gravity alone gives the tilt angle; the backdrop does not need gyroscope-rate updates.
  val tiltEnabled = !effectiveEcoMode && !uiState.settings.reduceAnimations
  DisposableEffect(context, lifecycleOwner, gridController, tiltEnabled) {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val tiltSensor =
      sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var tiltSlope = 0f
    val listener =
      object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
          val gx = event.values[0]
          val gy = event.values[1].coerceAtLeast(1.8f)
          val gravitySlope = (-gx / gy).coerceIn(-1.15f, 1.15f)
          tiltSlope += (gravitySlope - tiltSlope) * 0.35f
          gridController.setMotionTilt(tiltSlope)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
      }

    fun registerSensors() {
      if (!tiltEnabled) return
      tiltSensor?.let {
        sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
      }
    }

    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> registerSensors()
        Lifecycle.Event.ON_PAUSE -> sensorManager?.unregisterListener(listener)
        else -> Unit
      }
    }

    // addObserver replays ON_RESUME if already resumed, so no explicit first registration.
    lifecycleOwner.lifecycle.addObserver(observer)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      sensorManager?.unregisterListener(listener)
    }
  }

  LaunchedEffect(
    liveCondition,
    livePrecipMm,
    livePrecipProb,
    liveWindKmh,
    liveIsDay,
    effectiveDarkMode,
    effectiveEcoMode,
    uiState.settings.reduceAnimations,
  ) {
    gridController.updateWeatherState(
      condition = liveCondition,
      isDarkMode = effectiveDarkMode,
      ecoMode = effectiveEcoMode,
      precipitationMm = livePrecipMm,
      precipProbPercent = livePrecipProb,
      windSpeedKmh = liveWindKmh,
      isDay = liveIsDay,
      reduceAnimations = uiState.settings.reduceAnimations,
    )
  }

  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !effectiveDarkMode
        controller.isAppearanceLightNavigationBars = !effectiveDarkMode
      }
    }
  }

  CompositionLocalProvider(LocalReduceMotion provides uiState.settings.reduceAnimations) {
  GridcastTheme(
    darkTheme = effectiveDarkMode,
    weatherCondition = liveCondition,
    useDynamicTheme = useDynamicTheme,
  ) {
    val activeAccent = LocalGridcastTokens.current.accentPrimary
    LaunchedEffect(useDynamicTheme, activeAccent) {
      gridController.updateThemeAccent(
        enabled = useDynamicTheme,
        r = activeAccent.red,
        g = activeAccent.green,
        b = activeAccent.blue,
      )
    }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(gridController) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Final)
                val firstChange = event.changes.firstOrNull()
                if (firstChange != null) {
                  val pos = firstChange.position
                  when (event.type) {
                    PointerEventType.Press -> gridController.onTouchDown(pos.x, pos.y)
                    PointerEventType.Move -> gridController.onTouchMove(pos.x, pos.y)
                    PointerEventType.Release,
                    PointerEventType.Exit -> {
                      if (event.changes.none { it.pressed }) {
                        gridController.onTouchUp()
                      }
                    }
                    else -> Unit
                  }
                }
              }
            }
          }
    ) {
      // OpenGL ES 2.0 graph-paper grid & strict integer-snapped blocks
      PixelGridSurfaceView(
        controller = gridController,
        ecoMode = effectiveEcoMode,
        targetFrameRateHz = targetGlFrameRateHz,
        obscured = uiState.isSettingsOpen || uiState.isStationSheetOpen,
        reduceAnimations = uiState.settings.reduceAnimations,
        modifier = Modifier.fillMaxSize(),
      )

      // Clean-room blocky weather dashboard with progressive pull-to-refresh
      WeatherDashboardScreen(
        uiState = uiState,
        onOpenSettings = { viewModel.openSettings() },
        onRefresh = { viewModel.refreshCurrentStation() },
        onOpenStationSheet = { viewModel.openStationSheet() },
        onSelectHour = { idx ->
          gridController.triggerPlayfulFidget()
          viewModel.selectHour(idx)
        },
        onClearSelectedHour = { viewModel.clearSelectedHour() },
        onToggleExpandDay = { idx ->
          gridController.triggerPlayfulFidget()
          viewModel.toggleExpandDay(idx)
        },
        onToggleExpandMetric = { tag ->
          gridController.triggerPlayfulFidget()
          viewModel.toggleExpandMetric(tag)
        },
        onExpandMetric = { tag ->
          gridController.triggerPlayfulFidget()
          viewModel.expandMetric(tag)
        },
        onUpdateAtmosphericCardOrder = { newOrder ->
          viewModel.updateAtmosphericCardOrder(newOrder)
        },
        onHeroBlocksFidget = { gridController.triggerPlayfulFidget() },
        onDismissSevereAlert = { viewModel.dismissSevereAlert(it) },
        onCycleQuip = {
          gridController.triggerPlayfulFidget()
          viewModel.cycleHeroQuip()
        },
      )

      // Dedicated Blocky Settings Screen
      AnimatedVisibility(
        visible = uiState.isSettingsOpen,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 12 },
        exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 12 },
      ) {
        SettingsScreen(
          settings = uiState.settings,
          displayCaps = displayModeResolution.capabilities,
          hasNotificationPermission = hasNotificationPermission,
          onNotificationPermissionResult = { granted ->
            hasNotificationPermission = granted
            if (granted) {
              viewModel.refreshNotificationState()
            }
          },
          onSetDarkMode = { viewModel.setDarkMode(it) },
          onSetDynamicTheme = { viewModel.setDynamicTheme(it) },
          onSetUseSolarDayNightTheme = { viewModel.setUseSolarDayNightTheme(it) },
          onSetUseStandardHeroFont = { viewModel.setUseStandardHeroFont(it) },
          onSetReduceAnimations = { viewModel.setReduceAnimations(it) },
          onSetAppLanguage = { viewModel.setAppLanguage(it) },
          onSetUseFahrenheit = { viewModel.setUseFahrenheit(it) },
          onSetShowHeroNudges = { viewModel.setShowHeroNudges(it) },
          onSetRefreshRateMode = { mode ->
            gridController.triggerPlayfulFidget()
            viewModel.setRefreshRateMode(mode)
          },
          onSetAutoRefreshInterval = { viewModel.setAutoRefreshInterval(it) },
          onSetPinnedNotificationEnabled = { viewModel.setPinnedNotificationEnabled(it) },
          onSetSevereAlertOverlayEnabled = { viewModel.setSevereAlertOverlayEnabled(it) },
          onOpenStations = { viewModel.openStationSheet() },
          onRefreshWeather = { viewModel.refreshCurrentStation() },
          onClose = { viewModel.closeSettings() },
        )
      }

      // Station Selector, City Search, Coarse GPS & Offline Cache Manager
      AnimatedVisibility(
        visible = uiState.isStationSheetOpen,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 12 },
        exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 12 },
      ) {
        StationSelectorSheet(
          activeStationId = uiState.settings.activeStationId,
          savedStations = uiState.savedStations,
          searchQuery = uiState.searchQuery,
          searchResults = uiState.searchResults,
          isSearching = uiState.isSearching,
          isLocating = uiState.isLocating,
          useFahrenheit = uiState.settings.useFahrenheit,
          lang = com.example.util.AppLanguage.resolveEffectiveLanguage(uiState.settings.appLanguage),
          statusBanner = uiState.statusBanner,
          hasCoarseLocationPermission = { viewModel.hasCoarseLocationPermission() },
          onUseCoarseLocation = { viewModel.useCurrentCoarseLocation() },
          onLocationPermissionDenied = { viewModel.onLocationPermissionDenied() },
          onSearchQueryChanged = { viewModel.onSearchQueryChanged(it) },
          onSelectSavedStation = { stationId ->
            gridController.triggerPlayfulFidget()
            viewModel.selectSavedStation(stationId)
          },
          onSelectGeoResult = { result ->
            gridController.triggerPlayfulFidget()
            viewModel.selectGeoSearchResult(result)
          },
          onDeleteStation = { viewModel.deleteStation(it) },
          onClose = { viewModel.closeStationSheet() },
        )
      }
    }
  }
  }
}

private fun isPowerSaveOn(context: Context): Boolean =
  (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true

private data class ResolvedDisplayModes(
  val capabilities: DisplayRefreshCapabilities,
  val minModeId: Int,
  val peakModeId: Int,
)

private fun resolveDisplayRefreshModes(context: Context): ResolvedDisplayModes {
  val display: Display? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      runCatching { context.display }.getOrNull()
    } else {
      @Suppress("DEPRECATION")
      (context as? Activity)?.windowManager?.defaultDisplay
    }

  if (display == null) {
    return ResolvedDisplayModes(
      capabilities = DisplayRefreshCapabilities(activeHz = 60f, minHz = 60f, peakHz = 60f),
      minModeId = 0,
      peakModeId = 0,
    )
  }

  val activeMode = display.mode
  val sameResModes =
    display.supportedModes.filter {
      it.physicalWidth == activeMode.physicalWidth && it.physicalHeight == activeMode.physicalHeight
    }.ifEmpty { listOf(activeMode) }

  val minMode = sameResModes.minByOrNull { it.refreshRate } ?: activeMode
  val peakMode = sameResModes.maxByOrNull { it.refreshRate } ?: activeMode

  return ResolvedDisplayModes(
    capabilities =
      DisplayRefreshCapabilities(
        activeHz = activeMode.refreshRate,
        minHz = minMode.refreshRate,
        peakHz = peakMode.refreshRate,
      ),
    minModeId = minMode.modeId,
    peakModeId = peakMode.modeId,
  )
}
