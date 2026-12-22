package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.reorderAtmosphericCardsOnHover
import com.example.domain.model.DailyPoint
import com.example.domain.model.HourlyPoint
import com.example.domain.model.WeatherConditionType
import com.example.domain.model.WeatherForecast
import com.example.domain.model.WeatherQuipEngine
import com.example.domain.model.toCompassCardinal
import com.example.domain.model.toDisplayTemp
import com.example.ui.WeatherUiState
import com.example.ui.components.BlockyAqiMeterVisual
import com.example.ui.components.BlockyBarometerVisual
import com.example.ui.components.BlockyCompactUvStrip
import com.example.ui.components.BlockyEnterReveal
import com.example.ui.components.BlockyHumidityGaugeVisual
import com.example.ui.components.BlockyMetricIcon
import com.example.ui.components.BlockyRainMatrixVisual
import com.example.ui.components.BlockyRealFeelVisual
import com.example.ui.components.BlockySmallIcon
import com.example.ui.components.BlockySolarBowlVisual
import com.example.ui.components.BlockyUvMeterVisual
import com.example.ui.components.BlockyVisibilityVisual
import com.example.ui.components.BlockyMoonPhaseVisual
import com.example.ui.components.BlockyWeatherIcon
import com.example.ui.components.BlockyWeeklyTrendVisual
import com.example.ui.components.BlockyWindCompassVisual
import com.example.ui.components.BlockyWordStaggerText
import com.example.ui.components.PixelBlockContainer
import com.example.ui.components.PixelMatrixTemperature
import com.example.ui.components.PixelThermalRangeBar
import com.example.ui.theme.LocalGridcastTokens
import com.example.ui.theme.SilkscreenFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

