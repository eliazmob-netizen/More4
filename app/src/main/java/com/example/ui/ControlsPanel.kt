package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sailing
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import android.content.Intent
import android.net.Uri
import kotlin.math.abs
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.simulation.AtmosphereMath
import com.example.simulation.ColorProfile
import com.example.simulation.GyroMode
import com.example.simulation.LighthouseMode
import com.example.simulation.LighthouseStyle
import com.example.simulation.MoonPathMode
import com.example.simulation.QualityMode
import com.example.simulation.SeaRenderer
import com.example.simulation.ShipCatalog
import com.example.simulation.ShipId
import com.example.simulation.ShipQuality
import com.example.simulation.ShipRotationMode
import com.example.simulation.SunPathMode
import com.example.simulation.SunsetMode
import com.example.simulation.SunsetPalettes
import com.example.simulation.TimePreset
import com.example.simulation.WallpaperScrollMode
import com.example.simulation.WeatherPreset
import com.example.ui.theme.ChipBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SeaFoamInk
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SunAmber
import kotlin.math.roundToInt

private enum class SettingsTab { SKY, WEATHER, SHIPS, LIGHTHOUSE, WALLPAPER, HIDDEN }

@Composable
fun ControlsPanel(
    uiState: SeaUiState,
    onToggleAuto: () -> Unit,
    onToggleGyro: () -> Unit,
    onSelectGyroMode: (GyroMode) -> Unit = {},
    onWaveBobChanged: (Double) -> Unit = {},
    onCallShip: () -> Unit,
    onSetLiveWallpaper: () -> Unit,
    onFrameAllDay: () -> Unit,
    onFrameTwilightMoon: () -> Unit,
    onFrameAugustNight: () -> Unit,
    onFrameCloudyNight: () -> Unit,
    onFrameAllNight: () -> Unit,
    onToggleScenicMoon: (Boolean) -> Unit,
    onSelectSunsetMode: (SunsetMode) -> Unit,
    onSelectRainbow: () -> Unit,
    onSelectWeatherPreset: (WeatherPreset) -> Unit,
    onSelectTimePreset: (TimePreset) -> Unit,
    onTimeChanged: (Double) -> Unit,
    onWindChanged: (Double) -> Unit,
    onCloudChanged: (Double) -> Unit,
    onRainChanged: (Double) -> Unit,
    onFogChanged: (Double) -> Unit,
    onCamChanged: (Double) -> Unit,
    onToggleLh: (Boolean) -> Unit,
    onSelectLhMode: (LighthouseMode) -> Unit,
    onToggleShip: (Boolean) -> Unit,
    onToggleBirds: (Boolean) -> Unit,
    onToggleDrops: (Boolean) -> Unit,
    onToggleFastShip: (Boolean) -> Unit,
    onToggleRealTime: (Boolean) -> Unit,
    onToggleFastDay: (Boolean) -> Unit,
    onToggleFps: () -> Unit,
    onSelectScrollMode: (WallpaperScrollMode) -> Unit,
    onScreenCountChanged: (Int) -> Unit,
    onApplyDetectedScreenCount: () -> Unit,
    onSelectHomeScreen: (Int) -> Unit,
    onStartFramingHomeCenter: () -> Unit,
    onScrollSpanChanged: (Double) -> Unit,
    onToggleScrollReverse: (Boolean) -> Unit,
    onPreviewScreen: (Int?) -> Unit,
    onSelectColorProfile: (ColorProfile) -> Unit,
    onToggleWeatherHud: (Boolean) -> Unit,
    onWeatherHudTopChanged: (Double) -> Unit,
    onCityQueryChanged: (String) -> Unit,
    onSearchCity: () -> Unit,
    onQualityChanged: (QualityMode) -> Unit,
    onSelectShip: (ShipId) -> Unit = {},
    onSelectShipRotationMode: (ShipRotationMode) -> Unit = {},
    onSelectShipQuality: (ShipQuality) -> Unit = {},
    onSelectLhStyle: (LighthouseStyle) -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onNightShadeChanged: (Double) -> Unit = {},
    onSelectSunPathMode: (SunPathMode) -> Unit = {},
    onSunsetWaterPosChanged: (Double) -> Unit = {},
    onSelectMoonPathMode: (MoonPathMode) -> Unit = {},
    onMoonWaterPosChanged: (Double) -> Unit = {},
    onPreviewMoon: () -> Unit = {},
    liveShipProvider: () -> SeaRenderer.LiveShipSnapshot = { SeaRenderer.LiveShipSnapshot() },
    onUnlockHiddenMenu: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val s = uiState.seaState
    var selectedTab by remember { mutableStateOf(SettingsTab.SKY) }
    var headerTapCount by remember { mutableIntStateOf(0) }
    var lastHeaderTapMs by remember { mutableLongStateOf(0L) }

    Surface(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .heightIn(max = 660.dp)
            .testTag("controls_panel"),
        shape = RoundedCornerShape(20.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Compact panel header with title, current mode/time summary and Guide button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - lastHeaderTapMs > 4000L) {
                                headerTapCount = 0
                            }
                            lastHeaderTapMs = now
                            headerTapCount++
                            if (headerTapCount >= 10) {
                                headerTapCount = 0
                                onUnlockHiddenMenu()
                                selectedTab = SettingsTab.HIDDEN
                            }
                        },
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SeaFoamInk,
                    )
                    val modeLabel = when {
                        s.autoMode -> "Авто (GPS)"
                        s.realTime -> "По часам"
                        s.fastDay -> "Ускорение суток"
                        else -> "Вручную"
                    }
                    Text(
                        text = "${AtmosphereMath.formatHours(s.t)} · $modeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = SeaFoamInk.copy(alpha = 0.72f),
                    )
                }
                Surface(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(999.dp),
                    color = ChipBackground,
                    border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("open_guide_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = SkyCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.action_guide),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SeaFoamInk,
                        )
                    }
                }
            }

            // 5 compact category tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SettingsTabButton(
                    label = stringResource(R.string.tab_sky),
                    icon = Icons.Rounded.WbTwilight,
                    selected = selectedTab == SettingsTab.SKY,
                    onClick = { selectedTab = SettingsTab.SKY },
                    testTag = "tab_sky",
                )
                SettingsTabButton(
                    label = stringResource(R.string.tab_weather),
                    icon = Icons.Rounded.Cloud,
                    selected = selectedTab == SettingsTab.WEATHER,
                    onClick = { selectedTab = SettingsTab.WEATHER },
                    testTag = "tab_weather",
                )
                SettingsTabButton(
                    label = stringResource(R.string.tab_ships),
                    icon = Icons.Rounded.Sailing,
                    selected = selectedTab == SettingsTab.SHIPS,
                    onClick = { selectedTab = SettingsTab.SHIPS },
                    testTag = "tab_ships",
                )
                SettingsTabButton(
                    label = stringResource(R.string.tab_lighthouse),
                    icon = Icons.Rounded.Lightbulb,
                    selected = selectedTab == SettingsTab.LIGHTHOUSE,
                    onClick = { selectedTab = SettingsTab.LIGHTHOUSE },
                    testTag = "tab_lighthouse",
                )
                SettingsTabButton(
                    label = stringResource(R.string.tab_wallpaper),
                    icon = Icons.Rounded.Wallpaper,
                    selected = selectedTab == SettingsTab.WALLPAPER,
                    onClick = { selectedTab = SettingsTab.WALLPAPER },
                    testTag = "tab_wallpaper",
                )
                if (uiState.hiddenMenuUnlocked) {
                    SettingsTabButton(
                        label = stringResource(R.string.tab_hidden),
                        icon = Icons.Rounded.Visibility,
                        selected = selectedTab == SettingsTab.HIDDEN,
                        onClick = { selectedTab = SettingsTab.HIDDEN },
                        testTag = "tab_hidden",
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (selectedTab) {
                    SettingsTab.SKY -> {
                        SkyTabContent(
                            uiState = uiState,
                            onFrameAllDay = onFrameAllDay,
                            onFrameTwilightMoon = onFrameTwilightMoon,
                            onFrameAugustNight = onFrameAugustNight,
                            onFrameCloudyNight = onFrameCloudyNight,
                            onFrameAllNight = onFrameAllNight,
                            onSelectRainbow = onSelectRainbow,
                            onSelectTimePreset = onSelectTimePreset,
                            onTimeChanged = onTimeChanged,
                            onToggleRealTime = onToggleRealTime,
                            onToggleFastDay = onToggleFastDay,
                            onSelectSunsetMode = onSelectSunsetMode,
                            onSelectSunPathMode = onSelectSunPathMode,
                            onSunsetWaterPosChanged = onSunsetWaterPosChanged,
                            onSelectMoonPathMode = onSelectMoonPathMode,
                            onMoonWaterPosChanged = onMoonWaterPosChanged,
                            onToggleScenicMoon = onToggleScenicMoon,
                            onPreviewMoon = onPreviewMoon,
                        )
                    }
                    SettingsTab.WEATHER -> {
                        WeatherTabContent(
                            uiState = uiState,
                            onToggleAuto = onToggleAuto,
                            onCityQueryChanged = onCityQueryChanged,
                            onSearchCity = onSearchCity,
                            onSelectWeatherPreset = onSelectWeatherPreset,
                            onWindChanged = onWindChanged,
                            onCloudChanged = onCloudChanged,
                            onRainChanged = onRainChanged,
                            onFogChanged = onFogChanged,
                            onToggleBirds = onToggleBirds,
                            onToggleDrops = onToggleDrops,
                        )
                    }
                    SettingsTab.SHIPS -> {
                        ShipsTabContent(
                            uiState = uiState,
                            onCallShip = onCallShip,
                            onToggleShip = onToggleShip,
                            onToggleFastShip = onToggleFastShip,
                            onSelectShip = onSelectShip,
                            onSelectShipRotationMode = onSelectShipRotationMode,
                            onSelectShipQuality = onSelectShipQuality,
                        )
                    }
                    SettingsTab.LIGHTHOUSE -> {
                        LighthouseTabContent(
                            uiState = uiState,
                            onToggleLh = onToggleLh,
                            onSelectLhMode = onSelectLhMode,
                            onSelectLhStyle = onSelectLhStyle,
                        )
                    }
                    SettingsTab.WALLPAPER -> {
                        WallpaperTabContent(
                            uiState = uiState,
                            onSetLiveWallpaper = onSetLiveWallpaper,
                            onStartFramingHomeCenter = onStartFramingHomeCenter,
                            onCamChanged = onCamChanged,
                            onSelectGyroMode = onSelectGyroMode,
                            onWaveBobChanged = onWaveBobChanged,
                            onSelectScrollMode = onSelectScrollMode,
                            onScreenCountChanged = onScreenCountChanged,
                            onApplyDetectedScreenCount = onApplyDetectedScreenCount,
                            onSelectHomeScreen = onSelectHomeScreen,
                            onPreviewScreen = onPreviewScreen,
                            onScrollSpanChanged = onScrollSpanChanged,
                            onToggleScrollReverse = onToggleScrollReverse,
                            onToggleWeatherHud = onToggleWeatherHud,
                            onWeatherHudTopChanged = onWeatherHudTopChanged,
                            onSelectColorProfile = onSelectColorProfile,
                            onNightShadeChanged = onNightShadeChanged,
                            onQualityChanged = onQualityChanged,
                            onToggleFps = onToggleFps,
                        )
                    }
                    SettingsTab.HIDDEN -> {
                        if (uiState.hiddenMenuUnlocked) {
                            HiddenTrajectoriesTab(
                                uiState = uiState,
                                liveShipProvider = liveShipProvider,
                            )
                        }
                    }
                }
            }

            if (uiState.statusMessage.isNotEmpty()) {
                Text(
                    text = uiState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("status_footer_text"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkyTabContent(
    uiState: SeaUiState,
    onFrameAllDay: () -> Unit,
    onFrameTwilightMoon: () -> Unit,
    onFrameAugustNight: () -> Unit,
    onFrameCloudyNight: () -> Unit,
    onFrameAllNight: () -> Unit,
    onSelectRainbow: () -> Unit,
    onSelectTimePreset: (TimePreset) -> Unit,
    onTimeChanged: (Double) -> Unit,
    onToggleRealTime: (Boolean) -> Unit,
    onToggleFastDay: (Boolean) -> Unit,
    onSelectSunsetMode: (SunsetMode) -> Unit,
    onSelectSunPathMode: (SunPathMode) -> Unit,
    onSunsetWaterPosChanged: (Double) -> Unit,
    onSelectMoonPathMode: (MoonPathMode) -> Unit,
    onMoonWaterPosChanged: (Double) -> Unit,
    onToggleScenicMoon: (Boolean) -> Unit,
    onPreviewMoon: () -> Unit,
) {
    val s = uiState.seaState
    var sunPathExpanded by remember { mutableStateOf(true) }
    var moonPathExpanded by remember { mutableStateOf(true) }

    // 1. Ready-made scenes (explicitly labeled as full scene macros)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.section_scenes_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SeaFoamInk,
        )
        Text(
            text = stringResource(R.string.section_scenes_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = SeaFoamInk.copy(alpha = 0.7f),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PresetChip(
                label = stringResource(R.string.action_frame_all_day),
                selected = false,
                onClick = onFrameAllDay,
                testTag = "preset_frame_all_day",
            )
            PresetChip(
                label = stringResource(R.string.action_frame_twilight),
                selected = false,
                onClick = onFrameTwilightMoon,
                testTag = "preset_frame_twilight",
            )
            PresetChip(
                label = stringResource(R.string.action_frame_august),
                selected = false,
                onClick = onFrameAugustNight,
                testTag = "preset_frame_august",
            )
            PresetChip(
                label = stringResource(R.string.action_frame_cloudy_night),
                selected = false,
                onClick = onFrameCloudyNight,
                testTag = "preset_frame_cloudy_night",
            )
            PresetChip(
                label = stringResource(R.string.action_frame_all_night),
                selected = false,
                onClick = onFrameAllNight,
                testTag = "preset_frame_all_night",
            )
            PresetChip(
                label = "Радуга",
                selected = uiState.isRainbowActive,
                onClick = onSelectRainbow,
                testTag = "preset_rainbow",
            )
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 2. Time of day
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.section_time_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SeaFoamInk,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TimePreset.entries.forEach { preset ->
                PresetChip(
                    label = preset.label,
                    selected = uiState.activeTimePreset == preset,
                    onClick = { onSelectTimePreset(preset) },
                    testTag = "preset_time_${preset.name.lowercase()}",
                )
            }
        }
        SeaSliderRow(
            label = stringResource(R.string.label_time),
            icon = Icons.Rounded.Schedule,
            value = s.t.toFloat(),
            valueRange = 0f..24f,
            trailingText = AtmosphereMath.formatHours(s.t),
            onValueChange = { onTimeChanged(it.toDouble()) },
            testTag = "slider_time",
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToggleChip(
                label = stringResource(R.string.toggle_real_time),
                icon = Icons.Rounded.Schedule,
                checked = s.realTime,
                onCheckedChange = onToggleRealTime,
                testTag = "toggle_real_time",
            )
            ToggleChip(
                label = stringResource(R.string.toggle_fast_day),
                checked = s.fastDay,
                onCheckedChange = onToggleFastDay,
                testTag = "toggle_fast_day",
            )
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 3. Sunset mode & palettes (merged Random + Next Sunset)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.sunset_mode_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SeaFoamInk,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PresetChip(
                label = stringResource(R.string.sunset_mode_auto),
                selected = s.sunsetMode == SunsetMode.AUTO,
                onClick = { onSelectSunsetMode(SunsetMode.AUTO) },
                testTag = "sunset_mode_auto",
            )
            PresetChip(
                label = stringResource(R.string.sunset_mode_random),
                selected = s.sunsetMode == SunsetMode.RANDOM,
                onClick = { onSelectSunsetMode(SunsetMode.RANDOM) },
                testTag = "sunset_mode_random",
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SunsetPalettes.ORDER.forEach { variantId ->
                val pal = SunsetPalettes.VARIANTS.getValue(variantId)
                val targetMode = SunsetMode.fromVariantId(variantId)
                val isSelected = s.sunsetMode == targetMode ||
                    (s.sunsetMode == SunsetMode.RANDOM && s.activeSunsetId == variantId)
                PresetChip(
                    label = pal.label,
                    selected = isSelected,
                    onClick = { onSelectSunsetMode(targetMode) },
                    testTag = "sunset_variant_${variantId.name.lowercase()}",
                )
            }
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 4. Sun Trajectory (collapsible card)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ChipBackground,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { sunPathExpanded = !sunPathExpanded },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = SunAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.sun_path_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SeaFoamInk,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (s.sunPathMode == SunPathMode.ANCHORED) {
                                "${(s.sunsetWaterPos * 100.0).roundToInt()}%"
                            } else {
                                "По сезону"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan,
                        )
                        Icon(
                            imageVector = if (sunPathExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = SeaFoamInk.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = sunPathExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PresetChip(
                            label = stringResource(R.string.sun_path_natural),
                            selected = s.sunPathMode == SunPathMode.NATURAL,
                            onClick = { onSelectSunPathMode(SunPathMode.NATURAL) },
                            testTag = "sun_path_natural",
                        )
                        PresetChip(
                            label = stringResource(R.string.sun_path_anchored),
                            selected = s.sunPathMode == SunPathMode.ANCHORED,
                            onClick = { onSelectSunPathMode(SunPathMode.ANCHORED) },
                            testTag = "sun_path_anchored",
                        )
                    }
                    if (s.sunPathMode == SunPathMode.ANCHORED) {
                        val sunPos = s.sunsetWaterPos.toFloat().coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        ) {
                            val w = size.width
                            val h = size.height
                            val horizonY = h * 0.62f
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color(0xFF153257),
                                    0.6f to Color(0xFF8A4B38),
                                    0.62f to Color(0xFF0A2845),
                                    1f to Color(0xFF051322),
                                ),
                            )
                            for (q in 1..3) {
                                val qx = w * (q / 4f)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.22f),
                                    start = Offset(qx, 4f),
                                    end = Offset(qx, h - 4f),
                                    strokeWidth = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                                )
                            }
                            drawLine(
                                color = Color.White.copy(alpha = 0.45f),
                                start = Offset(0f, horizonY),
                                end = Offset(w, horizonY),
                                strokeWidth = 1.5f,
                            )
                            val lhRelDeg = AtmosphereMath.wrapDeg(268.0 - s.cam)
                            val lhFracRaw = (0.5f + (lhRelDeg / 22.0).toFloat())
                            val lhX = (w * lhFracRaw).coerceIn(6f, w - 6f)
                            val lhColor = if (lhFracRaw in 0f..1f) Color(0xFFECE8DF) else Color(0x88ECE8DF)
                            drawRect(
                                color = lhColor,
                                topLeft = Offset(lhX - 3f, horizonY - 18f),
                                size = Size(6f, 18f),
                            )
                            drawCircle(
                                color = if (lhFracRaw in 0f..1f) Color(0xFFFFE082) else Color(0x66FFE082),
                                radius = 3.5f,
                                center = Offset(lhX, horizonY - 19f),
                            )
                            val sunX = (w * sunPos).coerceIn(10f, w - 10f)
                            drawCircle(
                                color = Color(0x55FF9E44),
                                radius = 12f,
                                center = Offset(sunX, horizonY - 4f),
                            )
                            drawCircle(
                                color = Color(0xFFFFD166),
                                radius = 6f,
                                center = Offset(sunX, horizonY - 4f),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 6.5f,
                                center = Offset(sunX, horizonY - 4f),
                                style = Stroke(width = 1.5f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.minimap_legend),
                            style = MaterialTheme.typography.labelSmall,
                            color = SeaFoamInk.copy(alpha = 0.65f),
                        )
                        SeaSliderRow(
                            label = stringResource(R.string.label_sunset_water),
                            icon = Icons.Rounded.WbSunny,
                            value = sunPos,
                            valueRange = 0f..1f,
                            trailingText = "${(sunPos * 100f).roundToInt()}%",
                            onValueChange = { onSunsetWaterPosChanged(it.toDouble()) },
                            testTag = "slider_sunset_water_pos",
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PresetChip(
                                label = stringResource(R.string.sunset_near_lighthouse),
                                selected = abs(s.sunsetWaterPos - 0.66) < 0.03,
                                onClick = { onSunsetWaterPosChanged(0.66) },
                                testTag = "sunset_anchor_lighthouse",
                            )
                        }
                    }
                }
            }
        }
    }

    // 5. Moon Trajectory (collapsible card; sole home for "Луна в кадре")
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ChipBackground,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { moonPathExpanded = !moonPathExpanded },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = SkyCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.moon_path_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SeaFoamInk,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (s.moonPathMode == MoonPathMode.ANCHORED) {
                                "${(s.moonWaterPos * 100.0).roundToInt()}%"
                            } else {
                                "По фазе"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan,
                        )
                        Icon(
                            imageVector = if (moonPathExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = SeaFoamInk.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = moonPathExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PresetChip(
                            label = stringResource(R.string.moon_path_natural),
                            selected = s.moonPathMode == MoonPathMode.NATURAL,
                            onClick = { onSelectMoonPathMode(MoonPathMode.NATURAL) },
                            testTag = "moon_path_natural",
                        )
                        PresetChip(
                            label = stringResource(R.string.moon_path_anchored),
                            selected = s.moonPathMode == MoonPathMode.ANCHORED,
                            onClick = { onSelectMoonPathMode(MoonPathMode.ANCHORED) },
                            testTag = "moon_path_anchored",
                        )
                    }
                    if (s.moonPathMode == MoonPathMode.ANCHORED) {
                        val moonPos = s.moonWaterPos.toFloat().coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        ) {
                            val w = size.width
                            val h = size.height
                            val horizonY = h * 0.62f
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color(0xFF061022),
                                    0.6f to Color(0xFF0F2442),
                                    0.62f to Color(0xFF06172A),
                                    1f to Color(0xFF030B16),
                                ),
                            )
                            for (q in 1..3) {
                                val qx = w * (q / 4f)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.22f),
                                    start = Offset(qx, 4f),
                                    end = Offset(qx, h - 4f),
                                    strokeWidth = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                                )
                            }
                            drawLine(
                                color = Color.White.copy(alpha = 0.45f),
                                start = Offset(0f, horizonY),
                                end = Offset(w, horizonY),
                                strokeWidth = 1.5f,
                            )
                            val lhRelDeg = AtmosphereMath.wrapDeg(268.0 - s.cam)
                            val lhFracRaw = (0.5f + (lhRelDeg / 22.0).toFloat())
                            val lhX = (w * lhFracRaw).coerceIn(6f, w - 6f)
                            drawRect(
                                color = if (lhFracRaw in 0f..1f) Color(0xFFCFD8E6) else Color(0x77CFD8E6),
                                topLeft = Offset(lhX - 3f, horizonY - 18f),
                                size = Size(6f, 18f),
                            )
                            drawCircle(
                                color = if (lhFracRaw in 0f..1f) Color(0xFFFFE082) else Color(0x66FFE082),
                                radius = 3.5f,
                                center = Offset(lhX, horizonY - 19f),
                            )
                            val moonX = (w * moonPos).coerceIn(10f, w - 10f)
                            drawCircle(
                                color = Color(0x44A5C8FF),
                                radius = 12f,
                                center = Offset(moonX, horizonY - 11f),
                            )
                            drawCircle(
                                color = Color(0xFFE8F1FF),
                                radius = 5.8f,
                                center = Offset(moonX, horizonY - 11f),
                            )
                            drawCircle(
                                color = Color(0xFF93C5FD),
                                radius = 6.3f,
                                center = Offset(moonX, horizonY - 11f),
                                style = Stroke(width = 1.4f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.minimap_legend),
                            style = MaterialTheme.typography.labelSmall,
                            color = SeaFoamInk.copy(alpha = 0.65f),
                        )
                        SeaSliderRow(
                            label = stringResource(R.string.label_moon_water),
                            icon = Icons.Rounded.NightsStay,
                            value = moonPos,
                            valueRange = 0f..1f,
                            trailingText = "${(moonPos * 100f).roundToInt()}%",
                            onValueChange = { onMoonWaterPosChanged(it.toDouble()) },
                            testTag = "slider_moon_water_pos",
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PresetChip(
                                label = stringResource(R.string.moon_near_lighthouse),
                                selected = abs(s.moonWaterPos - 0.66) < 0.03,
                                onClick = { onMoonWaterPosChanged(0.66) },
                                testTag = "moon_anchor_lighthouse",
                            )
                            PresetChip(
                                label = stringResource(R.string.toggle_scenic_moon),
                                selected = s.scenicMoon,
                                onClick = { onToggleScenicMoon(!s.scenicMoon) },
                                testTag = "moon_toggle_scenic",
                            )
                            PresetChip(
                                label = stringResource(R.string.action_preview_moon),
                                selected = false,
                                onClick = onPreviewMoon,
                                testTag = "moon_preview_sky",
                            )
                        }
                        val moonPct = (moonPos * 100f).roundToInt()
                        val moonHint = when {
                            uiState.solarElevationDeg > 1.2 -> stringResource(R.string.moon_status_daylight)
                            !s.scenicMoon || s.autoMode -> stringResource(R.string.moon_status_phase)
                            else -> stringResource(R.string.moon_status_visible, moonPct)
                        }
                        Text(
                            text = moonHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = SeaFoamInk.copy(alpha = 0.78f),
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PresetChip(
                                label = stringResource(R.string.toggle_scenic_moon),
                                selected = s.scenicMoon,
                                onClick = { onToggleScenicMoon(!s.scenicMoon) },
                                testTag = "moon_toggle_scenic",
                            )
                            PresetChip(
                                label = stringResource(R.string.action_preview_moon),
                                selected = false,
                                onClick = onPreviewMoon,
                                testTag = "moon_preview_sky",
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeatherTabContent(
    uiState: SeaUiState,
    onToggleAuto: () -> Unit,
    onCityQueryChanged: (String) -> Unit,
    onSearchCity: () -> Unit,
    onSelectWeatherPreset: (WeatherPreset) -> Unit,
    onWindChanged: (Double) -> Unit,
    onCloudChanged: (Double) -> Unit,
    onRainChanged: (Double) -> Unit,
    onFogChanged: (Double) -> Unit,
    onToggleBirds: (Boolean) -> Unit,
    onToggleDrops: (Boolean) -> Unit,
) {
    val s = uiState.seaState
    val keyboardController = LocalSoftwareKeyboardController.current

    // 1. Auto GPS weather + source status + City search at the top
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ActionPillChip(
            label = stringResource(R.string.action_auto),
            icon = Icons.Rounded.MyLocation,
            selected = s.autoMode,
            onClick = onToggleAuto,
            testTag = "auto_button",
        )
    }

    if (uiState.sourceStatus.isNotEmpty()) {
        Text(
            text = uiState.sourceStatus,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("source_status_text"),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = uiState.cityQuery,
            onValueChange = onCityQueryChanged,
            placeholder = {
                Text(
                    text = stringResource(R.string.city_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboardController?.hide()
                    onSearchCity()
                },
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SkyCyan,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = SeaFoamInk,
                unfocusedTextColor = SeaFoamInk,
                focusedContainerColor = ChipBackground,
                unfocusedContainerColor = ChipBackground,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("city_input"),
        )
        Button(
            onClick = {
                keyboardController?.hide()
                onSearchCity()
            },
            enabled = !uiState.isSearchingCity,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OceanBlue,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("city_search_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_find),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 2. Quick weather presets
    Text(
        text = stringResource(R.string.section_weather_quick),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = SeaFoamInk,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        WeatherPreset.entries.forEach { preset ->
            PresetChip(
                label = preset.label,
                selected = uiState.activeWeatherPreset == preset,
                onClick = { onSelectWeatherPreset(preset) },
                testTag = "preset_weather_${preset.name.lowercase()}",
            )
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 3. Atmosphere sliders
    SeaSliderRow(
        label = stringResource(R.string.label_wind),
        icon = Icons.Rounded.Air,
        value = s.wind.toFloat(),
        valueRange = 0f..1f,
        trailingText = "${(s.wind * 100).toInt()}%",
        onValueChange = { onWindChanged(it.toDouble()) },
        testTag = "slider_wind",
    )
    SeaSliderRow(
        label = stringResource(R.string.label_cloud),
        icon = Icons.Rounded.Cloud,
        value = s.cloud.toFloat(),
        valueRange = 0f..1f,
        trailingText = "${(s.cloud * 100).toInt()}%",
        onValueChange = { onCloudChanged(it.toDouble()) },
        testTag = "slider_cloud",
    )
    SeaSliderRow(
        label = stringResource(R.string.label_rain),
        icon = Icons.Rounded.WaterDrop,
        value = s.rain.toFloat(),
        valueRange = 0f..1f,
        trailingText = "${(s.rain * 100).toInt()}%",
        onValueChange = { onRainChanged(it.toDouble()) },
        testTag = "slider_rain",
    )
    SeaSliderRow(
        label = stringResource(R.string.label_fog),
        icon = Icons.Rounded.FilterDrama,
        value = s.fog.toFloat(),
        valueRange = 0f..1f,
        trailingText = "${(s.fog * 100).toInt()}%",
        onValueChange = { onFogChanged(it.toDouble()) },
        testTag = "slider_fog",
    )

    HorizontalDivider(color = GlassBorder)

    // 4. Atmospheric details
    Text(
        text = stringResource(R.string.section_weather_details),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = SeaFoamInk,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToggleChip(
            label = stringResource(R.string.toggle_birds),
            icon = Icons.Rounded.AutoAwesome,
            checked = s.birdsOn,
            onCheckedChange = onToggleBirds,
            testTag = "toggle_birds",
        )
        ToggleChip(
            label = stringResource(R.string.toggle_drops),
            icon = Icons.Rounded.WaterDrop,
            checked = s.dropsOn,
            onCheckedChange = onToggleDrops,
            testTag = "toggle_drops",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperTabContent(
    uiState: SeaUiState,
    onSetLiveWallpaper: () -> Unit,
    onStartFramingHomeCenter: () -> Unit,
    onCamChanged: (Double) -> Unit,
    onSelectGyroMode: (GyroMode) -> Unit,
    onWaveBobChanged: (Double) -> Unit,
    onSelectScrollMode: (WallpaperScrollMode) -> Unit,
    onScreenCountChanged: (Int) -> Unit,
    onApplyDetectedScreenCount: () -> Unit,
    onSelectHomeScreen: (Int) -> Unit,
    onPreviewScreen: (Int?) -> Unit,
    onScrollSpanChanged: (Double) -> Unit,
    onToggleScrollReverse: (Boolean) -> Unit,
    onToggleWeatherHud: (Boolean) -> Unit,
    onWeatherHudTopChanged: (Double) -> Unit,
    onSelectColorProfile: (ColorProfile) -> Unit,
    onNightShadeChanged: (Double) -> Unit,
    onQualityChanged: (QualityMode) -> Unit,
    onToggleFps: () -> Unit,
) {
    val s = uiState.seaState

    // 1. Live wallpaper setup shortcut
    OutlinedButton(
        onClick = onSetLiveWallpaper,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .testTag("set_wallpaper_button"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Wallpaper,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.action_set_wallpaper),
            style = MaterialTheme.typography.labelLarge,
            color = SeaFoamInk,
        )
    }

    // 2. Camera, Gyro & Wave-bobbing
    Text(
        text = stringResource(R.string.section_camera_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = SeaFoamInk,
    )
    Button(
        onClick = onStartFramingHomeCenter,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OceanBlue,
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("start_framing_button"),
    ) {
        Icon(
            imageVector = Icons.Rounded.TouchApp,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${stringResource(R.string.action_pick_frame)} (${s.cam.roundToInt()}°)",
            style = MaterialTheme.typography.labelLarge,
        )
    }

    SeaSliderRow(
        label = stringResource(R.string.label_look),
        icon = Icons.Rounded.Explore,
        value = s.cam.toFloat(),
        valueRange = 0f..360f,
        trailingText = "${s.cam.toInt()}°",
        onValueChange = { onCamChanged(it.toDouble()) },
        testTag = "slider_cam",
    )

    val gyroActive = s.gyroMode != GyroMode.OFF
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (gyroActive) OceanBlue.copy(alpha = 0.18f) else ChipBackground,
        border = BorderStroke(
            1.dp,
            if (gyroActive) SkyCyan.copy(alpha = 0.55f) else GlassBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gyro_settings_row"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = null,
                    tint = if (gyroActive) SkyCyan else SeaFoamInk.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_gyro_setting),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SeaFoamInk,
                    )
                    Text(
                        text = stringResource(
                            when (s.gyroMode) {
                                GyroMode.OFF -> R.string.desc_gyro_off
                                GyroMode.HORIZON -> R.string.desc_gyro_horizon
                                GyroMode.FULL -> R.string.desc_gyro_full
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = SeaFoamInk.copy(alpha = 0.74f),
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PresetChip(
                    label = stringResource(R.string.gyro_mode_off),
                    selected = s.gyroMode == GyroMode.OFF,
                    onClick = { onSelectGyroMode(GyroMode.OFF) },
                    testTag = "gyro_mode_off",
                )
                PresetChip(
                    label = stringResource(R.string.gyro_mode_horizon),
                    selected = s.gyroMode == GyroMode.HORIZON,
                    onClick = { onSelectGyroMode(GyroMode.HORIZON) },
                    testTag = "gyro_mode_horizon",
                )
                PresetChip(
                    label = stringResource(R.string.gyro_mode_full),
                    selected = s.gyroMode == GyroMode.FULL,
                    onClick = { onSelectGyroMode(GyroMode.FULL) },
                    testTag = "gyro_mode_full",
                )
            }
        }
    }

    val bobPct = (s.waveBob * 100.0).roundToInt()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (bobPct > 0) OceanBlue.copy(alpha = 0.16f) else ChipBackground,
        border = BorderStroke(
            1.dp,
            if (bobPct > 0) SkyCyan.copy(alpha = 0.48f) else GlassBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wave_bob_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Waves,
                        contentDescription = null,
                        tint = if (bobPct > 0) SkyCyan else SeaFoamInk.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_wave_bob),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SeaFoamInk,
                    )
                }
                Text(
                    text = if (bobPct == 0) stringResource(R.string.wave_bob_off) else "$bobPct%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (bobPct > 0) SkyCyan else SeaFoamInk.copy(alpha = 0.72f),
                )
            }
            Text(
                text = stringResource(R.string.desc_wave_bob),
                style = MaterialTheme.typography.bodySmall,
                color = SeaFoamInk.copy(alpha = 0.72f),
            )
            Slider(
                value = s.waveBob.toFloat(),
                onValueChange = { onWaveBobChanged(it.toDouble()) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = SunAmber,
                    activeTrackColor = OceanBlue,
                    inactiveTrackColor = ChipBackground,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("slider_wave_bob"),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PresetChip(
                    label = stringResource(R.string.wave_bob_off),
                    selected = bobPct == 0,
                    onClick = { onWaveBobChanged(0.0) },
                    testTag = "wave_bob_off",
                )
                PresetChip(
                    label = stringResource(R.string.wave_bob_light),
                    selected = bobPct in 1..45,
                    onClick = { onWaveBobChanged(0.35) },
                    testTag = "wave_bob_light",
                )
                PresetChip(
                    label = stringResource(R.string.wave_bob_medium),
                    selected = bobPct in 46..79,
                    onClick = { onWaveBobChanged(0.65) },
                    testTag = "wave_bob_medium",
                )
                PresetChip(
                    label = stringResource(R.string.wave_bob_strong),
                    selected = bobPct >= 80,
                    onClick = { onWaveBobChanged(1.0) },
                    testTag = "wave_bob_strong",
                )
            }
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 3. Wallpaper home-screen scrolling behavior
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.ViewCarousel,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.wallpaper_scroll_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SeaFoamInk,
        )
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PresetChip(
            label = stringResource(R.string.scroll_mode_fixed),
            selected = s.scrollMode == WallpaperScrollMode.FIXED,
            onClick = { onSelectScrollMode(WallpaperScrollMode.FIXED) },
            testTag = "scroll_mode_fixed",
        )
        PresetChip(
            label = stringResource(R.string.scroll_mode_panorama),
            selected = s.scrollMode == WallpaperScrollMode.PANORAMA,
            onClick = { onSelectScrollMode(WallpaperScrollMode.PANORAMA) },
            testTag = "scroll_mode_panorama",
        )
    }

    if (s.scrollMode == WallpaperScrollMode.PANORAMA) {
        val effectivePages = s.screenCount.coerceIn(2, 9)
        val clampedHome = s.homeScreenIndex.coerceIn(1, effectivePages)

        Text(
            text = stringResource(R.string.label_screen_count),
            style = MaterialTheme.typography.labelSmall,
            color = SeaFoamInk.copy(alpha = 0.85f),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (count in 2..7) {
                PresetChip(
                    label = "$count",
                    selected = effectivePages == count,
                    onClick = { onScreenCountChanged(count) },
                    testTag = "screen_count_$count",
                )
            }
            if (uiState.detectedScreenCount >= 2 && uiState.detectedScreenCount != effectivePages) {
                PresetChip(
                    label = "Оболочка: ${uiState.detectedScreenCount}",
                    selected = false,
                    onClick = onApplyDetectedScreenCount,
                    testTag = "apply_detected_screen_count",
                )
            }
        }

        Text(
            text = stringResource(R.string.label_home_screen),
            style = MaterialTheme.typography.labelSmall,
            color = SeaFoamInk.copy(alpha = 0.85f),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (idx in 1..effectivePages) {
                PresetChip(
                    label = if (idx == clampedHome) "$idx (центр)" else "$idx",
                    selected = idx == clampedHome,
                    onClick = { onSelectHomeScreen(idx) },
                    testTag = "home_screen_$idx",
                )
            }
        }

        Text(
            text = stringResource(R.string.label_preview_screen),
            style = MaterialTheme.typography.labelSmall,
            color = SeaFoamInk.copy(alpha = 0.85f),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val activePreview = uiState.previewScreenIndex ?: clampedHome
            for (idx in 1..effectivePages) {
                val homeFrac = (clampedHome - 1).toDouble() / (effectivePages - 1).toDouble()
                val idxFrac = (idx - 1).toDouble() / (effectivePages - 1).toDouble()
                val signedSpan = if (s.scrollReverse) -s.scrollSpanDeg else s.scrollSpanDeg
                val angleDeg = ((s.cam + (idxFrac - homeFrac) * signedSpan) % 360.0 + 360.0) % 360.0
                PresetChip(
                    label = if (idx == clampedHome) "$idx центр (${angleDeg.roundToInt()}°)" else "$idx (${angleDeg.roundToInt()}°)",
                    selected = activePreview == idx,
                    onClick = {
                        onPreviewScreen(if (idx == clampedHome) null else idx)
                    },
                    testTag = "preview_screen_$idx",
                )
            }
        }

        SeaSliderRow(
            label = stringResource(R.string.label_span),
            icon = Icons.Rounded.SwapHoriz,
            value = s.scrollSpanDeg.toFloat(),
            valueRange = 20f..180f,
            trailingText = "${s.scrollSpanDeg.roundToInt()}°",
            onValueChange = { onScrollSpanChanged(it.toDouble()) },
            testTag = "slider_scroll_span",
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToggleChip(
                label = stringResource(
                    if (s.scrollReverse) R.string.scroll_dir_left else R.string.scroll_dir_right,
                ),
                checked = s.scrollReverse,
                onCheckedChange = onToggleScrollReverse,
                testTag = "toggle_scroll_reverse",
            )
        }
    }

    HorizontalDivider(color = GlassBorder)

    // 4. Weather HUD widget on wallpaper
    Surface(
        onClick = { onToggleWeatherHud(!s.showWeatherHud) },
        shape = RoundedCornerShape(14.dp),
        color = if (s.showWeatherHud) OceanBlue.copy(alpha = 0.22f) else ChipBackground,
        border = BorderStroke(
            1.dp,
            if (s.showWeatherHud) SkyCyan.copy(alpha = 0.6f) else GlassBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_hud_settings_row"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = if (s.showWeatherHud) SkyCyan else SeaFoamInk.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_weather_hud),
                    style = MaterialTheme.typography.labelLarge,
                    color = SeaFoamInk,
                )
                Text(
                    text = stringResource(R.string.desc_weather_hud),
                    style = MaterialTheme.typography.bodySmall,
                    color = SeaFoamInk.copy(alpha = 0.7f),
                )
            }
            Switch(
                checked = s.showWeatherHud,
                onCheckedChange = onToggleWeatherHud,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = OceanBlue,
                    uncheckedThumbColor = SeaFoamInk.copy(alpha = 0.8f),
                    uncheckedTrackColor = ChipBackground,
                    uncheckedBorderColor = GlassBorder,
                ),
                modifier = Modifier.testTag("weather_hud_switch"),
            )
        }
    }

    if (s.showWeatherHud) {
        SeaSliderRow(
            label = stringResource(R.string.label_weather_hud_top),
            icon = Icons.Rounded.VerticalAlignTop,
            value = s.weatherHudTopPct.toFloat(),
            valueRange = 0.02f..0.55f,
            trailingText = "${(s.weatherHudTopPct * 100).roundToInt()}%",
            onValueChange = { onWeatherHudTopChanged(it.toDouble()) },
            testTag = "slider_weather_hud_top",
        )
    }

    HorizontalDivider(color = GlassBorder)

    // 5. Image & performance
    Text(
        text = stringResource(R.string.section_perf_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = SeaFoamInk,
    )
    Text(
        text = stringResource(R.string.color_profile_title),
        style = MaterialTheme.typography.labelSmall,
        color = SeaFoamInk.copy(alpha = 0.85f),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PresetChip(
            label = stringResource(R.string.color_profile_vivid),
            selected = s.colorProfile == ColorProfile.VIVID,
            onClick = { onSelectColorProfile(ColorProfile.VIVID) },
            testTag = "color_profile_vivid",
        )
        PresetChip(
            label = stringResource(R.string.color_profile_real),
            selected = s.colorProfile == ColorProfile.REAL,
            onClick = { onSelectColorProfile(ColorProfile.REAL) },
            testTag = "color_profile_real",
        )
    }

    // Night Brightness control (darker / lighter)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val nightPct = (s.nightShade * 100.0).roundToInt()
        val nightSign = if (nightPct > 0) "+$nightPct%" else "$nightPct%"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = SunAmber,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.label_night_shade),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SeaFoamInk,
                )
                Text(
                    text = nightSign,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (nightPct < 0) SkyCyan else if (nightPct > 0) SunAmber else SeaFoamInk,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PresetChip(
                    label = "−",
                    selected = false,
                    onClick = { onNightShadeChanged(s.nightShade - 0.1) },
                    testTag = "night_shade_minus",
                )
                PresetChip(
                    label = "+",
                    selected = false,
                    onClick = { onNightShadeChanged(s.nightShade + 0.1) },
                    testTag = "night_shade_plus",
                )
                if (abs(s.nightShade) > 0.01) {
                    PresetChip(
                        label = stringResource(R.string.night_reset),
                        selected = false,
                        onClick = { onNightShadeChanged(0.0) },
                        testTag = "night_shade_reset",
                    )
                }
            }
        }
        Slider(
            value = s.nightShade.toFloat(),
            onValueChange = { onNightShadeChanged(it.toDouble()) },
            valueRange = -0.6f..0.8f,
            colors = SliderDefaults.colors(
                thumbColor = SunAmber,
                activeTrackColor = OceanBlue,
                inactiveTrackColor = ChipBackground,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .testTag("slider_night_shade"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.night_darker),
                style = MaterialTheme.typography.labelSmall,
                color = SeaFoamInk.copy(alpha = 0.72f),
            )
            Text(
                text = stringResource(R.string.night_lighter),
                style = MaterialTheme.typography.labelSmall,
                color = SeaFoamInk.copy(alpha = 0.72f),
            )
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PresetChip(
            label = stringResource(R.string.quality_auto),
            selected = s.qualityMode == QualityMode.AUTO,
            onClick = { onQualityChanged(QualityMode.AUTO) },
            testTag = "quality_auto",
        )
        PresetChip(
            label = stringResource(R.string.quality_eco),
            selected = s.qualityMode == QualityMode.ECO,
            onClick = { onQualityChanged(QualityMode.ECO) },
            testTag = "quality_eco",
        )
        PresetChip(
            label = stringResource(R.string.quality_max),
            selected = s.qualityMode == QualityMode.MAX,
            onClick = { onQualityChanged(QualityMode.MAX) },
            testTag = "quality_max",
        )
        ToggleChip(
            label = stringResource(R.string.toggle_fps),
            icon = Icons.Rounded.Speed,
            checked = uiState.showFps,
            onCheckedChange = { onToggleFps() },
            testTag = "toggle_fps",
        )
    }
}

@Composable
private fun SettingsTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) OceanBlue else ChipBackground,
        border = BorderStroke(1.dp, if (selected) SkyCyan.copy(alpha = 0.7f) else GlassBorder),
        modifier = modifier
            .heightIn(min = 40.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else SkyCyan,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else SeaFoamInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShipsTabContent(
    uiState: SeaUiState,
    onCallShip: () -> Unit,
    onToggleShip: (Boolean) -> Unit,
    onToggleFastShip: (Boolean) -> Unit,
    onSelectShip: (ShipId) -> Unit,
    onSelectShipRotationMode: (ShipRotationMode) -> Unit,
    onSelectShipQuality: (ShipQuality) -> Unit,
) {
    val s = uiState.seaState

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShipCatalog.ENTRIES.forEach { entry ->
            val isSelected = s.shipRotationMode == ShipRotationMode.SINGLE && s.selectedShipId == entry.id
            Surface(
                onClick = { onSelectShip(entry.id) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) OceanBlue.copy(alpha = 0.28f) else ChipBackground,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) SkyCyan else GlassBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ship_card_${entry.id.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ShipPreviewThumb(
                        shipId = entry.id,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SeaFoamInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SeaFoamInk.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToggleChip(
            label = stringResource(R.string.toggle_ship),
            icon = Icons.Rounded.Sailing,
            checked = s.shipOn,
            onCheckedChange = onToggleShip,
            testTag = "ships_toggle_ship",
        )
        ActionPillChip(
            label = stringResource(R.string.action_call_ship),
            icon = Icons.Rounded.PlayArrow,
            selected = false,
            onClick = onCallShip,
            testTag = "ships_call_ship_button",
        )
        ToggleChip(
            label = stringResource(R.string.toggle_fast_ship),
            checked = s.fastShip,
            onCheckedChange = onToggleFastShip,
            testTag = "ships_toggle_fast_ship",
        )
    }

    HorizontalDivider(color = GlassBorder)

    Text(
        text = stringResource(R.string.ships_show_mode_title),
        style = MaterialTheme.typography.labelMedium,
        color = SeaFoamInk.copy(alpha = 0.85f),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PresetChip(
            label = stringResource(R.string.ship_mode_single),
            selected = s.shipRotationMode == ShipRotationMode.SINGLE,
            onClick = { onSelectShipRotationMode(ShipRotationMode.SINGLE) },
            testTag = "ship_mode_single",
        )
        PresetChip(
            label = stringResource(R.string.ship_mode_random),
            selected = s.shipRotationMode == ShipRotationMode.RANDOM_ALL,
            onClick = { onSelectShipRotationMode(ShipRotationMode.RANDOM_ALL) },
            testTag = "ship_mode_random",
        )
    }

    Text(
        text = stringResource(R.string.ships_quality_title),
        style = MaterialTheme.typography.labelMedium,
        color = SeaFoamInk.copy(alpha = 0.85f),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PresetChip(
            label = stringResource(R.string.ship_quality_auto),
            selected = s.shipQuality == ShipQuality.AUTO,
            onClick = { onSelectShipQuality(ShipQuality.AUTO) },
            testTag = "ship_quality_auto",
        )
        PresetChip(
            label = stringResource(R.string.ship_quality_low),
            selected = s.shipQuality == ShipQuality.LOW,
            onClick = { onSelectShipQuality(ShipQuality.LOW) },
            testTag = "ship_quality_low",
        )
        PresetChip(
            label = stringResource(R.string.ship_quality_good),
            selected = s.shipQuality == ShipQuality.GOOD,
            onClick = { onSelectShipQuality(ShipQuality.GOOD) },
            testTag = "ship_quality_good",
        )
        PresetChip(
            label = stringResource(R.string.ship_quality_best),
            selected = s.shipQuality == ShipQuality.BEST,
            onClick = { onSelectShipQuality(ShipQuality.BEST) },
            testTag = "ship_quality_best",
        )
    }

    Text(
        text = stringResource(R.string.ship_oars_hint),
        style = MaterialTheme.typography.bodySmall,
        color = SeaFoamInk.copy(alpha = 0.72f),
        modifier = Modifier.padding(top = 2.dp),
    )

    val shipsContext = LocalContext.current
    OutlinedButton(
        onClick = {
            try {
                val uri = Uri.parse("https://ais-pre-prpid2lba57uqgpc5rvjrl-1020569512820.europe-west2.run.app/?view=ships3d")
                shipsContext.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
            }
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ships_inspector_3d_link"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Sailing,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.action_ships_inspector_3d),
            style = MaterialTheme.typography.labelMedium,
            color = SkyCyan,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LighthouseTabContent(
    uiState: SeaUiState,
    onToggleLh: (Boolean) -> Unit,
    onSelectLhMode: (LighthouseMode) -> Unit,
    onSelectLhStyle: (LighthouseStyle) -> Unit,
) {
    val s = uiState.seaState

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToggleChip(
            label = stringResource(R.string.toggle_lighthouse),
            icon = Icons.Rounded.Lightbulb,
            checked = s.lhOn,
            onCheckedChange = onToggleLh,
            testTag = "toggle_lighthouse",
        )
    }

    Text(
        text = stringResource(R.string.lighthouse_style_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = SeaFoamInk,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val styleEntries = listOf(
            Triple(LighthouseStyle.COTTAGE, R.string.lh_style_cottage, R.string.lh_style_cottage_desc),
            Triple(LighthouseStyle.STRIPED, R.string.lh_style_striped, R.string.lh_style_striped_desc),
            Triple(LighthouseStyle.STONE, R.string.lh_style_stone, R.string.lh_style_stone_desc),
            Triple(LighthouseStyle.PORTLAND_HEAD, R.string.lh_style_portland_head, R.string.lh_style_portland_head_desc),
            Triple(LighthouseStyle.EDDYSTONE, R.string.lh_style_eddystone, R.string.lh_style_eddystone_desc),
            Triple(LighthouseStyle.PETIT_MINOU, R.string.lh_style_petit_minou, R.string.lh_style_petit_minou_desc),
            Triple(LighthouseStyle.FANAD_HEAD, R.string.lh_style_fanad_head, R.string.lh_style_fanad_head_desc),
            Triple(LighthouseStyle.DRAGONFIRE, R.string.lh_style_dragonfire, R.string.lh_style_dragonfire_desc),
            Triple(LighthouseStyle.ST_CLEMENT, R.string.lh_style_st_clement, R.string.lh_style_st_clement_desc),
        )
        styleEntries.forEach { (style, titleRes, descRes) ->
            val selected = s.lhStyle == style
            Surface(
                onClick = { onSelectLhStyle(style) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) OceanBlue.copy(alpha = 0.28f) else ChipBackground,
                border = BorderStroke(1.dp, if (selected) SkyCyan else GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lh_style_${style.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LighthousePreviewThumb(
                        style = style,
                        modifier = Modifier
                            .width(96.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SeaFoamInk,
                        )
                        Text(
                            text = stringResource(descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = SeaFoamInk.copy(alpha = 0.76f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    HorizontalDivider(color = GlassBorder)

    Text(
        text = stringResource(R.string.lighthouse_mode_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = SeaFoamInk,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PresetChip(
            label = stringResource(R.string.lh_mode_fixed),
            selected = s.lhMode == LighthouseMode.FIXED,
            onClick = { onSelectLhMode(LighthouseMode.FIXED) },
            testTag = "lh_mode_fixed",
        )
        PresetChip(
            label = stringResource(R.string.lh_mode_slow),
            selected = s.lhMode == LighthouseMode.SLOW,
            onClick = { onSelectLhMode(LighthouseMode.SLOW) },
            testTag = "lh_mode_slow",
        )
        PresetChip(
            label = stringResource(R.string.lh_mode_fast),
            selected = s.lhMode == LighthouseMode.FAST,
            onClick = { onSelectLhMode(LighthouseMode.FAST) },
            testTag = "lh_mode_fast",
        )
    }

    val lhContext = LocalContext.current
    OutlinedButton(
        onClick = {
            try {
                val uri = Uri.parse("https://ais-pre-prpid2lba57uqgpc5rvjrl-1020569512820.europe-west2.run.app/lighthouses.html")
                lhContext.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
            }
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SunAmber.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lighthouses_gallery_link"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = null,
            tint = SunAmber,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.action_lighthouses_gallery),
            style = MaterialTheme.typography.labelMedium,
            color = SunAmber,
        )
    }
}

@Composable
private fun LighthousePreviewThumb(
    style: LighthouseStyle,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.72f
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF173558),
                0.7f to Color(0xFF3E6184),
                1f to Color(0xFF0A223B),
            ),
            size = Size(w, horizonY),
        )
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF0E2C47),
                1f to Color(0xFF071625),
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY),
        )

        val isDragon = style == LighthouseStyle.DRAGONFIRE
        val isClement = style == LighthouseStyle.ST_CLEMENT
        val cx = when (style) {
            LighthouseStyle.COTTAGE -> w * 0.42f
            LighthouseStyle.PORTLAND_HEAD -> w * 0.64f
            LighthouseStyle.FANAD_HEAD -> w * 0.40f
            LighthouseStyle.ST_CLEMENT -> w * 0.37f
            else -> w * 0.50f
        }
        val lanternY = if (isClement) h * 0.29f else h * 0.25f
        val beamStartColor = if (isDragon) Color(0xCC48B8FF) else Color(0xCCFFE299)
        val beamEndColor = if (isDragon) Color(0x2848B8FF) else Color(0x28FFE299)
        if (isDragon) {
            drawCircle(
                color = Color(0x4538BDF8),
                radius = h * 0.20f,
                center = Offset(cx, lanternY),
            )
        } else {
            val beamPath = Path().apply {
                moveTo(cx, lanternY)
                lineTo(0f, lanternY - h * 0.14f)
                lineTo(0f, lanternY + h * 0.14f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.horizontalGradient(
                    0f to beamEndColor,
                    1f to beamStartColor,
                ),
            )
        }

        // Craggy rocky island base
        val rockPath = Path().apply {
            moveTo(w * 0.12f, horizonY + h * 0.04f)
            lineTo(w * 0.26f, horizonY - h * 0.06f)
            lineTo(w * 0.48f, horizonY - h * 0.09f)
            lineTo(w * 0.74f, horizonY - h * 0.05f)
            lineTo(w * 0.90f, horizonY + h * 0.04f)
            close()
        }
        drawPath(rockPath, if (isDragon) Color(0xFF191A22) else Color(0xFF282421))
        if (style == LighthouseStyle.PORTLAND_HEAD || style == LighthouseStyle.FANAD_HEAD || style == LighthouseStyle.ST_CLEMENT) {
            val turfPath = Path().apply {
                moveTo(w * 0.22f, horizonY - h * 0.03f)
                lineTo(w * 0.48f, horizonY - h * 0.09f)
                lineTo(w * 0.76f, horizonY - h * 0.03f)
                close()
            }
            drawPath(turfPath, Color(0xB32F4A24))
        }

        // Petit Minou viaduct
        if (style == LighthouseStyle.PETIT_MINOU) {
            val baseY0 = horizonY - h * 0.04f
            val bridgePath = Path().apply {
                moveTo(cx + w * 0.03f, baseY0 - h * 0.16f)
                lineTo(w * 0.86f, baseY0 - h * 0.04f)
                lineTo(w * 0.86f, baseY0 + h * 0.02f)
                lineTo(cx + w * 0.03f, baseY0 + h * 0.02f)
                close()
            }
            drawPath(bridgePath, Color(0xFF5F5B55))
            drawCircle(Color(0xFF284768), radius = h * 0.075f, center = Offset(w * 0.67f, baseY0 - h * 0.01f))
        }

        // Tower
        val baseY = horizonY - h * 0.04f
        val topY = if (isClement) h * 0.34f else h * 0.30f
        val baseW = when (style) {
            LighthouseStyle.EDDYSTONE -> w * 0.115f
            LighthouseStyle.DRAGONFIRE -> w * 0.110f
            else -> w * 0.095f
        }
        val topW = when (style) {
            LighthouseStyle.EDDYSTONE -> w * 0.055f
            LighthouseStyle.DRAGONFIRE -> w * 0.075f
            else -> w * 0.060f
        }
        val towerPath = Path().apply {
            moveTo(cx - baseW * 0.5f, baseY)
            lineTo(cx - topW * 0.5f, topY)
            lineTo(cx + topW * 0.5f, topY)
            lineTo(cx + baseW * 0.5f, baseY)
            close()
        }
        when (style) {
            LighthouseStyle.COTTAGE -> {
                drawPath(towerPath, Color(0xFFECE8DF))
                drawRect(Color(0xFF625E58), Offset(cx - baseW * 0.48f, baseY - h * 0.08f), Size(baseW * 0.96f, h * 0.08f))
                val cLeft = cx + baseW * 0.28f
                val cRight = cx + w * 0.26f
                val cTop = horizonY - h * 0.21f
                drawRect(Color(0xFFE7E2D8), Offset(cLeft, cTop), Size(cRight - cLeft, baseY - cTop))
                drawRect(Color(0xFF4A4642), Offset(cLeft, baseY - h * 0.05f), Size(cRight - cLeft, h * 0.05f))
                val roofPath = Path().apply {
                    moveTo(cLeft - w * 0.02f, cTop)
                    lineTo((cLeft + cRight) * 0.5f, cTop - h * 0.11f)
                    lineTo(cRight + w * 0.02f, cTop)
                    close()
                }
                drawPath(roofPath, Color(0xFF1F242C))
                drawRect(Color(0xFF3E3834), Offset(cRight - w * 0.07f, cTop - h * 0.14f), Size(w * 0.03f, h * 0.09f))
                val winY = cTop + h * 0.06f
                drawRect(Color(0xFFFFCA68), Offset(cLeft + w * 0.04f, winY), Size(w * 0.035f, h * 0.05f))
                drawRect(Color(0xFFFFCA68), Offset(cRight - w * 0.08f, winY), Size(w * 0.035f, h * 0.05f))
            }
            LighthouseStyle.STRIPED -> {
                drawPath(towerPath, Color(0xFFEEECE5))
                drawRect(Color(0xFFC22620), Offset(cx - baseW * 0.42f, (baseY + topY) * 0.48f), Size(baseW * 0.84f, h * 0.09f))
            }
            LighthouseStyle.STONE, LighthouseStyle.PETIT_MINOU -> {
                drawPath(towerPath, Color(0xFF7D786F))
            }
            LighthouseStyle.PORTLAND_HEAD -> {
                drawPath(towerPath, Color(0xFFECEAE2))
                drawRect(Color(0xFF524F4C), Offset(w * 0.25f, baseY - h * 0.04f), Size(w * 0.31f, h * 0.04f))
                drawRect(Color(0xFFECEAE2), Offset(w * 0.26f, baseY - h * 0.14f), Size(w * 0.20f, h * 0.10f))
                drawRect(Color(0xFF23372D), Offset(w * 0.27f, baseY - h * 0.12f), Size(w * 0.16f, h * 0.075f))
                val pRoof = Path().apply {
                    moveTo(w * 0.25f, baseY - h * 0.14f)
                    lineTo(w * 0.49f, baseY - h * 0.29f)
                    lineTo(w * 0.49f, baseY - h * 0.14f)
                    close()
                }
                drawPath(pRoof, Color(0xFF9F2B22))
                drawRect(Color(0xFF6F251E), Offset(w * 0.34f, baseY - h * 0.25f), Size(w * 0.015f, h * 0.055f))
                drawRect(Color(0xFF6F251E), Offset(w * 0.44f, baseY - h * 0.30f), Size(w * 0.015f, h * 0.045f))
                val pGable = Path().apply {
                    moveTo(w * 0.45f, baseY - h * 0.19f)
                    lineTo(w * 0.50f, baseY - h * 0.29f)
                    lineTo(w * 0.56f, baseY - h * 0.19f)
                    lineTo(w * 0.56f, baseY)
                    lineTo(w * 0.45f, baseY)
                    close()
                }
                drawPath(pGable, Color(0xFFDCD9D0))
                drawRect(Color(0xFFFFCA68), Offset(w * 0.47f, baseY - h * 0.15f), Size(w * 0.022f, h * 0.042f))
                drawRect(Color(0xFFFFCA68), Offset(w * 0.515f, baseY - h * 0.15f), Size(w * 0.022f, h * 0.042f))
            }
            LighthouseStyle.EDDYSTONE -> {
                drawPath(towerPath, Color(0xFFECE8DF))
                drawRect(Color(0xFF4F4C48), Offset(cx - w * 0.068f, baseY - h * 0.06f), Size(w * 0.136f, h * 0.06f))
                drawRect(Color(0xFFC22620), Offset(cx - w * 0.042f, topY + h * 0.07f), Size(w * 0.084f, h * 0.065f))
                drawRect(Color(0xFFC22620), Offset(cx - w * 0.048f, topY + h * 0.19f), Size(w * 0.096f, h * 0.065f))
            }
            LighthouseStyle.FANAD_HEAD -> {
                drawPath(towerPath, Color(0xFFECEAE2))
                drawRect(Color(0xFFE4E2DA), Offset(cx + w * 0.07f, baseY - h * 0.13f), Size(w * 0.22f, h * 0.13f))
                val fRoof = Path().apply {
                    moveTo(cx + w * 0.06f, baseY - h * 0.13f)
                    lineTo(cx + w * 0.30f, baseY - h * 0.13f)
                    lineTo(cx + w * 0.28f, baseY - h * 0.22f)
                    lineTo(cx + w * 0.08f, baseY - h * 0.22f)
                    close()
                }
                drawPath(fRoof, Color(0xFF262C34))
                val fGable = Path().apply {
                    moveTo(cx + w * 0.025f, baseY - h * 0.13f)
                    lineTo(cx + w * 0.075f, baseY - h * 0.22f)
                    lineTo(cx + w * 0.125f, baseY - h * 0.13f)
                    lineTo(cx + w * 0.125f, baseY)
                    lineTo(cx + w * 0.025f, baseY)
                    close()
                }
                drawPath(fGable, Color(0xFFEFEDE6))
                drawRect(Color(0xFFFFCA68), Offset(cx + w * 0.062f, baseY - h * 0.11f), Size(w * 0.022f, h * 0.048f))
                drawRect(Color(0xFFFFCA68), Offset(cx + w * 0.17f, baseY - h * 0.10f), Size(w * 0.022f, h * 0.048f))
                drawRect(Color(0xFF6F6A61), Offset(w * 0.26f, baseY - h * 0.04f), Size(w * 0.48f, h * 0.06f))
            }
            LighthouseStyle.DRAGONFIRE -> {
                drawPath(towerPath, Color(0xFF1F232C))
                drawRect(Color(0xFFA85A24), Offset(cx - w * 0.048f, topY + h * 0.12f), Size(w * 0.096f, h * 0.032f))
                drawRect(Color(0xFFA85A24), Offset(cx - w * 0.052f, topY + h * 0.24f), Size(w * 0.104f, h * 0.032f))
            }
            LighthouseStyle.ST_CLEMENT -> {
                drawPath(towerPath, Color(0xFF787268))
                val naveRoof = Path().apply {
                    moveTo(cx + w * 0.03f, baseY - h * 0.12f)
                    lineTo(cx + w * 0.20f, baseY - h * 0.26f)
                    lineTo(cx + w * 0.20f, baseY - h * 0.12f)
                    close()
                }
                drawPath(naveRoof, Color(0xFF22252B))
                val cGable = Path().apply {
                    moveTo(cx + w * 0.14f, baseY - h * 0.18f)
                    lineTo(cx + w * 0.21f, baseY - h * 0.29f)
                    lineTo(cx + w * 0.28f, baseY - h * 0.18f)
                    lineTo(cx + w * 0.28f, baseY)
                    lineTo(cx + w * 0.14f, baseY)
                    close()
                }
                drawPath(cGable, Color(0xFF6E685F))
                drawRect(Color(0xFFFFBF50), Offset(cx + w * 0.17f, baseY - h * 0.11f), Size(w * 0.016f, h * 0.065f))
                drawRect(Color(0xFFFFBF50), Offset(cx + w * 0.20f, baseY - h * 0.13f), Size(w * 0.018f, h * 0.085f))
                drawRect(Color(0xFFFFBF50), Offset(cx + w * 0.232f, baseY - h * 0.11f), Size(w * 0.016f, h * 0.065f))
            }
        }

        // Gallery + Lantern + Conical roof / Brazier / Belfry
        if (isDragon) {
            drawRect(Color(0xFF171920), Offset(cx - topW * 0.60f, topY - h * 0.03f), Size(topW * 1.20f, h * 0.035f))
            val flPath = Path().apply {
                moveTo(cx - topW * 0.36f, topY - h * 0.03f)
                lineTo(cx, topY - h * 0.18f)
                lineTo(cx + topW * 0.36f, topY - h * 0.03f)
                close()
            }
            drawPath(flPath, Color(0xFF38BDF8))
        } else if (isClement) {
            drawRect(Color(0xFF6B655C), Offset(cx - topW * 0.65f, topY - h * 0.03f), Size(topW * 1.30f, h * 0.035f))
            drawRect(Color(0xFF3A2A1E), Offset(cx - topW * 0.45f, topY - h * 0.11f), Size(topW * 0.14f, h * 0.08f))
            drawRect(Color(0xFF3A2A1E), Offset(cx + topW * 0.31f, topY - h * 0.11f), Size(topW * 0.14f, h * 0.08f))
            drawRect(Color(0xFFFFDA75), Offset(cx - topW * 0.18f, topY - h * 0.095f), Size(topW * 0.36f, h * 0.045f))
            val pyrPath = Path().apply {
                moveTo(cx - topW * 0.68f, topY - h * 0.11f)
                lineTo(cx, topY - h * 0.24f)
                lineTo(cx + topW * 0.68f, topY - h * 0.11f)
                close()
            }
            drawPath(pyrPath, Color(0xFF4A392A))
        } else {
            val isRedCap = style == LighthouseStyle.STRIPED || style == LighthouseStyle.EDDYSTONE
            drawRect(if (style == LighthouseStyle.EDDYSTONE) Color(0xFF8C1916) else Color(0xFF151920), Offset(cx - topW * 0.82f, topY - h * 0.025f), Size(topW * 1.64f, h * 0.03f))
            drawRect(Color(0xFFFFDC7A), Offset(cx - topW * 0.42f, lanternY - h * 0.035f), Size(topW * 0.84f, h * 0.08f))
            val capPath = Path().apply {
                moveTo(cx - topW * 0.65f, lanternY - h * 0.035f)
                lineTo(cx, lanternY - h * 0.14f)
                lineTo(cx + topW * 0.65f, lanternY - h * 0.035f)
                close()
            }
            drawPath(capPath, if (isRedCap) Color(0xFF8C1916) else Color(0xFF1C2027))
        }
    }
}

@Composable
private fun ActionPillChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ChipBackground,
            labelColor = SeaFoamInk,
            iconColor = SkyCyan,
            selectedContainerColor = OceanBlue,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassBorder,
            selectedBorderColor = OceanBlue,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    )
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ChipBackground,
            labelColor = SeaFoamInk,
            selectedContainerColor = OceanBlue,
            selectedLabelColor = Color.White,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassBorder,
            selectedBorderColor = OceanBlue,
        ),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag(testTag),
    )
}

@Composable
private fun ToggleChip(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    icon: ImageVector? = null,
) {
    FilterChip(
        selected = checked,
        onClick = { onCheckedChange(!checked) },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        },
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ChipBackground,
            labelColor = SeaFoamInk.copy(alpha = 0.78f),
            iconColor = SeaFoamInk.copy(alpha = 0.78f),
            selectedContainerColor = OceanBlue.copy(alpha = 0.35f),
            selectedLabelColor = SeaFoamInk,
            selectedLeadingIconColor = SkyCyan,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = checked,
            borderColor = GlassBorder,
            selectedBorderColor = SkyCyan.copy(alpha = 0.7f),
        ),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag(testTag),
    )
}

@Composable
private fun SeaSliderRow(
    label: String,
    icon: ImageVector,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    trailingText: String,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SeaFoamInk.copy(alpha = 0.85f),
            modifier = Modifier.width(68.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = SunAmber,
                activeTrackColor = OceanBlue,
                inactiveTrackColor = ChipBackground,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = trailingText,
            style = MaterialTheme.typography.labelSmall,
            color = SeaFoamInk,
            modifier = Modifier.width(44.dp),
        )
    }
}
