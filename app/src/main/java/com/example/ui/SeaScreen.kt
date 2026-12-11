package com.example.ui

import android.Manifest
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.simulation.GyroMode
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SeaFoamInk
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SunAmber
import com.example.wallpaper.SeaWallpaperService
import kotlin.math.abs

@Composable
fun SeaScreen(
    viewModel: SeaViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val safeTopPx = WindowInsets.safeDrawing.getTop(density)
    viewModel.renderer.safeTopPx = safeTopPx
    var showWallpaperSetup by remember { mutableStateOf(false) }
    var wallpaperStatus by remember { mutableStateOf(readWallpaperPlacementStatus(context)) }
    var splashTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(4500L)
        splashTimedOut = true
    }

    BackHandler(
        enabled = showWallpaperSetup ||
            uiState.showGuideDialog ||
            uiState.showPresetsMenu ||
            uiState.isFramingHomeCenter ||
            uiState.isControlsOpen,
    ) {
        when {
            showWallpaperSetup -> showWallpaperSetup = false
            uiState.showGuideDialog -> viewModel.onCloseGuide()
            uiState.showPresetsMenu -> viewModel.onClosePresets()
            uiState.isFramingHomeCenter -> viewModel.onCancelFramingHomeCenter()
            uiState.isControlsOpen -> viewModel.toggleControls()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onLocationPermissionResult(granted)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    wallpaperStatus = readWallpaperPlacementStatus(context)
                    viewModel.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> viewModel.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OceanAbyss),
    ) {
        SeaGlSurfaceView(
            renderer = viewModel.renderer,
            onDragLook = viewModel::onDragLook,
            onDoubleTapReset = viewModel::onDoubleTapResetLook,
            modifier = Modifier
                .fillMaxSize()
                .testTag("sea_gl_surface"),
        )

        AnimatedVisibility(
            visible = !uiState.isSceneReady && !splashTimedOut && uiState.glError == null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(520)),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.ic_sea_sky_foreground_1795544045862),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x6606101C),
                                    Color(0x44102238),
                                    Color(0xAA06101C),
                                ),
                            ),
                        ),
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .widthIn(max = 460.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            color = SunAmber,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.startup_calibrating_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SeaFoamInk,
                            )
                            Text(
                                text = stringResource(R.string.startup_calibrating_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = SeaFoamInk.copy(alpha = 0.82f),
                            )
                        }
                    }
                }
            }
        }

        val glErr = uiState.glError
        if (glErr != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF37506E), Color(0xFF0E2236)),
                        ),
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${stringResource(R.string.error_gl_unavailable)}\n$glErr",
                    style = MaterialTheme.typography.titleMedium,
                    color = SeaFoamInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("gl_error_message"),
                )
            }
        }

        if (uiState.showFps) {
            val stats = uiState.fpsStats
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 12.dp)
                    .testTag("fps_hud"),
                shape = RoundedCornerShape(999.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                Text(
                    text = "${stats.fps} к/с · сцена ${stats.sceneWidth}×${stats.sceneHeight} · экран ${stats.screenWidth}×${stats.screenHeight}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SeaFoamInk.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Top-right floating HUD actions: presets, live wallpaper, quick gyroscope toggle, settings button
        if (!uiState.isFramingHomeCenter) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 12.dp, top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            Surface(
                onClick = viewModel::onOpenPresets,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_presets_button"),
                shape = RoundedCornerShape(999.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SunAmber.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.action_presets),
                        tint = SunAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_presets),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SeaFoamInk,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            wallpaperStatus = readWallpaperPlacementStatus(context)
                            showWallpaperSetup = true
                        })
                    }
                    .testTag("quick_wallpaper_button"),
                shape = CircleShape,
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = stringResource(R.string.action_set_wallpaper),
                        tint = SeaFoamInk,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            val gyroMode = uiState.seaState.gyroMode
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { viewModel.onToggleGyro() })
                    }
                    .testTag("quick_gyro_button"),
                shape = CircleShape,
                color = when (gyroMode) {
                    GyroMode.OFF -> GlassSurface
                    GyroMode.HORIZON -> SkyCyan.copy(alpha = 0.28f)
                    GyroMode.FULL -> OceanBlue
                },
                border = BorderStroke(
                    1.dp,
                    when (gyroMode) {
                        GyroMode.OFF -> GlassBorder
                        GyroMode.HORIZON -> SkyCyan
                        GyroMode.FULL -> OceanBlue
                    },
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = stringResource(R.string.action_gyro),
                        tint = when (gyroMode) {
                            GyroMode.OFF -> SeaFoamInk
                            GyroMode.HORIZON -> SkyCyan
                            GyroMode.FULL -> Color.White
                        },
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { viewModel.toggleControls() },
                            onDoubleTap = { viewModel.toggleFps() },
                        )
                    }
                    .testTag("settings_button"),
                shape = CircleShape,
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (uiState.isControlsOpen) Icons.Rounded.Close else Icons.Rounded.Tune,
                        contentDescription = stringResource(
                            if (uiState.isControlsOpen) R.string.cd_close_settings else R.string.cd_settings,
                        ),
                        tint = SeaFoamInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        }

        AnimatedVisibility(
            visible = uiState.isFramingHomeCenter,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            val s = uiState.seaState
            val pages = s.screenCount.coerceIn(2, 9)
            val home = s.homeScreenIndex.coerceIn(1, pages)
            Surface(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .testTag("framing_bar"),
                shape = RoundedCornerShape(20.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${stringResource(R.string.framing_hint_title, home, pages)} · ${s.cam.toInt()}°",
                        style = MaterialTheme.typography.titleSmall,
                        color = SeaFoamInk,
                    )
                    Text(
                        text = stringResource(R.string.framing_hint_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = SeaFoamInk.copy(alpha = 0.8f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::onCancelFramingHomeCenter,
                            border = BorderStroke(1.dp, GlassBorder),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("cancel_home_frame_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = SeaFoamInk,
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.onSaveHomeCenterFrame()
                                Toast.makeText(
                                    context,
                                    "Ключевой кадр сохранён",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBlue,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("save_home_frame_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_save_frame))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isControlsOpen && !uiState.isFramingHomeCenter,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                slideOutVertically(targetOffsetY = { it / 4 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            ControlsPanel(
                uiState = uiState,
                onToggleAuto = {
                    viewModel.onAutoButtonClicked {
                        viewModel.suppressNextRestartPresets()
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                onToggleGyro = viewModel::onToggleGyro,
                onSelectGyroMode = viewModel::onSelectGyroMode,
                onWaveBobChanged = viewModel::onWaveBobChanged,
                onCallShip = viewModel::onCallShip,
                onSetLiveWallpaper = {
                    wallpaperStatus = readWallpaperPlacementStatus(context)
                    showWallpaperSetup = true
                },
                onFrameAllDay = { viewModel.onFrameAllTogether(night = false) },
                onFrameTwilightMoon = viewModel::onFrameTwilightMoon,
                onFrameAugustNight = viewModel::onFrameAugustNight,
                onFrameCloudyNight = viewModel::onFrameCloudyNight,
                onFrameAllNight = { viewModel.onFrameAllTogether(night = true) },
                onToggleScenicMoon = viewModel::onToggleScenicMoon,
                onSelectSunsetMode = viewModel::onSelectSunsetMode,
                onSelectRainbow = viewModel::onSelectRainbow,
                onSelectWeatherPreset = viewModel::onSelectWeatherPreset,
                onSelectTimePreset = viewModel::onSelectTimePreset,
                onTimeChanged = viewModel::onTimeChanged,
                onWindChanged = viewModel::onWindChanged,
                onCloudChanged = viewModel::onCloudChanged,
                onRainChanged = viewModel::onRainChanged,
                onFogChanged = viewModel::onFogChanged,
                onCamChanged = viewModel::onCamChanged,
                onToggleLh = viewModel::onToggleLh,
                onSelectLhMode = viewModel::onSelectLhMode,
                onSelectLhStyle = viewModel::onSelectLhStyle,
                onToggleShip = viewModel::onToggleShip,
                onToggleBirds = viewModel::onToggleBirds,
                onToggleDrops = viewModel::onToggleDrops,
                onToggleFastShip = viewModel::onToggleFastShip,
                onToggleRealTime = viewModel::onToggleRealTime,
                onToggleFastDay = viewModel::onToggleFastDay,
                onToggleFps = viewModel::toggleFps,
                onSelectScrollMode = viewModel::onSelectScrollMode,
                onScreenCountChanged = viewModel::onScreenCountChanged,
                onApplyDetectedScreenCount = viewModel::onApplyDetectedScreenCount,
                onSelectHomeScreen = viewModel::onSelectHomeScreen,
                onStartFramingHomeCenter = viewModel::onStartFramingHomeCenter,
                onScrollSpanChanged = viewModel::onScrollSpanChanged,
                onToggleScrollReverse = viewModel::onToggleScrollReverse,
                onPreviewScreen = viewModel::onPreviewScreen,
                onSelectColorProfile = viewModel::onSelectColorProfile,
                onToggleWeatherHud = viewModel::onToggleWeatherHud,
                onWeatherHudTopChanged = viewModel::onWeatherHudTopChanged,
                onCityQueryChanged = viewModel::onCityQueryChanged,
                onSearchCity = viewModel::onSearchCity,
                onQualityChanged = viewModel::onQualityChanged,
                onSelectShip = viewModel::onSelectShip,
                onSelectShipRotationMode = viewModel::onSelectShipRotationMode,
                onSelectShipQuality = viewModel::onSelectShipQuality,
                onOpenGuide = viewModel::onOpenGuide,
                onNightShadeChanged = viewModel::onNightShadeChanged,
                onSelectSunPathMode = viewModel::onSelectSunPathMode,
                onSunsetWaterPosChanged = viewModel::onSunsetWaterPosChanged,
                onSelectMoonPathMode = viewModel::onSelectMoonPathMode,
                onMoonWaterPosChanged = viewModel::onMoonWaterPosChanged,
                onPreviewMoon = viewModel::onPreviewMoon,
                liveShipProvider = { viewModel.renderer.liveShipSnapshot },
                onUnlockHiddenMenu = viewModel::unlockHiddenMenu,
            )
        }

        val hasExploreOffset = !uiState.isFramingHomeCenter &&
            !uiState.isControlsOpen &&
            !uiState.showPresetsMenu &&
            !uiState.showGuideDialog &&
            (abs(uiState.exploreYaw) > 0.2 || abs(uiState.explorePitch) > 0.2)

        AnimatedVisibility(
            visible = hasExploreOffset,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Surface(
                onClick = viewModel::onResetExplore,
                shape = RoundedCornerShape(999.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("explore_reset_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.explore_active_hint),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SeaFoamInk.copy(alpha = 0.88f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = SkyCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.explore_reset_frame),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SkyCyan,
                    )
                }
            }
        }

        if (uiState.showPresetsMenu) {
            PresetsDialog(
                activePresetId = uiState.activePresetId,
                customSlots = uiState.customSlots,
                onDismiss = viewModel::onClosePresets,
                onSelectPreset = { presetId ->
                    viewModel.onSelectPreset(presetId) {
                        viewModel.suppressNextRestartPresets()
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                onSaveCustomSlot = viewModel::onSaveCustomSlot,
                onRenameCustomSlot = viewModel::onRenameCustomSlot,
                onOpenGuide = {
                    viewModel.onClosePresets()
                    viewModel.onOpenGuide()
                },
            )
        }

        if (uiState.showGuideDialog) {
            GuideDialog(
                onDismiss = viewModel::onCloseGuide,
                onOpenPresets = {
                    viewModel.onCloseGuide()
                    viewModel.onOpenPresets()
                },
                isCheckingUpdates = uiState.isCheckingUpdates,
                updateStatusText = uiState.updateStatusText,
                updateApkUrl = uiState.updateApkUrl,
                onCheckUpdates = viewModel::onCheckUpdates,
                onDownloadUpdate = { url ->
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Не удалось открыть ссылку загрузки", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }

        if (showWallpaperSetup) {
            WallpaperSetupDialog(
                status = wallpaperStatus,
                onDismiss = { showWallpaperSetup = false },
                onOpenDirectPicker = {
                    viewModel.suppressNextRestartPresets()
                    launchLiveWallpaperPicker(context)
                },
                onOpenLiveChooser = {
                    viewModel.suppressNextRestartPresets()
                    launchLiveWallpaperChooser(context)
                },
                onOpenSystemWallpaperChooser = {
                    viewModel.suppressNextRestartPresets()
                    launchSystemWallpaperChooser(context)
                },
            )
        }
    }
}

private fun launchLiveWallpaperPicker(context: Context) {
    val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, SeaWallpaperService::class.java),
        )
    }
    try {
        context.startActivity(directIntent)
    } catch (_: ActivityNotFoundException) {
        launchLiveWallpaperChooser(context)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            context.getString(R.string.status_wallpaper_picker_error),
            Toast.LENGTH_LONG,
        ).show()
    }
}

private fun launchLiveWallpaperChooser(context: Context) {
    try {
        context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
    } catch (_: Exception) {
        launchSystemWallpaperChooser(context)
    }
}

private fun launchSystemWallpaperChooser(context: Context) {
    try {
        val pickIntent = Intent(Intent.ACTION_SET_WALLPAPER)
        context.startActivity(Intent.createChooser(pickIntent, context.getString(R.string.action_set_wallpaper)))
    } catch (_: Exception) {
        Toast.makeText(
            context,
            context.getString(R.string.status_wallpaper_picker_error),
            Toast.LENGTH_LONG,
        ).show()
    }
}