import com.example.ui.components.BlockySevereAlertOverlay
import com.example.util.AppLanguage
import com.example.util.LocalizedStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherDashboardScreen(
  uiState: WeatherUiState,
  onOpenSettings: () -> Unit,
  onRefresh: () -> Unit,
  onOpenStationSheet: () -> Unit,
  onSelectHour: (Int) -> Unit,
  onClearSelectedHour: () -> Unit,
  onToggleExpandDay: (Int) -> Unit,
  onToggleExpandMetric: (String) -> Unit,
  onExpandMetric: (String) -> Unit,
  onUpdateAtmosphericCardOrder: (List<String>) -> Unit = {},
  onHeroBlocksFidget: () -> Unit,
  onDismissSevereAlert: (String) -> Unit = {},
  onCycleQuip: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGridcastTokens.current
  val density = LocalDensity.current
  val forecast = uiState.forecast
  val useFahrenheit = uiState.settings.useFahrenheit
  val ecoMode = uiState.settings.ecoGridMode
  val showHeroNudges = uiState.settings.showHeroNudges
  val resolvedLang = remember(uiState.settings.appLanguage) {
    AppLanguage.resolveEffectiveLanguage(uiState.settings.appLanguage)
  }

  val isPullRefreshing = uiState.isSyncing && forecast != null
  val pullToRefreshState = rememberPullToRefreshState()
  val maxContentPullShiftPx = remember(density) { with(density) { 54.dp.toPx() } }
  // Pull distance changes every frame, so it is only read in the draw phase.
  val contentShiftPx = {
    if (isPullRefreshing) {
      maxContentPullShiftPx * 0.85f
    } else {
      pullToRefreshState.distanceFraction.coerceIn(0f, 1.35f) * maxContentPullShiftPx
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    val isExpandedLayout = maxWidth >= 700.dp
    val isMediumGrid = maxWidth >= 540.dp

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Minimalist Top Clean-Room Header Bar (Location Selector + Settings Page Button)
      BlockyEnterReveal(index = 0, reduceAnimations = uiState.settings.reduceAnimations) {
        CleanRoomTopBar(
          cityName = forecast?.cityName ?: "BLOCKY WEATHER",
          isOffline = uiState.isOffline,
          fetchedAtMillis = forecast?.fetchedAtMillis,
          isSyncing = uiState.isSyncing,
          forecast = forecast,
          useFahrenheit = useFahrenheit,
          lang = resolvedLang,
          onOpenStations = onOpenStationSheet,
          onOpenSettings = onOpenSettings,
          modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        )
      }

      // Severe Weather Alert Matrix Notification Overlay Component
      BlockySevereAlertOverlay(
        alert = uiState.activeSevereAlert,
        onInspectMetric = onExpandMetric,
        onDismissAlert = onDismissSevereAlert,
      )

      if (forecast == null) {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          PixelBlockContainer(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            isHighlighted = true,
            contentPadding = PaddingValues(24.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              if (uiState.isSyncing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(28.dp),
                  color = tokens.accentPrimary,
                  strokeWidth = 2.5.dp,
                )
                Text(
                  text = stringResource(R.string.status_syncing),
                  style = MaterialTheme.typography.titleMedium,
                  color = tokens.inkPrimary,
                )
              } else {
                BlockyWeatherIcon(
                  condition = WeatherConditionType.PARTLY_CLOUDY,
                  size = 40.dp,
                  animated = false,
                )
                Text(
                  text = uiState.errorMessage ?: stringResource(R.string.error_offline_no_cache),
                  style = MaterialTheme.typography.bodyMedium,
                  color = tokens.inkSecondary,
                  textAlign = TextAlign.Center,
                )
                PixelBlockContainer(
                  modifier = Modifier.testTag("retry_sync_button"),
                  isHighlighted = true,
                  contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                  onClick = onRefresh,
                ) {
                  Text(
                    text = stringResource(R.string.action_retry_sync),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.inkPrimary,
                  )
                }
              }
            }
          }
        }
      } else {
        PullToRefreshBox(
          isRefreshing = isPullRefreshing,
          onRefresh = onRefresh,
          state = pullToRefreshState,
          modifier = Modifier.fillMaxSize(),
          indicator = {
            BlockyPullRefreshBanner(
              pullFraction = { pullToRefreshState.distanceFraction },
              isSyncing = isPullRefreshing,
              ecoMode = ecoMode,
              lang = resolvedLang,
              modifier =
                Modifier.align(Alignment.TopCenter)
                  .widthIn(max = 580.dp)
                  .fillMaxWidth()
                  .padding(top = 4.dp),
            )
          },
        ) {
          if (isExpandedLayout) {
            // Two-Pane Tablet / Foldable Clean-Room Layout
            Row(
              modifier =
                Modifier.widthIn(max = 1120.dp)
                  .fillMaxSize()
                  .graphicsLayer { translationY = contentShiftPx() },
              horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
              Column(
                modifier =
                  Modifier.weight(0.45f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                BlockyEnterReveal(index = 0) {
                  HeroArchitecturalSection(
                    forecast = forecast,
                    selectedHourIndex = uiState.selectedHourIndex,
                    useFahrenheit = useFahrenheit,
                    ecoMode = ecoMode,
                    showHeroNudges = showHeroNudges,
                    lang = resolvedLang,
                    useStandardHeroFont = uiState.settings.useStandardHeroFont,
                    hasActiveSevereAlert = uiState.activeSevereAlert != null,
                    onlineFunFact = uiState.onlineFunFact,
                    quipCycleOffset = uiState.quipCycleOffset,
                    onClearSelectedHour = onClearSelectedHour,
                    onHeroTapped = onHeroBlocksFidget,
                    onCycleQuip = onCycleQuip,
                  )
                }
                BlockyEnterReveal(index = 1) {
                  HourlyBlockTimelineSection(
                    hourly = forecast.hourly,
                    selectedHourIndex = uiState.selectedHourIndex,
                    useFahrenheit = useFahrenheit,
                    lang = resolvedLang,
                    onSelectHour = onSelectHour,
                    onClearSelectedHour = onClearSelectedHour,
                  )
                }
              }

              Column(
                modifier =
                  Modifier.weight(0.55f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
              ) {
                BlockyEnterReveal(index = 2) {
                  AtmosphericMatrixSection(
                    forecast = forecast,
                    useFahrenheit = useFahrenheit,
                    columns = 3,
                    cardOrder = uiState.settings.atmosphericCardOrder,
                    lang = resolvedLang,
                    expandedMetricTags = uiState.expandedMetricTags,
                    onToggleExpandMetric = onToggleExpandMetric,
                    onUpdateCardOrder = onUpdateAtmosphericCardOrder,
                  )
                }
                BlockyEnterReveal(index = 4) {
                  WeeklyArchitecturalReportSection(
                    daily = forecast.daily,
                    expandedDayIndex = uiState.expandedDayIndex,
                    useFahrenheit = useFahrenheit,
                    lang = resolvedLang,
                    onToggleExpandDay = onToggleExpandDay,
                  )
                }
              }
            }
          } else {
            // Mobile Portrait Clean-Room Layout with stationary PullToRefreshBox + smooth downward content shift
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .graphicsLayer { translationY = contentShiftPx() },
              contentAlignment = Alignment.TopCenter,
            ) {
              Column(
                modifier =
                  Modifier.widthIn(max = 580.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                HeroArchitecturalSection(
                  forecast = forecast,
                  selectedHourIndex = uiState.selectedHourIndex,
                  useFahrenheit = useFahrenheit,
                  ecoMode = ecoMode,
                  showHeroNudges = showHeroNudges,
                  lang = resolvedLang,
                  useStandardHeroFont = uiState.settings.useStandardHeroFont,
                  hasActiveSevereAlert = uiState.activeSevereAlert != null,
                  onlineFunFact = uiState.onlineFunFact,
                  quipCycleOffset = uiState.quipCycleOffset,
                  onClearSelectedHour = onClearSelectedHour,
                  onHeroTapped = onHeroBlocksFidget,
                  onCycleQuip = onCycleQuip,
                )

                Spacer(modifier = Modifier.height(14.dp))

                BlockyEnterReveal(index = 2) {
                  HourlyBlockTimelineSection(
                    hourly = forecast.hourly,
                    selectedHourIndex = uiState.selectedHourIndex,
                    useFahrenheit = useFahrenheit,
                    lang = resolvedLang,
                    onSelectHour = onSelectHour,
                    onClearSelectedHour = onClearSelectedHour,
                  )
                }

                Spacer(modifier = Modifier.height(22.dp))

                BlockyEnterReveal(index = 2) {
                  AtmosphericMatrixSection(
                    forecast = forecast,
                    useFahrenheit = useFahrenheit,
                    columns = if (isMediumGrid) 3 else 2,
                    cardOrder = uiState.settings.atmosphericCardOrder,
                    lang = resolvedLang,
                    expandedMetricTags = uiState.expandedMetricTags,
                    onToggleExpandMetric = onToggleExpandMetric,
                    onUpdateCardOrder = onUpdateAtmosphericCardOrder,
                  )
                }

                Spacer(modifier = Modifier.height(22.dp))

                BlockyEnterReveal(index = 3) {
                  WeeklyArchitecturalReportSection(
                    daily = forecast.daily,
                    expandedDayIndex = uiState.expandedDayIndex,
                    useFahrenheit = useFahrenheit,
                    lang = resolvedLang,
                    onToggleExpandDay = onToggleExpandDay,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CleanRoomTopBar(
  cityName: String,
  isOffline: Boolean,
  fetchedAtMillis: Long?,
  isSyncing: Boolean,
  forecast: WeatherForecast?,
  useFahrenheit: Boolean,
  lang: AppLanguage,
  onOpenStations: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGridcastTokens.current
  val context = LocalContext.current
  val settingsDesc = stringResource(R.string.cd_open_settings)

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    PixelBlockContainer(
      modifier = Modifier.weight(1f).testTag("station_selector_button"),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
      onClick = onOpenStations,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(8.dp)
                .background(
                  when {
                    isSyncing -> tokens.accentPrimary
                    isOffline -> Color(0xFFD99B1E)
                    else -> Color(0xFF4A8C62)
                  }
                )
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = cityName.uppercase(Locale.US),
            style = MaterialTheme.typography.titleMedium,
            color = tokens.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isOffline && fetchedAtMillis != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "· ${LocalizedStrings.statusOffline(lang)} (${formatTimeShort(fetchedAtMillis)})",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.inkMuted,
            )
          }
        }
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = stringResource(R.string.cd_location_selector),
          tint = tokens.inkSecondary,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Share Weather Telemetry button
    if (forecast != null) {
      PixelBlockContainer(
        modifier = Modifier.testTag("share_weather_button"),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
        onClick = {
          val highT = forecast.daily.firstOrNull()?.tempMaxC?.toDisplayTemp(useFahrenheit) ?: "--"
          val lowT = forecast.daily.firstOrNull()?.tempMinC?.toDisplayTemp(useFahrenheit) ?: "--"
          val text = LocalizedStrings.shareTemplate(
            city = forecast.cityName,
            temp = "${forecast.currentTempC.toDisplayTemp(useFahrenheit)}°",
            feels = "${forecast.apparentTempC.toDisplayTemp(useFahrenheit)}°",
            high = "$highT°",
            low = "$lowT°",
            cond = LocalizedStrings.conditionLabel(forecast.condition.displayTitle, lang),
            wind = "${forecast.windSpeedKmh.roundToInt()} km/h",
            aqi = "${forecast.usAqi ?: "--"}",
            uv = "${forecast.uvIndex}",
            lang = lang
          )

          val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
          val clip = android.content.ClipData.newPlainText("Blocky Weather", text)
          clipboard?.setPrimaryClip(clip)

          val sendIntent = android.content.Intent().apply {
            action = android.content.Intent.ACTION_SEND
            putExtra(android.content.Intent.EXTRA_TEXT, text)
            type = "text/plain"
          }
          val shareIntent = android.content.Intent.createChooser(sendIntent, "Share Weather Telemetry")
          context.startActivity(shareIntent)
        },
      ) {
        Text(
          text = LocalizedStrings.actionShare(lang),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = tokens.accentPrimary,
        )
      }
    }

    // Settings button replacing top-bar refresh button (pull-down handles refresh)
    PixelBlockContainer(
      modifier =
        Modifier.testTag("settings_button")
          .semantics { contentDescription = settingsDesc },
      contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp),
      onClick = onOpenSettings,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        BlockySmallIcon(
          kind = BlockyMetricIcon.SETTINGS,
          tint = tokens.inkPrimary,
          size = 18.dp,
        )
        Text(
          text = LocalizedStrings.actionSettings(lang),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = tokens.inkPrimary,
        )
      }
    }
  }
}

/**
 * Progressive blocky pull-down indicator that illuminates 24 pixel blocks across 12 columns
 * proportionally to pull distance, then animates a stepped wave while telemetry syncs.
 */
@Composable
private fun BlockyPullRefreshBanner(
  pullFraction: () -> Float,
  isSyncing: Boolean,
  ecoMode: Boolean,
  lang: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGridcastTokens.current
  val effectiveFraction = if (isSyncing) 1f else pullFraction()
  if (!isSyncing && effectiveFraction <= 0.02f) return

  val infiniteTransition = rememberInfiniteTransition(label = "sync_marquee")
  val syncWavePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 12f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 720, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sync_wave_phase",
    )

  val revealAlpha = if (isSyncing) 1f else (effectiveFraction * 2.4f).coerceIn(0f, 1f)
  val isReadyToRelease = !isSyncing && effectiveFraction >= 1.0f

  Box(
    modifier =
      modifier
        .graphicsLayer { alpha = revealAlpha }
        .height(44.dp)
        .border(
          width = if (isReadyToRelease || isSyncing) 1.5.dp else 1.dp,
          color = if (isReadyToRelease || isSyncing) tokens.accentPrimary else tokens.gridBorder,
        )
        .background(if (isReadyToRelease) tokens.accentSoftFill else tokens.surfaceElevated)
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("pull_refresh_banner"),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // 12-column x 2-row progressive pixel block matrix
      Canvas(modifier = Modifier.width(120.dp).height(20.dp)) {
        val cols = 12
        val rows = 2
        val pitchX = size.width / cols
        val pitchY = size.height / rows
        val basePx = minOf(pitchX * 0.78f, pitchY * 0.80f)

        for (c in 0 until cols) {
          val colProgress =
            if (isSyncing) {
              if (ecoMode) {
                if (c % 2 == 0) 1f else 0.35f
              } else {
                val dist = kotlin.math.abs(((c - syncWavePhase + 12f) % 12f) - 2f)
                (1f - (dist / 3.2f)).coerceIn(0.18f, 1f)
              }
            } else {
              ((effectiveFraction - c / cols.toFloat()) * cols).coerceIn(0f, 1f)
            }

          val isLit = isSyncing || colProgress > 0.05f
          val scale = if (isLit) (0.45f + 0.55f * colProgress) else 0.45f
          val px = basePx * scale
          val hopY = if (isLit) (1f - colProgress) * 3.dp.toPx() else 0f
          val blockColor =
            when {
              isSyncing && colProgress > 0.75f -> tokens.accentPrimary
              isSyncing -> tokens.blockSwatches[c % tokens.blockSwatches.size].copy(alpha = 0.55f)
              colProgress >= 1f ->
                if (isReadyToRelease) tokens.accentPrimary
                else tokens.blockSwatches[c % tokens.blockSwatches.size]
              isLit -> tokens.accentPrimary.copy(alpha = 0.55f)
              else -> tokens.gridBorder.copy(alpha = 0.45f)
            }

          for (r in 0 until rows) {
            val left = c * pitchX + (pitchX - px) * 0.5f
            val top = (r * pitchY + (pitchY - px) * 0.5f - hopY).coerceIn(0f, size.height - px)
            drawRect(
              color = blockColor,
              topLeft = Offset(left, top),
              size = Size(px, px),
            )
          }
        }
      }

      Text(
        text =
          when {
            isSyncing -> LocalizedStrings.statusSyncing(lang)
            isReadyToRelease -> LocalizedStrings.actionReleaseToSync(lang)
            else -> "${LocalizedStrings.actionPullToSync(lang)} · ${(effectiveFraction * 100).roundToInt().coerceIn(0, 99)}%"
          },
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontFamily = SilkscreenFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
          ),
        color =
          if (isReadyToRelease || isSyncing) tokens.accentPrimary else tokens.inkSecondary,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun HeroArchitecturalSection(
  forecast: WeatherForecast,
  selectedHourIndex: Int?,
  useFahrenheit: Boolean,
  ecoMode: Boolean,
  showHeroNudges: Boolean,
  lang: AppLanguage,
  useStandardHeroFont: Boolean = false,
  hasActiveSevereAlert: Boolean = false,
  onlineFunFact: String?,
  quipCycleOffset: Int,
  onClearSelectedHour: () -> Unit,
  onHeroTapped: () -> Unit,
  onCycleQuip: () -> Unit,
) {
  val tokens = LocalGridcastTokens.current

  val displayTempC = forecast.currentTempC
  val displayTempInt = displayTempC.toDisplayTemp(useFahrenheit)
  val displayCondition = forecast.condition

  val todayDaily = forecast.daily.firstOrNull()
  val todayHighC = todayDaily?.tempMaxC ?: forecast.currentTempC
  val todayLowC = todayDaily?.tempMinC ?: forecast.currentTempC
  val highTemp = todayHighC.toDisplayTemp(useFahrenheit)
  val lowTemp = todayLowC.toDisplayTemp(useFahrenheit)
  val feelsTemp = forecast.apparentTempC.toDisplayTemp(useFahrenheit)
  val unitLabel = if (useFahrenheit) "F" else "C"

  val displayConditionLabel = LocalizedStrings.conditionLabel(
    forecast.conditionLabel,
    lang
  )

  val weatherQuip =
    remember(forecast, onlineFunFact, quipCycleOffset, lang) {
      WeatherQuipEngine.selectActiveQuip(
        forecast = forecast,
        selectedHourIndex = null,
        onlineFunFact = onlineFunFact,
        quipCycleOffset = quipCycleOffset,
        lang = lang
      )
    }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.Start,
  ) {
    // Centralized weather type icon + condition title above hero temperature (location is in selector above)
    BlockyEnterReveal(index = 1) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Box(
          modifier =
            Modifier.border(1.dp, tokens.gridBorder)
              .background(tokens.surfaceElevated)
              .padding(horizontal = 12.dp, vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BlockyWeatherIcon(
              condition = displayCondition,
              size = 22.dp,
              animated = !ecoMode,
            )
            Text(
              text = displayConditionLabel,
              style =
                MaterialTheme.typography.labelLarge.copy(
                  fontFamily = SilkscreenFontFamily,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                ),
              color = tokens.inkPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Huge standalone pixelated weather degrees with left-hugging High/Low arrows & yellow-filled blocky thermal line
    BlockyEnterReveal(index = 2) {
      PixelMatrixTemperature(
        temperature = displayTempInt,
        currentTempC = displayTempC,
        todayHigh = highTemp,
        todayHighC = todayHighC,
        todayLow = lowTemp,
        todayLowC = todayLowC,
        unitSymbol = unitLabel,
        ecoMode = ecoMode,
        useStandardHeroFont = useStandardHeroFont,
        onHeroTapped = onHeroTapped,
      )
    }

    // Spacious bottom padding below the main hero temperature before the word-staggered weather quip
    Spacer(modifier = Modifier.height(36.dp))

    // Word-by-word staggered blocky funny weather quip + compact telemetry hugged above the 24H timeline
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(tokens.background.copy(alpha = 0.88f))
          .padding(vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (showHeroNudges && !hasActiveSevereAlert) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
        ) {
          // Artistic/Blocky double-border effect
          Box(
            modifier = Modifier
              .matchParentSize()
              .offset(x = 2.dp, y = 2.dp)
              .border(1.dp, tokens.gridBorder.copy(alpha = 0.5f))
          )
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("hero_weather_quip")
                .background(tokens.surfaceElevated)
                .border(1.dp, tokens.gridBorderStrong)
                .clickable(onClick = onCycleQuip)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            BlockyWordStaggerText(
              text = weatherQuip,
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = SilkscreenFontFamily,
                  fontSize = 12.sp,
                  lineHeight = 18.sp,
                ),
              color = tokens.inkPrimary,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
              reduceAnimations = false,
            )
            Text(
              text = "[↻]",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.inkMuted,
            )
          }
        }
      }

      val aqiSegment = forecast.usAqi?.let { " · AQI $it" }.orEmpty()
      val feelsLabel = LocalizedStrings.labelFeels(lang)
      val windLabel = LocalizedStrings.labelWind(lang)
      val humLabel = LocalizedStrings.labelHumidityShort(lang)
      
      Text(
        text = "$feelsLabel $feelsTemp° · $windLabel ${forecast.windSpeedKmh.roundToInt()} KM/H ${forecast.windDirectionDeg.toCompassCardinal()} · $humLabel ${forecast.humidityPercent ?: "--"}%$aqiSegment",
        style = MaterialTheme.typography.labelSmall,
        color = tokens.inkMuted,
      )
    }
  }
}

@Composable
private fun HourlyBlockTimelineSection(
  hourly: List<HourlyPoint>,
  selectedHourIndex: Int?,
  useFahrenheit: Boolean,
  lang: AppLanguage,
  onSelectHour: (Int) -> Unit,
  onClearSelectedHour: () -> Unit,
) {
  val tokens = LocalGridcastTokens.current
  if (hourly.isEmpty()) return

  val inspectedHour = selectedHourIndex?.let { hourly.getOrNull(it) }

  Column(modifier = Modifier.fillMaxWidth().testTag("hourly_forecast_strip")) {
    SectionHeaderLabel(title = LocalizedStrings.sectionHourlyTimeline(lang))
    Spacer(modifier = Modifier.height(8.dp))

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      itemsIndexed(hourly) { idx, point ->
        val isSelected = selectedHourIndex == idx
        val swatch = tokens.blockSwatches[idx % tokens.blockSwatches.size]

        PixelBlockContainer(
          modifier = Modifier.width(74.dp).testTag("hour_card_$idx"),
          isHighlighted = isSelected,
          fillOverride = if (isSelected) tokens.heroBlockFill else tokens.surfaceTranslucent,
          contentPadding = PaddingValues(0.dp),
          onClick = { onSelectHour(idx) },
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(
                  when {
                    point.uvIndex >= 10.0 -> Color(0xFFA855F7) // Extreme
                    point.uvIndex >= 8.0 -> Color(0xFFEF4444) // Very High
                    point.uvIndex >= 6.0 -> Color(0xFFF97316) // High
                    point.uvIndex >= 3.0 -> Color(0xFFEAB308) // Moderate
                    else -> Color(0xFF22C55E) // Low
                  }
                )
            )

            Column(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = point.hourLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) tokens.heroBlockInk else tokens.inkMuted,
                maxLines = 1
              )

              BlockyWeatherIcon(
                condition = point.condition,
                size = 24.dp,
                animated = false,
              )

              Text(
                text = "${point.tempC.toDisplayTemp(useFahrenheit)}°",
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected) tokens.heroBlockInk else tokens.inkPrimary,
              )

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Box(modifier = Modifier.size(5.dp).background(
                  if (isSelected) tokens.heroBlockInk.copy(alpha = 0.6f) else tokens.inkMuted.copy(alpha = 0.5f)
                ))
                Text(
                  text = "${point.precipProbPercent}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isSelected) tokens.heroBlockInk.copy(alpha = 0.78f) else tokens.inkMuted,
                )
              }
            }
          }
        }
      }
    }

    // Expandable Detailed Menu when any hour card is tapped
    AnimatedVisibility(
      visible = inspectedHour != null,
      enter =
        expandVertically(animationSpec = tween(540, easing = FastOutSlowInEasing)) +
          slideInVertically(animationSpec = tween(500, easing = FastOutSlowInEasing)) { -it / 6 } +
          fadeIn(tween(400, delayMillis = 60)),
      exit =
        shrinkVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
          fadeOut(tween(150)),
    ) {
      if (inspectedHour != null) {
        PixelBlockContainer(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("hourly_detail_panel"),
          isExpanded = true,
          fillOverride = tokens.surfaceElevated,
          contentPadding = PaddingValues(12.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                BlockyWeatherIcon(
                  condition = inspectedHour.condition,
                  size = 24.dp,
                  animated = true,
                )
                Text(
                  text = "${inspectedHour.hourLabel} · ${inspectedHour.condition.displayTitle}",
                  style = MaterialTheme.typography.labelLarge,
                  color = tokens.inkPrimary,
                )
              }
              Text(
                text = "[× CLOSE]",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accentPrimary,
                modifier = Modifier.clickable(onClick = onClearSelectedHour),
              )
            }
            BlockyCompactUvStrip(uvIndex = inspectedHour.uvIndex)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(modifier = Modifier.weight(1f)) {
                DayDetailStat(
                  label = "TEMP",
                  value = "${inspectedHour.tempC.toDisplayTemp(useFahrenheit)}°",
                )
              }
              Box(modifier = Modifier.weight(1f)) {
                DayDetailStat(
                  label = "PRECIP",
                  value =
                    "${inspectedHour.precipProbPercent}% · ${String.format(Locale.US, "%.1f", inspectedHour.precipMm)}mm",
                )
              }
              Box(modifier = Modifier.weight(1f)) {
                DayDetailStat(
                  label = "WIND",
                  value = "${inspectedHour.windSpeedKmh.roundToInt()} km/h",
                )
              }
              Box(modifier = Modifier.weight(1f)) {
                DayDetailStat(
                  label = "UV INDEX",
                  value = "UV ${inspectedHour.uvIndex.roundToInt()}",
                )
              }
            }
          }
        }
      }
    }
  }
}

private data class MatrixGridLayoutSnapshot(
  val orderedTags: List<String>,
  val rowTopPx: FloatArray,
  val rowHeightPx: FloatArray,
  val slotTopLeftByTag: Map<String, Offset>,
  val drawerTopByTag: Map<String, Float>,
)

@Composable
private fun AtmosphericMatrixSection(
  forecast: WeatherForecast,
  useFahrenheit: Boolean,
  columns: Int,
  cardOrder: List<String>,
  lang: AppLanguage,
  expandedMetricTags: Set<String>,
  onToggleExpandMetric: (String) -> Unit,
  onUpdateCardOrder: (List<String>) -> Unit,
) {
  val tokens = LocalGridcastTokens.current
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val next24PrecipPeak = forecast.hourly.maxOfOrNull { it.precipProbPercent } ?: 0
  val todayDaily = forecast.daily.firstOrNull()
  val sunriseShort = clockTime(todayDaily?.sunriseIso)
  val sunsetShort = clockTime(todayDaily?.sunsetIso)
  val solarProgress = computeSolarProgress(todayDaily?.sunriseIso, todayDaily?.sunsetIso, forecast.timezone)

  val lunarPhaseData = remember {
    val synodicPeriodMs = 29.53058867 * 86400000.0
    val epochNewMoonMs = 1704974220000L
    val nowMs = System.currentTimeMillis()
    val diffMs = (nowMs - epochNewMoonMs).coerceAtLeast(0L)
    val cycleFraction = ((diffMs % synodicPeriodMs.toLong()) / synodicPeriodMs)
    val ageDays = cycleFraction * 29.53058867
    val illum = ((1.0 - kotlin.math.cos(cycleFraction * 2.0 * kotlin.math.PI)) / 2.0 * 100.0).roundToInt().coerceIn(0, 100)
    val waxing = cycleFraction < 0.5
    val (phaseKey, nextPhase, daysToNext) = when {
      ageDays < 1.84 -> Triple("NEW MOON", "FIRST QUARTER", (7.38 - ageDays).coerceAtLeast(0.1))
      ageDays < 5.53 -> Triple("WAXING CRESCENT", "FIRST QUARTER", (7.38 - ageDays).coerceAtLeast(0.1))
      ageDays < 9.22 -> Triple("FIRST QUARTER", "FULL MOON", (14.77 - ageDays).coerceAtLeast(0.1))
      ageDays < 12.92 -> Triple("WAXING GIBBOUS", "FULL MOON", (14.77 - ageDays).coerceAtLeast(0.1))
      ageDays < 16.61 -> Triple("FULL MOON", "LAST QUARTER", (22.15 - ageDays).coerceAtLeast(0.1))
      ageDays < 20.30 -> Triple("WANING GIBBOUS", "LAST QUARTER", (22.15 - ageDays).coerceAtLeast(0.1))
      ageDays < 23.99 -> Triple("LAST QUARTER", "NEW MOON", (29.53 - ageDays).coerceAtLeast(0.1))
      ageDays < 27.69 -> Triple("WANING CRESCENT", "NEW MOON", (29.53 - ageDays).coerceAtLeast(0.1))
      else -> Triple("NEW MOON", "FIRST QUARTER", (29.53 - ageDays + 7.38))
    }
    object {
      val phase = phaseKey
      val illumination = illum
      val isWaxing = waxing
      val age = ((ageDays * 10).roundToInt() / 10.0)
      val daysNext = ((daysToNext * 10).roundToInt() / 10.0)
      val next = nextPhase
    }
  }

  val localizedMoonPhase = LocalizedStrings.moonPhaseName(lunarPhaseData.phase, lang)
  val localizedNextMoonPhase = LocalizedStrings.moonPhaseName(lunarPhaseData.next, lang)

  val dewStr = forecast.dewPointC?.let { "${it.toDisplayTemp(useFahrenheit)}°" } ?: "--"
  val humidityStr = forecast.humidityPercent?.let { "$it%" } ?: "--"
  val comfortStr = forecast.humidityPercent?.let { humidityComfortLabel(it) } ?: "No data"
  val pressure = forecast.pressureHpa
  val visibility = forecast.visibilityMeters
  val visibilityStr = visibility?.let { String.format(Locale.US, "%.1f km", it / 1000.0) } ?: "--"

  val rawCards =
    listOf(
      MetricCardData(
        tag = "metric_real_feel",
        icon = BlockyMetricIcon.REAL_FEEL,
        title = LocalizedStrings.metricRealFeel(lang),
        primaryValue = "${forecast.apparentTempC.toDisplayTemp(useFahrenheit)}°",
        secondaryDetail = "Actual ${forecast.currentTempC.toDisplayTemp(useFahrenheit)}° · Dew $dewStr",
        ratio = ((forecast.apparentTempC + 10.0) / 50.0).toFloat().coerceIn(0.1f, 1f),
        expandedVisual = {
          forecast.dewPointC?.let { dew ->
            BlockyRealFeelVisual(
              actualTempC = forecast.currentTempC,
              apparentTempC = forecast.apparentTempC,
              dewPointC = dew,
              useFahrenheit = useFahrenheit,
            )
          }
        },
        expandedFacts =
          listOf(
            "ACTUAL" to "${forecast.currentTempC.toDisplayTemp(useFahrenheit)}°",
            "DEW POINT" to dewStr,
            "HEAT STRESS" to comfortStr,
          ),
      ),
      MetricCardData(
        tag = "metric_aqi",
        icon = BlockyMetricIcon.AQI,
        title = LocalizedStrings.metricAqi(lang),
        primaryValue = "AQI ${forecast.usAqi ?: "--"}",
        secondaryDetail =
          "${forecast.usAqi?.let { aqiStatusLabel(it) } ?: "No data"} · PM2.5 ${forecast.pm25?.let { String.format(Locale.US, "%.1f", it) } ?: "--"}",
        ratio = ((forecast.usAqi ?: 0) / 200.0).toFloat().coerceIn(0.08f, 1f),
        expandedVisual = {
          forecast.usAqi?.let { BlockyAqiMeterVisual(usAqi = it, pm25 = forecast.pm25) }
        },
        expandedFacts =
          listOf(
            "US AQI" to "${forecast.usAqi ?: "--"}",
            "PM2.5" to (forecast.pm25?.let { String.format(Locale.US, "%.1f µg/m³", it) } ?: "--"),
            "AIR STATUS" to (forecast.usAqi?.let { aqiStatusLabel(it) } ?: "No data"),
          ),
      ),
      MetricCardData(
        tag = "metric_wind",
        icon = BlockyMetricIcon.WIND,
        title = LocalizedStrings.metricWind(lang),
        primaryValue = "${forecast.windSpeedKmh.roundToInt()} km/h",
        secondaryDetail =
          "${forecast.windDirectionDeg.toCompassCardinal()} · Gust ${forecast.windGustsKmh.roundToInt()}",
        ratio = (forecast.windSpeedKmh / 60.0).toFloat().coerceIn(0.08f, 1f),
        expandedVisual = {
          BlockyWindCompassVisual(
            windSpeedKmh = forecast.windSpeedKmh,
            windGustsKmh = forecast.windGustsKmh,
            windDirectionDeg = forecast.windDirectionDeg,
          )
        },
        expandedFacts =
          listOf(
            "BEARING" to "${forecast.windDirectionDeg}° ${forecast.windDirectionDeg.toCompassCardinal()}",
            "PEAK GUST" to "${forecast.windGustsKmh.roundToInt()} km/h",
            "STATUS" to windBeaufortLabel(forecast.windSpeedKmh),
          ),
      ),
      MetricCardData(
        tag = "metric_humidity",
        icon = BlockyMetricIcon.HUMIDITY,
        title = LocalizedStrings.metricHumidity(lang),
        primaryValue = humidityStr,
        secondaryDetail = "Dew $dewStr",
        ratio = ((forecast.humidityPercent ?: 0) / 100f).coerceIn(0.06f, 1f),
        expandedVisual = {
          forecast.humidityPercent?.let { BlockyHumidityGaugeVisual(humidityPercent = it) }
        },
        expandedFacts =
          listOf(
            "DEW POINT" to dewStr,
            "FEELS LIKE" to "${forecast.apparentTempC.toDisplayTemp(useFahrenheit)}°",
            "AIR FEEL" to comfortStr,
          ),
      ),
      MetricCardData(
        tag = "metric_uv",
        icon = BlockyMetricIcon.UV,
        title = LocalizedStrings.metricUv(lang),
        primaryValue = "UV ${forecast.uvIndex.roundToInt()}",
        secondaryDetail = "${uvCategoryLabel(forecast.uvIndex)} · Cloud ${forecast.cloudCoverPercent}%",
        ratio = (forecast.uvIndex / 11.0).toFloat().coerceIn(0.08f, 1f),
        expandedVisual = {
          BlockyUvMeterVisual(uvIndex = forecast.uvIndex)
        },
        expandedFacts =
          listOf(
            "EXACT UV" to String.format(Locale.US, "%.1f", forecast.uvIndex),
            "CLOUD COVER" to "${forecast.cloudCoverPercent}%",
            "ADVICE" to if (forecast.uvIndex >= 3.0) "SPF 30+ outdoors" else "Minimal UV risk",
          ),
      ),
      MetricCardData(
        tag = "metric_pressure",
        icon = BlockyMetricIcon.PRESSURE,
        title = LocalizedStrings.metricPressure(lang),
        primaryValue = "${pressure?.roundToInt() ?: "--"} hPa",
        secondaryDetail = "Vis ${visibility?.let { (it / 1000.0).roundToInt() } ?: "--"} km",
        ratio = (((pressure ?: 975.0) - 975.0) / 65.0).toFloat().coerceIn(0.1f, 1f),
        expandedVisual = {
          pressure?.let { BlockyBarometerVisual(pressureHpa = it) }
        },
        expandedFacts =
          listOf(
            "SURFACE" to (pressure?.let { String.format(Locale.US, "%.1f hPa", it) } ?: "--"),
            "VISIBILITY" to visibilityStr,
            "SYSTEM" to
              when {
                pressure == null -> "No data"
                pressure >= 1013.0 -> "High · Stable"
                else -> "Low · Unsettled"
              },
          ),
      ),
      MetricCardData(
        tag = "metric_precipitation",
        icon = BlockyMetricIcon.PRECIPITATION,
        title = LocalizedStrings.metricPrecipitation(lang),
        primaryValue = String.format(Locale.US, "%.1f mm", forecast.precipitationMm),
        secondaryDetail = "24h peak $next24PrecipPeak%",
        ratio = (next24PrecipPeak / 100f).coerceIn(0.06f, 1f),
        expandedVisual = {
          BlockyRainMatrixVisual(hourly = forecast.hourly)
        },
        expandedFacts =
          listOf(
            "CURRENT" to String.format(Locale.US, "%.1f mm/h", forecast.precipitationMm),
            "24H PEAK" to "$next24PrecipPeak%",
            "DAY TOTAL" to String.format(Locale.US, "%.1f mm", todayDaily?.precipSumMm ?: 0.0),
          ),
      ),
      MetricCardData(
        tag = "metric_solar",
        icon = BlockyMetricIcon.SOLAR,
        title = LocalizedStrings.metricSolar(lang),
        primaryValue = "$sunriseShort–$sunsetShort",
        secondaryDetail = "${(solarProgress * 100).roundToInt()}% elapsed",
        ratio = solarProgress.coerceIn(0.08f, 1f),
        expandedVisual = {
          BlockySolarBowlVisual(
            solarProgress = solarProgress,
            isDay = forecast.isDay,
            sunriseLabel = sunriseShort,
            sunsetLabel = sunsetShort,
          )
        },
        expandedFacts =
          listOf(
            "SUNRISE" to sunriseShort,
            "SUNSET" to sunsetShort,
            "DAYLIGHT" to "${(solarProgress * 100).roundToInt()}% complete",
          ),
      ),
      MetricCardData(
        tag = "metric_visibility",
        icon = BlockyMetricIcon.UV,
        title = LocalizedStrings.metricVisibility(lang),
        primaryValue = visibilityStr,
        secondaryDetail = "Atmospheric clarity",
        ratio = (((visibility ?: 0.0) / 1000.0) / 20.0).toFloat().coerceIn(0.05f, 1f),
        expandedVisual = {
          visibility?.let { BlockyVisibilityVisual(visibilityMeters = it) }
        },
        expandedFacts =
          listOf(
            "DISTANCE" to visibilityStr,
            "CLARITY" to
              when {
                visibility == null -> "No data"
                visibility >= 10000.0 -> "High · Unrestricted"
                else -> "Haze / Mist"
              },
            "STATUS" to "Optical Clarity",
          ),
      ),
      MetricCardData(
        tag = "metric_moon_phase",
        icon = BlockyMetricIcon.MOON_THEME,
        title = LocalizedStrings.metricMoonPhase(lang),
        primaryValue = localizedMoonPhase,
        secondaryDetail = "${lunarPhaseData.illumination}% · Day ${lunarPhaseData.age} / 29.5",
        ratio = (lunarPhaseData.illumination / 100f).coerceIn(0.05f, 1f),
        expandedVisual = {
          BlockyMoonPhaseVisual(
            illuminationPercent = lunarPhaseData.illumination,
            phaseName = localizedMoonPhase,
            isWaxing = lunarPhaseData.isWaxing,
            lunarAgeDays = lunarPhaseData.age,
            daysToNextPhase = lunarPhaseData.daysNext,
            nextPhaseName = localizedNextMoonPhase,
          )
        },
        expandedFacts =
          listOf(
            "PHASE" to localizedMoonPhase,
            "ILLUMINATION" to "${lunarPhaseData.illumination}%",
            "CYCLE" to "Day ${lunarPhaseData.age} / 29.5",
          ),
      ),
    )

  val cardsByTag = rawCards.associateBy { it.tag }
  var workingOrder by remember(cardOrder) { mutableStateOf(cardOrder) }
  var draggingTag by remember { mutableStateOf<String?>(null) }
  var heldCardTopLeftPx by remember { mutableStateOf(Offset.Zero) }
  var heldGrabOffsetPx by remember { mutableStateOf(Offset.Zero) }

  val orderedCards =
    workingOrder.mapNotNull { cardsByTag[it] } + rawCards.filter { it.tag !in workingOrder }

  Column(modifier = Modifier.fillMaxWidth()) {
    SectionHeaderLabel(
      title = LocalizedStrings.sectionAtmosphericMatrix(lang),
      trailingHint = if (draggingTag != null) LocalizedStrings.dragHintDrop(lang) else LocalizedStrings.dragHintHold(lang),
    )
    Spacer(modifier = Modifier.height(10.dp))

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val spacingDp = 8.dp
      val spacingPx = with(density) { spacingDp.toPx() }
      val cardWidthDp = (maxWidth - spacingDp * (columns - 1)) / columns
      val cardWidthPx = with(density) { cardWidthDp.toPx() }
      val defaultCardHeightPx = with(density) { 104.dp.roundToPx() }
      val defaultDrawerHeightPx = with(density) { 196.dp.roundToPx() }

      val cardHeightsPx = remember { mutableStateMapOf<String, Int>() }
      val drawerHeightsPx = remember { mutableStateMapOf<String, Int>() }
      var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

      val totalRows = (orderedCards.size + columns - 1) / columns
      val rowTopPx = FloatArray(totalRows)
      val rowHeightPx = FloatArray(totalRows)
      val slotTopLeftByTag = HashMap<String, Offset>(orderedCards.size)
      val drawerTopByTag = HashMap<String, Float>()

      var cursorY = 0f
      for (r in 0 until totalRows) {
        val startIdx = r * columns
        val endIdx = minOf(startIdx + columns, orderedCards.size)
        val rHeight =
          (startIdx until endIdx)
            .maxOfOrNull { idx ->
              (cardHeightsPx[orderedCards[idx].tag] ?: defaultCardHeightPx).toFloat()
            }
            ?: defaultCardHeightPx.toFloat()

        rowTopPx[r] = cursorY
        rowHeightPx[r] = rHeight

        for (c in 0 until (endIdx - startIdx)) {
          val card = orderedCards[startIdx + c]
          slotTopLeftByTag[card.tag] = Offset(c * (cardWidthPx + spacingPx), cursorY)
        }

        cursorY += rHeight + spacingPx

        if (draggingTag == null) {
          for (idx in startIdx until endIdx) {
            val rowCard = orderedCards[idx]
            if (rowCard.tag in expandedMetricTags) {
              drawerTopByTag[rowCard.tag] = cursorY
              val dHeight = (drawerHeightsPx[rowCard.tag] ?: defaultDrawerHeightPx).toFloat()
              cursorY += dHeight + spacingPx
            }
          }
        }
      }

      val rawGridHeightPx = (cursorY - spacingPx).coerceAtLeast(defaultCardHeightPx.toFloat())
      val animatedGridHeight =
        animateFloatAsState(
          targetValue = rawGridHeightPx,
          animationSpec =
            spring(
              stiffness = Spring.StiffnessMediumLow,
              dampingRatio = Spring.DampingRatioNoBouncy,
            ),
          label = "matrix_container_height",
        )

      val latestLayoutSnapshot by
        rememberUpdatedState(
          MatrixGridLayoutSnapshot(
            orderedTags = orderedCards.map { it.tag },
            rowTopPx = rowTopPx,
            rowHeightPx = rowHeightPx,
            slotTopLeftByTag = slotTopLeftByTag,
            drawerTopByTag = drawerTopByTag,
          )
        )
      val latestPersistedOrder by rememberUpdatedState(cardOrder)

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .layout { measurable, constraints ->
              val height = animatedGridHeight.value.roundToInt().coerceAtLeast(0)
              val placeable =
                measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
              layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .onGloballyPositioned { coords ->
              if (coords.isAttached) gridCoords = coords
            }
      ) {
        // Highlighted empty target slot indicator that glides to the open slot where the held card will land
        val activeDragTag = draggingTag
        if (activeDragTag != null) {
          val targetTopLeft = slotTopLeftByTag[activeDragTag] ?: Offset.Zero
          val dragSlotIdx = orderedCards.indexOfFirst { it.tag == activeDragTag }.coerceAtLeast(0)
          val dragRow = dragSlotIdx / columns
          val targetSlotHeightDp =
            with(density) {
              rowHeightPx.getOrElse(dragRow) { defaultCardHeightPx.toFloat() }.toDp()
            }
          val animatedPlaceholderOffset by
            animateIntOffsetAsState(
              targetValue =
                IntOffset(targetTopLeft.x.roundToInt(), targetTopLeft.y.roundToInt()),
              animationSpec =
                spring(
                  stiffness = Spring.StiffnessMediumLow,
                  dampingRatio = Spring.DampingRatioNoBouncy,
                ),
              label = "drop_slot_placeholder",
            )

          Box(
            modifier =
              Modifier.width(cardWidthDp)
                .height(targetSlotHeightDp)
                .zIndex(0f)
                .offset { animatedPlaceholderOffset }
                .border(1.5.dp, tokens.accentPrimary.copy(alpha = 0.72f))
                .background(tokens.accentSoftFill.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "DROP HERE",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.accentPrimary,
            )
          }
        }

        // All 8 metric cards kept inside the same Box container so cross-row dragging never interrupts gestures
        orderedCards.forEach { card ->
          key(card.tag) {
            val originalIndex = rawCards.indexOfFirst { it.tag == card.tag }.coerceAtLeast(0)
            val swatch = tokens.blockSwatches[originalIndex % tokens.blockSwatches.size]
            val isExpanded = card.tag in expandedMetricTags
            val isDragged = draggingTag == card.tag
            val isAnyDragging = draggingTag != null
            val targetSlot = slotTopLeftByTag[card.tag] ?: Offset.Zero

            val animatedOffset by
              animateIntOffsetAsState(
                targetValue =
                  if (isDragged) {
                    IntOffset(heldCardTopLeftPx.x.roundToInt(), heldCardTopLeftPx.y.roundToInt())
                  } else {
                    IntOffset(targetSlot.x.roundToInt(), targetSlot.y.roundToInt())
                  },
                animationSpec =
                  if (isDragged) {
                    snap()
                  } else {
                    spring(
                      stiffness = Spring.StiffnessMediumLow,
                      dampingRatio = Spring.DampingRatioNoBouncy,
                    )
                  },
                label = "card_slot_${card.tag}",
              )

            var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

            Box(
              modifier =
                Modifier.width(cardWidthDp)
                  .zIndex(if (isDragged) 25f else 1f)
                  .offset { animatedOffset }
                  .onGloballyPositioned { coords ->
                    if (coords.isAttached) itemCoords = coords
                  }
                  .onSizeChanged { size ->
                    if (size.height > 0) {
                      cardHeightsPx[card.tag] = size.height
                    }
                  }
                  .graphicsLayer {
                    if (isDragged) {
                      scaleX = 1.04f
                      scaleY = 1.04f
                    }
                  }
                  .pointerInput(card.tag, columns, cardWidthPx, spacingPx) {
                    detectDragGesturesAfterLongPress(
                      onDragStart = { downOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val gCoords = gridCoords?.takeIf { it.isAttached }
                        val iCoords = itemCoords?.takeIf { it.isAttached }
                        val startSlot =
                          if (gCoords != null && iCoords != null) {
                            gCoords.localPositionOf(iCoords, Offset.Zero)
                          } else {
                            latestLayoutSnapshot.slotTopLeftByTag[card.tag] ?: Offset.Zero
                          }
                        heldGrabOffsetPx = downOffset
                        heldCardTopLeftPx = startSlot
                        draggingTag = card.tag
                      },
                      onDrag = { change, dragAmount ->
                        change.consume()
                        val gCoords = gridCoords?.takeIf { it.isAttached }
                        val iCoords = itemCoords?.takeIf { it.isAttached }
                        val fingerInGrid =
                          if (gCoords != null && iCoords != null) {
                            gCoords.localPositionOf(iCoords, change.position)
                          } else {
                            heldCardTopLeftPx + heldGrabOffsetPx + dragAmount
                          }
                        heldCardTopLeftPx = fingerInGrid - heldGrabOffsetPx

                        val snapshot = latestLayoutSnapshot
                        val heldHeight =
                          (cardHeightsPx[card.tag] ?: defaultCardHeightPx).toFloat()
                        val heldCenter =
                          Offset(
                            heldCardTopLeftPx.x + cardWidthPx * 0.5f,
                            heldCardTopLeftPx.y + heldHeight * 0.5f,
                          )
                        val hoverPoint = (fingerInGrid + heldCenter) * 0.5f

                        val currentTags = snapshot.orderedTags
                        val fromIdx = currentTags.indexOf(card.tag)
                        if (fromIdx != -1) {
                          val fromRow = fromIdx / columns
                          val fromCol = fromIdx % columns
                          val fromCenter =
                            Offset(
                              fromCol * (cardWidthPx + spacingPx) + cardWidthPx * 0.5f,
                              snapshot.rowTopPx.getOrElse(fromRow) { 0f } +
                                snapshot.rowHeightPx.getOrElse(fromRow) { heldHeight } * 0.5f,
                            )
                          val hysteresisPx = 10.dp.toPx()
                          val distFrom =
                            kotlin.math.hypot(
                              hoverPoint.x - fromCenter.x,
                              hoverPoint.y - fromCenter.y,
                            )

                          var bestTargetIdx = -1
                          var bestDist = Float.MAX_VALUE
                          for (candidateIdx in currentTags.indices) {
                            if (candidateIdx == fromIdx) continue
                            val cRow = candidateIdx / columns
                            val cCol = candidateIdx % columns
                            val cX = cCol * (cardWidthPx + spacingPx)
                            val cY = snapshot.rowTopPx.getOrElse(cRow) { 0f }
                            val cH = snapshot.rowHeightPx.getOrElse(cRow) { heldHeight }
                            val inSlotBounds =
                              hoverPoint.x in
                                (cX - spacingPx * 0.5f)..(cX + cardWidthPx + spacingPx * 0.5f) &&
                                hoverPoint.y in
                                  (cY - spacingPx * 0.5f)..(cY + cH + spacingPx * 0.5f)
                            if (inSlotBounds) {
                              val cCenter = Offset(cX + cardWidthPx * 0.5f, cY + cH * 0.5f)
                              val distCandidate =
                                kotlin.math.hypot(
                                  hoverPoint.x - cCenter.x,
                                  hoverPoint.y - cCenter.y,
                                )
                              if (
                                distCandidate + hysteresisPx < distFrom &&
                                  distCandidate < bestDist
                              ) {
                                bestDist = distCandidate
                                bestTargetIdx = candidateIdx
                              }
                            }
                          }

                          if (bestTargetIdx != -1) {
                            workingOrder =
                              reorderAtmosphericCardsOnHover(
                                currentTags = currentTags,
                                movingTag = card.tag,
                                targetIndex = bestTargetIdx,
                              )
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          }
                        }
                      },
                      onDragEnd = {
                        val finalOrder = latestLayoutSnapshot.orderedTags
                        draggingTag = null
                        if (finalOrder != latestPersistedOrder) {
                          onUpdateCardOrder(finalOrder)
                        }
                      },
                      onDragCancel = {
                        draggingTag = null
                        workingOrder = latestPersistedOrder
                      },
                    )
                  }
            ) {
              BlockyEnterReveal(
                index = originalIndex + 2,
                modifier = Modifier.fillMaxWidth(),
              ) {
                PixelBlockContainer(
                  modifier = Modifier.fillMaxWidth().testTag(card.tag),
                  isExpanded = isExpanded || isDragged,
                  isHighlighted = isDragged,
                  fillOverride =
                    when {
                      isDragged -> tokens.accentSoftFill
                      isExpanded -> tokens.surfaceElevated
                      else -> tokens.surfaceTranslucent
                    },
                  contentPadding = PaddingValues(13.dp),
                  onClick = {
                    if (!isAnyDragging) {
                      onToggleExpandMetric(card.tag)
                    }
                  },
                ) {
                  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        BlockySmallIcon(
                          kind = card.icon,
                          tint = if (isDragged) tokens.accentPrimary else tokens.inkSecondary,
                          size = 15.dp,
                        )
                        com.example.ui.components.BlockyMarqueeText(
                          text = card.title,
                          style = MaterialTheme.typography.labelSmall,
                          color = if (isDragged) tokens.inkPrimary else tokens.inkMuted,
                        )
                      }
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                      ) {
                        Text(
                          text = if (isExpanded) "−" else "+",
                          style = MaterialTheme.typography.labelSmall,
                          color =
                            if (isExpanded || isDragged) tokens.accentPrimary else tokens.inkMuted,
                        )
                        Box(modifier = Modifier.size(10.dp).background(swatch))
                      }
                    }

                    com.example.ui.components.BlockyMarqueeText(
                      text = card.primaryValue,
                      style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                      color = tokens.inkPrimary
                    )

                    com.example.ui.components.BlockyMarqueeText(
                      text = card.secondaryDetail,
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.inkSecondary
                    )
                  }
                }
              }
            }
          }
        }

        // Expanded architectural detail drawers positioned directly below each corresponding card's row
        if (draggingTag == null) {
          orderedCards.forEach { activeCard ->
            if (activeCard.tag in expandedMetricTags) {
              key("${activeCard.tag}_expanded") {
                val drawerTopPx = drawerTopByTag[activeCard.tag] ?: 0f
                val animatedDrawerOffset by
                  animateIntOffsetAsState(
                    targetValue = IntOffset(0, drawerTopPx.roundToInt()),
                    animationSpec =
                      spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioNoBouncy,
                      ),
                    label = "drawer_slot_${activeCard.tag}",
                  )

                val drawerReveal = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                  drawerReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                  )
                }

                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .zIndex(2f)
                      .offset { animatedDrawerOffset }
                      .onSizeChanged { size ->
                        if (size.height > 0) {
                          drawerHeightsPx[activeCard.tag] = size.height
                        }
                      }
                      .graphicsLayer {
                        val p = drawerReveal.value
                        alpha = p
                        translationY = (1f - p) * (-8.dp.toPx())
                      }
                ) {
                  PixelBlockContainer(
                    modifier = Modifier.fillMaxWidth().testTag("${activeCard.tag}_expanded"),
                    isExpanded = true,
                    fillOverride = tokens.surfaceElevated,
                    contentPadding = PaddingValues(12.dp),
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          BlockySmallIcon(
                            kind = activeCard.icon,
                            tint = tokens.accentPrimary,
                            size = 15.dp,
                          )
                          Text(
                            text = "${activeCard.title} · ${activeCard.primaryValue}",
                            style =
                              MaterialTheme.typography.labelMedium.copy(
                                fontFamily = SilkscreenFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                              ),
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Text(
                          text = "[× CLOSE]",
                          style = MaterialTheme.typography.labelSmall,
                          color = tokens.accentPrimary,
                          modifier = Modifier.clickable { onToggleExpandMetric(activeCard.tag) },
                        )
                      }

                      Box(
                        modifier =
                          Modifier.fillMaxWidth()
                            .border(1.dp, tokens.gridBorder)
                            .background(tokens.background)
                            .padding(10.dp)
                      ) {
                        activeCard.expandedVisual()
                      }

                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        activeCard.expandedFacts.forEach { (k, v) ->
                          Box(modifier = Modifier.weight(1f)) {
                            DayDetailStat(label = k, value = v)
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WeeklyArchitecturalReportSection(
  daily: List<DailyPoint>,
  expandedDayIndex: Int?,
  useFahrenheit: Boolean,
  lang: AppLanguage,
  onToggleExpandDay: (Int) -> Unit,
) {
  val tokens = LocalGridcastTokens.current
  if (daily.isEmpty()) return

  val weekMinC = daily.minOf { it.tempMinC }
  val weekMaxC = daily.maxOf { it.tempMaxC }

  Column(modifier = Modifier.fillMaxWidth().testTag("daily_forecast_list")) {
    SectionHeaderLabel(title = LocalizedStrings.sectionWeeklyReport(lang))
    Spacer(modifier = Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      daily.forEachIndexed { idx, day ->
        val isExpanded = expandedDayIndex == idx
        val swatch = tokens.blockSwatches[idx % tokens.blockSwatches.size]
        val daySunrise = clockTime(day.sunriseIso)
        val daySunset = clockTime(day.sunsetIso)

        BlockyEnterReveal(index = idx + 3) {
          PixelBlockContainer(
            modifier = Modifier.fillMaxWidth().testTag("day_row_$idx"),
            isExpanded = isExpanded,
            fillOverride = if (isExpanded) tokens.surfaceElevated else tokens.surfaceTranslucent,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = { onToggleExpandDay(idx) },
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.width(86.dp),
                ) {
                  Box(modifier = Modifier.size(10.dp).background(swatch))
                  Spacer(modifier = Modifier.width(8.dp))
                  Column {
                    Text(
                      text = day.dayLabel,
                      style = MaterialTheme.typography.titleMedium,
                      color = tokens.inkPrimary,
                    )
                    Text(
                      text = day.dateShort,
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.inkMuted,
                    )
                  }
                }

                androidx.compose.animation.AnimatedContent(
                  targetState = isExpanded,
                  label = "daily_card_header_transition",
                ) { expanded ->
                  if (!expanded) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      BlockyWeatherIcon(
                        condition = day.condition,
                        size = 22.dp,
                        animated = false,
                      )
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text = "${day.tempMinC.toDisplayTemp(useFahrenheit)}°",
                          style = MaterialTheme.typography.bodyMedium,
                          color = tokens.inkMuted,
                        )
                        PixelThermalRangeBar(
                          dayMinC = day.tempMinC,
                          dayMaxC = day.tempMaxC,
                          weekMinC = weekMinC,
                          weekMaxC = weekMaxC,
                          isExpanded = false,
                          modifier = Modifier.width(64.dp).height(9.dp),
                        )
                        Text(
                          text = "${day.tempMaxC.toDisplayTemp(useFahrenheit)}°",
                          style = MaterialTheme.typography.titleMedium,
                          color = tokens.inkPrimary,
                        )
                        Icon(
                          imageVector = Icons.Filled.KeyboardArrowDown,
                          contentDescription = null,
                          tint = tokens.inkMuted,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }
                  } else {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .border(1.dp, tokens.accentPrimary.copy(alpha = 0.55f))
                          .background(tokens.accentSoftFill)
                          .padding(horizontal = 8.dp, vertical = 3.dp)
                      ) {
                        Text(
                          text = LocalizedStrings.conditionLabel(day.condition.displayTitle, lang),
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                          ),
                          color = tokens.accentPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }

              AnimatedVisibility(
                visible = isExpanded,
                enter =
                  expandVertically(animationSpec = tween(540, easing = FastOutSlowInEasing)) +
                    slideInVertically(animationSpec = tween(500, easing = FastOutSlowInEasing)) {
                      -it / 6
                    } +
                    fadeIn(tween(400, delayMillis = 60)),
                exit =
                  shrinkVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    fadeOut(tween(140)),
              ) {
                Column(
                  modifier =
                    Modifier.fillMaxWidth()
                      .padding(top = 10.dp)
                      .border(1.dp, tokens.gridBorder)
                      .background(tokens.background)
                      .padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  com.example.ui.components.BlockyDayMiniReport(
                    day = day,
                    useFahrenheit = useFahrenheit,
                    lang = lang,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                  )
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .border(1.dp, tokens.gridBorder)
                      .background(tokens.surfaceElevated)
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      BlockySmallIcon(
                        kind = BlockyMetricIcon.SOLAR,
                        tint = tokens.accentPrimary,
                        size = 12.dp,
                      )
                      Text(
                        text = "SUNRISE $daySunrise · SUNSET $daySunset",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tokens.inkSecondary,
                      )
                    }
                    Text(
                      text = "FEELS ${day.apparentMinC.toDisplayTemp(useFahrenheit)}°..${day.apparentMaxC.toDisplayTemp(useFahrenheit)}°",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = tokens.accentPrimary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DayDetailStat(label: String, value: String) {
  val tokens = LocalGridcastTokens.current
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = tokens.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    com.example.ui.components.BlockyMarqueeText(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
      color = tokens.inkPrimary
    )
  }
}

@Composable
private fun SectionHeaderLabel(
  title: String,
  trailingHint: String? = null,
) {
  val tokens = LocalGridcastTokens.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(modifier = Modifier.size(10.dp).background(tokens.inkPrimary))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = tokens.inkPrimary,
      )
    }
    if (trailingHint != null) {
      Text(
        text = trailingHint,
        style = MaterialTheme.typography.labelSmall,
        color = tokens.inkMuted,
      )
    }
  }
}

private data class MetricCardData(
  val tag: String,
  val icon: BlockyMetricIcon,
  val title: String,
  val primaryValue: String,
  val secondaryDetail: String,
  val ratio: Float,
  val expandedVisual: @Composable () -> Unit,
  val expandedFacts: List<Pair<String, String>>,
)

private fun windBeaufortLabel(kmh: Double): String =
  when {
    kmh < 6.0 -> "Calm Air"
    kmh < 20.0 -> "Light Breeze"
    kmh < 39.0 -> "Fresh Breeze"
    kmh < 62.0 -> "Strong Wind"
    else -> "Gale Force"
  }

private fun humidityComfortLabel(humidity: Int): String =
  when {
    humidity < 30 -> "Dry Air"
    humidity <= 65 -> "Comfortable"
    humidity <= 80 -> "Humid"
    else -> "Very Muggy"
  }

private fun uvCategoryLabel(uv: Double): String =
  when {
    uv < 3.0 -> "Low"
    uv < 6.0 -> "Moderate"
    uv < 8.0 -> "High"
    uv < 11.0 -> "Very High"
    else -> "Extreme"
  }

private fun aqiStatusLabel(aqi: Int): String =
  when {
    aqi <= 50 -> "Good"
    aqi <= 100 -> "Moderate"
    aqi <= 150 -> "Unhealthy for Sensitive Groups"
    aqi <= 200 -> "Unhealthy"
    aqi <= 300 -> "Very Unhealthy"
    else -> "Hazardous"
  }

private fun formatTimeShort(millis: Long): String {
  val fmt = SimpleDateFormat("HH:mm", Locale.US)
  return fmt.format(Date(millis))
}

private fun computeSolarProgress(sunriseIso: String?, sunsetIso: String?, timezone: String): Float {
  if (sunriseIso.isNullOrBlank() || sunsetIso.isNullOrBlank()) return 0.5f
  val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
  fmt.timeZone = java.util.TimeZone.getTimeZone(timezone)
  val rise = runCatching { fmt.parse(sunriseIso.take(16))?.time }.getOrNull() ?: return 0.5f
  val set = runCatching { fmt.parse(sunsetIso.take(16))?.time }.getOrNull() ?: return 0.5f
  val now = System.currentTimeMillis()
  if (set <= rise) return 0.5f
  return ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
}

private fun clockTime(iso: String?): String =
  iso?.substringAfter('T', "")?.take(5)?.ifEmpty { null } ?: "--:--"
