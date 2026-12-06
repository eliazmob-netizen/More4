package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.simulation.ColorProfile
import com.example.simulation.CustomPresetSlot
import com.example.simulation.GyroMode
import com.example.simulation.LighthouseMode
import com.example.simulation.LighthouseStyle
import com.example.simulation.MoonPathMode
import com.example.simulation.PresetId
import com.example.simulation.QualityMode
import com.example.simulation.SeaState
import com.example.simulation.ShipId
import com.example.simulation.ShipQuality
import com.example.simulation.ShipRotationMode
import com.example.simulation.SunPathMode
import com.example.simulation.SunsetMode
import com.example.simulation.SunsetVariantId
import com.example.simulation.WallpaperScrollMode
import com.example.simulation.defaultCustomSlots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.seaDataStore by preferencesDataStore(name = "sea_and_sky_prefs")

data class SavedPreferences(
    val autoMode: Boolean = false,
    val lat: Double = 55.75,
    val lon: Double = 37.62,
    val qualityMode: QualityMode = QualityMode.AUTO,
    val gyroMode: GyroMode = GyroMode.OFF,
    val waveBob: Double = 0.0,
    val wind: Double = 0.22,
    val cloud: Double = 0.30,
    val cloudLow: Double = 0.25,
    val cloudMid: Double = 0.28,
    val cloudHigh: Double = 0.22,
    val rain: Double = 0.0,
    val fog: Double = 0.0,
    val storm: Double = 0.0,
    val cam: Double = 250.0,
    val camPitch: Double = 0.0,
    val windDir: Double = 50.0,
    val realTime: Boolean = true,
    val fastDay: Boolean = false,
    val manualTimeHours: Double = 12.0,
    val lhOn: Boolean = true,
    val lhMode: LighthouseMode = LighthouseMode.SLOW,
    val lhStyle: LighthouseStyle = LighthouseStyle.COTTAGE,
    val shipOn: Boolean = true,
    val selectedShipId: ShipId = ShipId.VINGILOT_LARGE,
    val shipRotationMode: ShipRotationMode = ShipRotationMode.SINGLE,
    val shipQuality: ShipQuality = ShipQuality.AUTO,
    val birdsOn: Boolean = true,
    val dropsOn: Boolean = true,
    val fastShip: Boolean = false,
    val scrollMode: WallpaperScrollMode = WallpaperScrollMode.FIXED,
    val screenCount: Int = 3,
    val homeScreenIndex: Int = 1,
    val scrollSpanDeg: Double = 90.0,
    val scrollReverse: Boolean = false,
    val detectedScreenCount: Int = 0,
    val colorProfile: ColorProfile = ColorProfile.VIVID,
    val scenicMoon: Boolean = true,
    val sunsetMode: SunsetMode = SunsetMode.RANDOM,
    val activeSunsetId: SunsetVariantId = SunsetVariantId.CORAL,
    val showWeatherHud: Boolean = false,
    val weatherHudTopPct: Double = 0.14,
    val cityName: String = "",
    val temperatureC: Double? = null,
    val weatherCode: Int = -1,
    val precipitationMm: Double = 0.0,
    val nightShade: Double = 0.0,
    val sunsetSymphony: Boolean = false,
    val sunPathMode: SunPathMode = SunPathMode.ANCHORED,
    val sunsetWaterPos: Double = 0.66,
    val moonPathMode: MoonPathMode = MoonPathMode.ANCHORED,
    val moonWaterPos: Double = 0.66,
    val activePresetId: PresetId = PresetId.DAILY_SUNSET,
    val customSlots: List<CustomPresetSlot> = defaultCustomSlots(),
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val AUTO_MODE = booleanPreferencesKey("sea_auto")
        val LAT = doublePreferencesKey("sea_lat")
        val LON = doublePreferencesKey("sea_lon")
        val QUALITY = stringPreferencesKey("sea_quality")
        val GYRO_MODE = booleanPreferencesKey("sea_gyro")
        val GYRO_TYPE = stringPreferencesKey("sea_gyro_mode")
        val WAVE_BOB = doublePreferencesKey("sea_wave_bob")
        val WIND = doublePreferencesKey("sea_wind")
        val CLOUD = doublePreferencesKey("sea_cloud")
        val CLOUD_LOW = doublePreferencesKey("sea_cloud_low")
        val CLOUD_MID = doublePreferencesKey("sea_cloud_mid")
        val CLOUD_HIGH = doublePreferencesKey("sea_cloud_high")
        val RAIN = doublePreferencesKey("sea_rain")
        val FOG = doublePreferencesKey("sea_fog")
        val STORM = doublePreferencesKey("sea_storm")
        val CAM = doublePreferencesKey("sea_cam")
        val CAM_PITCH = doublePreferencesKey("sea_cam_pitch")
        val WIND_DIR = doublePreferencesKey("sea_wind_dir")
        val REAL_TIME = booleanPreferencesKey("sea_real_time")
        val FAST_DAY = booleanPreferencesKey("sea_fast_day")
        val MANUAL_TIME = doublePreferencesKey("sea_manual_time")
        val LH_ON = booleanPreferencesKey("sea_lh_on")
        val LH_MODE = stringPreferencesKey("sea_lh_mode")
        val LH_STYLE = stringPreferencesKey("sea_lh_style")
        val SHIP_ON = booleanPreferencesKey("sea_ship_on")
        val SELECTED_SHIP_ID = stringPreferencesKey("sea_selected_ship_id")
        val SHIP_ROTATION_MODE = stringPreferencesKey("sea_ship_rotation_mode")
        val SHIP_QUALITY = stringPreferencesKey("sea_ship_quality")
        val BIRDS_ON = booleanPreferencesKey("sea_birds_on")
        val DROPS_ON = booleanPreferencesKey("sea_drops_on")
        val FAST_SHIP = booleanPreferencesKey("sea_fast_ship")
        val SCROLL_MODE = stringPreferencesKey("sea_scroll_mode")
        val SCREEN_COUNT = intPreferencesKey("sea_screen_count")
        val HOME_SCREEN_INDEX = intPreferencesKey("sea_home_screen_index")
        val SCROLL_SPAN_DEG = doublePreferencesKey("sea_scroll_span_deg")
        val SCROLL_REVERSE = booleanPreferencesKey("sea_scroll_reverse")
        val DETECTED_SCREEN_COUNT = intPreferencesKey("sea_detected_screen_count")
        val COLOR_PROFILE = stringPreferencesKey("sea_color_profile")
        val SCENIC_MOON = booleanPreferencesKey("sea_scenic_moon")
        val SUNSET_MODE = stringPreferencesKey("sea_sunset_mode")
        val ACTIVE_SUNSET_ID = stringPreferencesKey("sea_active_sunset_id")
        val SHOW_WEATHER_HUD = booleanPreferencesKey("sea_show_weather_hud")
        val WEATHER_HUD_TOP_PCT = doublePreferencesKey("sea_weather_hud_top_pct")
        val CITY_NAME = stringPreferencesKey("sea_city_name")
        val TEMPERATURE_C = doublePreferencesKey("sea_temperature_c")
        val WEATHER_CODE = intPreferencesKey("sea_weather_code")
        val PRECIPITATION_MM = doublePreferencesKey("sea_precipitation_mm")
        val NIGHT_SHADE = doublePreferencesKey("sea_night_shade")
        val SUNSET_SYMPHONY = booleanPreferencesKey("sea_sunset_symphony")
        val SUN_PATH_MODE = stringPreferencesKey("sea_sun_path_mode")
        val SUNSET_WATER_POS = doublePreferencesKey("sea_sunset_water_pos")
        val MOON_PATH_MODE = stringPreferencesKey("sea_moon_path_mode")
        val MOON_WATER_POS = doublePreferencesKey("sea_moon_water_pos")
        val ACTIVE_PRESET_ID = stringPreferencesKey("sea_active_preset_id")
        val CUSTOM_SLOTS_JSON = stringPreferencesKey("sea_custom_slots_json")
    }

    val preferencesFlow: Flow<SavedPreferences> = context.seaDataStore.data.map { prefs ->
        val quality = prefs[Keys.QUALITY]?.let { name ->
            QualityMode.entries.firstOrNull { it.name == name }
        } ?: QualityMode.AUTO
        val lhMode = prefs[Keys.LH_MODE]?.let { name ->
            LighthouseMode.entries.firstOrNull { it.name == name }
        } ?: LighthouseMode.SLOW
        val lhStyle = prefs[Keys.LH_STYLE]?.let { name ->
            LighthouseStyle.entries.firstOrNull { it.name == name || it.id == name }
        } ?: LighthouseStyle.COTTAGE
        val scrollMode = prefs[Keys.SCROLL_MODE]?.let { name ->
            WallpaperScrollMode.entries.firstOrNull { it.name == name }
        } ?: WallpaperScrollMode.FIXED
        val colorProfile = prefs[Keys.COLOR_PROFILE]?.let { name ->
            ColorProfile.entries.firstOrNull { it.name == name }
        } ?: ColorProfile.VIVID
        val sunsetMode = prefs[Keys.SUNSET_MODE]?.let { name ->
            SunsetMode.entries.firstOrNull { it.name == name }
        } ?: SunsetMode.RANDOM
        val activeSunsetId = prefs[Keys.ACTIVE_SUNSET_ID]?.let { name ->
            SunsetVariantId.entries.firstOrNull { it.name == name }
        } ?: SunsetVariantId.CORAL
        val selectedShipId = prefs[Keys.SELECTED_SHIP_ID]?.let { name ->
            ShipId.entries.firstOrNull { it.name == name || it.id == name }
        } ?: ShipId.VINGILOT_LARGE
        val shipRotationMode = prefs[Keys.SHIP_ROTATION_MODE]?.let { name ->
            ShipRotationMode.entries.firstOrNull { it.name == name }
        } ?: ShipRotationMode.SINGLE
        val shipQuality = prefs[Keys.SHIP_QUALITY]?.let { name ->
            ShipQuality.entries.firstOrNull { it.name == name }
        } ?: ShipQuality.AUTO
        val activePresetId = prefs[Keys.ACTIVE_PRESET_ID]?.let { raw ->
            PresetId.entries.firstOrNull { it.id == raw || it.name == raw }
        } ?: PresetId.DAILY_SUNSET
        val sunPathMode = prefs[Keys.SUN_PATH_MODE]?.let { raw ->
            SunPathMode.entries.firstOrNull { it.name == raw }
        } ?: SunPathMode.ANCHORED
        val moonPathMode = prefs[Keys.MOON_PATH_MODE]?.let { raw ->
            MoonPathMode.entries.firstOrNull { it.name == raw }
        } ?: MoonPathMode.ANCHORED
        val customSlots = decodeCustomSlots(prefs[Keys.CUSTOM_SLOTS_JSON])
        val gyroMode = prefs[Keys.GYRO_TYPE]?.let { raw ->
            GyroMode.entries.firstOrNull { it.name == raw }
        } ?: if (prefs[Keys.GYRO_MODE] == true) GyroMode.FULL else GyroMode.OFF
        SavedPreferences(
            autoMode = prefs[Keys.AUTO_MODE] ?: false,
            lat = prefs[Keys.LAT] ?: 55.75,
            lon = prefs[Keys.LON] ?: 37.62,
            qualityMode = quality,
            gyroMode = gyroMode,
            waveBob = (prefs[Keys.WAVE_BOB] ?: 0.0).coerceIn(0.0, 1.0),
            wind = prefs[Keys.WIND] ?: 0.22,
            cloud = prefs[Keys.CLOUD] ?: 0.30,
            cloudLow = prefs[Keys.CLOUD_LOW] ?: 0.25,
            cloudMid = prefs[Keys.CLOUD_MID] ?: 0.28,
            cloudHigh = prefs[Keys.CLOUD_HIGH] ?: 0.22,
            rain = prefs[Keys.RAIN] ?: 0.0,
            fog = prefs[Keys.FOG] ?: 0.0,
            storm = prefs[Keys.STORM] ?: 0.0,
            cam = prefs[Keys.CAM] ?: 260.5,
            camPitch = prefs[Keys.CAM_PITCH] ?: 5.0,
            windDir = prefs[Keys.WIND_DIR] ?: 50.0,
            realTime = prefs[Keys.REAL_TIME] ?: true,
            fastDay = prefs[Keys.FAST_DAY] ?: false,
            manualTimeHours = prefs[Keys.MANUAL_TIME] ?: 12.0,
            lhOn = prefs[Keys.LH_ON] ?: true,
            lhMode = lhMode,
            lhStyle = lhStyle,
            shipOn = prefs[Keys.SHIP_ON] ?: true,
            selectedShipId = selectedShipId,
            shipRotationMode = shipRotationMode,
            shipQuality = shipQuality,
            birdsOn = prefs[Keys.BIRDS_ON] ?: true,
            dropsOn = prefs[Keys.DROPS_ON] ?: true,
            fastShip = prefs[Keys.FAST_SHIP] ?: false,
            scrollMode = scrollMode,
            screenCount = (prefs[Keys.SCREEN_COUNT] ?: 3).coerceIn(2, 9),
            homeScreenIndex = (prefs[Keys.HOME_SCREEN_INDEX] ?: 1).coerceAtLeast(1),
            scrollSpanDeg = (prefs[Keys.SCROLL_SPAN_DEG] ?: 90.0).coerceIn(20.0, 180.0),
            scrollReverse = prefs[Keys.SCROLL_REVERSE] ?: false,
            detectedScreenCount = (prefs[Keys.DETECTED_SCREEN_COUNT] ?: 0).coerceAtLeast(0),
            colorProfile = colorProfile,
            scenicMoon = prefs[Keys.SCENIC_MOON] ?: true,
            sunsetMode = sunsetMode,
            activeSunsetId = activeSunsetId,
            showWeatherHud = prefs[Keys.SHOW_WEATHER_HUD] ?: false,
            weatherHudTopPct = (prefs[Keys.WEATHER_HUD_TOP_PCT] ?: 0.14).coerceIn(0.02, 0.60),
            cityName = prefs[Keys.CITY_NAME] ?: "",
            temperatureC = prefs[Keys.TEMPERATURE_C],
            weatherCode = prefs[Keys.WEATHER_CODE] ?: -1,
            precipitationMm = prefs[Keys.PRECIPITATION_MM] ?: 0.0,
            nightShade = (prefs[Keys.NIGHT_SHADE] ?: 0.0).coerceIn(-0.6, 0.8),
            sunsetSymphony = prefs[Keys.SUNSET_SYMPHONY] ?: false,
            sunPathMode = sunPathMode,
            sunsetWaterPos = (prefs[Keys.SUNSET_WATER_POS] ?: 0.66).coerceIn(0.0, 1.0),
            moonPathMode = moonPathMode,
            moonWaterPos = (prefs[Keys.MOON_WATER_POS] ?: 0.66).coerceIn(0.0, 1.0),
            activePresetId = activePresetId,
            customSlots = customSlots,
        )
    }

    suspend fun setAutoMode(enabled: Boolean) {
        context.seaDataStore.edit { it[Keys.AUTO_MODE] = enabled }
    }

    suspend fun setCoordinates(lat: Double, lon: Double) {
        context.seaDataStore.edit {
            it[Keys.LAT] = lat
            it[Keys.LON] = lon
        }
    }

    suspend fun setQualityMode(mode: QualityMode) {
        context.seaDataStore.edit { it[Keys.QUALITY] = mode.name }
    }

    suspend fun setDetectedScreenCount(count: Int) {
        context.seaDataStore.edit { it[Keys.DETECTED_SCREEN_COUNT] = count.coerceIn(1, 12) }
    }

    suspend fun saveSeaState(state: SeaState) {
        context.seaDataStore.edit { prefs ->
            prefs[Keys.AUTO_MODE] = state.autoMode
            prefs[Keys.LAT] = state.lat
            prefs[Keys.LON] = state.lon
            prefs[Keys.QUALITY] = state.qualityMode.name
            prefs[Keys.GYRO_MODE] = state.gyroMode != GyroMode.OFF
            prefs[Keys.GYRO_TYPE] = state.gyroMode.name
            prefs[Keys.WAVE_BOB] = state.waveBob.coerceIn(0.0, 1.0)
            prefs[Keys.WIND] = state.wind
            prefs[Keys.CLOUD] = state.cloud
            prefs[Keys.CLOUD_LOW] = state.cloudLow
            prefs[Keys.CLOUD_MID] = state.cloudMid
            prefs[Keys.CLOUD_HIGH] = state.cloudHigh
            prefs[Keys.RAIN] = state.rain
            prefs[Keys.FOG] = state.fog
            prefs[Keys.STORM] = state.storm
            prefs[Keys.CAM] = state.cam
            prefs[Keys.CAM_PITCH] = state.camPitch
            prefs[Keys.WIND_DIR] = state.windDir
            prefs[Keys.REAL_TIME] = state.realTime
            prefs[Keys.FAST_DAY] = state.fastDay
            prefs[Keys.MANUAL_TIME] = state.t
            prefs[Keys.LH_ON] = state.lhOn
            prefs[Keys.LH_MODE] = state.lhMode.name
            prefs[Keys.LH_STYLE] = state.lhStyle.name
            prefs[Keys.SHIP_ON] = state.shipOn
            prefs[Keys.SELECTED_SHIP_ID] = state.selectedShipId.name
            prefs[Keys.SHIP_ROTATION_MODE] = state.shipRotationMode.name
            prefs[Keys.SHIP_QUALITY] = state.shipQuality.name
            prefs[Keys.BIRDS_ON] = state.birdsOn
            prefs[Keys.DROPS_ON] = state.dropsOn
            prefs[Keys.FAST_SHIP] = state.fastShip
            prefs[Keys.SCROLL_MODE] = state.scrollMode.name
            prefs[Keys.SCREEN_COUNT] = state.screenCount
            prefs[Keys.HOME_SCREEN_INDEX] = state.homeScreenIndex
            prefs[Keys.SCROLL_SPAN_DEG] = state.scrollSpanDeg
            prefs[Keys.SCROLL_REVERSE] = state.scrollReverse
            prefs[Keys.COLOR_PROFILE] = state.colorProfile.name
            prefs[Keys.SCENIC_MOON] = state.scenicMoon
            prefs[Keys.SUNSET_MODE] = state.sunsetMode.name
            prefs[Keys.ACTIVE_SUNSET_ID] = state.activeSunsetId.name
            prefs[Keys.SHOW_WEATHER_HUD] = state.showWeatherHud
            prefs[Keys.WEATHER_HUD_TOP_PCT] = state.weatherHudTopPct
            prefs[Keys.CITY_NAME] = state.cityName
            if (state.temperatureC != null) {
                prefs[Keys.TEMPERATURE_C] = state.temperatureC
            } else {
                prefs.remove(Keys.TEMPERATURE_C)
            }
            prefs[Keys.WEATHER_CODE] = state.weatherCode
            prefs[Keys.PRECIPITATION_MM] = state.precipitationMm
            prefs[Keys.NIGHT_SHADE] = state.nightShade
            prefs[Keys.SUNSET_SYMPHONY] = state.sunsetSymphony
            prefs[Keys.SUN_PATH_MODE] = state.sunPathMode.name
            prefs[Keys.SUNSET_WATER_POS] = state.sunsetWaterPos
            prefs[Keys.MOON_PATH_MODE] = state.moonPathMode.name
            prefs[Keys.MOON_WATER_POS] = state.moonWaterPos
        }
    }

    suspend fun savePresetMeta(activePresetId: PresetId, customSlots: List<CustomPresetSlot>) {
        context.seaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PRESET_ID] = activePresetId.id
            prefs[Keys.CUSTOM_SLOTS_JSON] = encodeCustomSlots(customSlots)
        }
    }

    private fun encodeCustomSlots(slots: List<CustomPresetSlot>): String {
        val arr = JSONArray()
        slots.forEach { slot ->
            val obj = JSONObject()
            obj.put("id", slot.id.id)
            obj.put("name", slot.name)
            obj.put("saved", slot.saved)
            obj.put("snapshotJson", slot.snapshotJson)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeCustomSlots(raw: String?): List<CustomPresetSlot> {
        val defaults = defaultCustomSlots()
        if (raw.isNullOrBlank()) return defaults
        return try {
            val arr = JSONArray(raw)
            defaults.mapIndexed { idx, fallback ->
                if (idx < arr.length()) {
                    val obj = arr.optJSONObject(idx) ?: return@mapIndexed fallback
                    val idStr = obj.optString("id", fallback.id.id)
                    val id = PresetId.entries.firstOrNull { it.id == idStr } ?: fallback.id
                    val name = obj.optString("name", fallback.name).ifBlank { fallback.name }
                    val saved = obj.optBoolean("saved", false)
                    val snap = obj.optString("snapshotJson", "")
                    CustomPresetSlot(id = id, name = name, saved = saved, snapshotJson = snap)
                } else {
                    fallback
                }
            }
        } catch (_: Exception) {
            defaults
        }
    }

    companion object {
        fun encodeStateSnapshot(state: SeaState): String {
            return JSONObject().apply {
                put("t", state.t)
                put("lat", state.lat)
                put("lon", state.lon)
                put("cityName", state.cityName)
                put("cam", state.cam)
                put("camPitch", state.camPitch)
                put("windDir", state.windDir)
                put("wind", state.wind)
                put("cloud", state.cloud)
                put("cloudLow", state.cloudLow)
                put("cloudMid", state.cloudMid)
                put("cloudHigh", state.cloudHigh)
                put("rain", state.rain)
                put("fog", state.fog)
                put("storm", state.storm)
                put("realTime", state.realTime)
                put("fastDay", state.fastDay)
                put("sunsetSymphony", state.sunsetSymphony)
                put("lhOn", state.lhOn)
                put("lhMode", state.lhMode.name)
                put("lhStyle", state.lhStyle.name)
                put("shipOn", state.shipOn)
                put("birdsOn", state.birdsOn)
                put("dropsOn", state.dropsOn)
                put("fastShip", state.fastShip)
                put("autoMode", state.autoMode)
                put("gyroMode", state.gyroMode != GyroMode.OFF)
                put("gyroType", state.gyroMode.name)
                put("waveBob", state.waveBob.coerceIn(0.0, 1.0))
                put("scenicMoon", state.scenicMoon)
                put("nightShade", state.nightShade)
                put("scrollMode", state.scrollMode.name)
                put("qualityMode", state.qualityMode.name)
                put("colorProfile", state.colorProfile.name)
                put("sunsetMode", state.sunsetMode.name)
                put("activeSunsetId", state.activeSunsetId.name)
                put("showWeatherHud", state.showWeatherHud)
                put("selectedShipId", state.selectedShipId.name)
                put("shipRotationMode", state.shipRotationMode.name)
                put("shipQuality", state.shipQuality.name)
                put("sunPathMode", state.sunPathMode.name)
                put("sunsetWaterPos", state.sunsetWaterPos)
                put("moonPathMode", state.moonPathMode.name)
                put("moonWaterPos", state.moonWaterPos)
            }.toString()
        }

        fun applyStateSnapshot(base: SeaState, jsonStr: String): SeaState {
            if (jsonStr.isBlank()) return base
            return try {
                val o = JSONObject(jsonStr)
                base.copy(
                    t = o.optDouble("t", base.t),
                    lat = o.optDouble("lat", base.lat),
                    lon = o.optDouble("lon", base.lon),
                    cityName = o.optString("cityName", base.cityName),
                    cam = o.optDouble("cam", base.cam),
                    camPitch = o.optDouble("camPitch", base.camPitch),
                    windDir = o.optDouble("windDir", base.windDir),
                    wind = o.optDouble("wind", base.wind),
                    cloud = o.optDouble("cloud", base.cloud),
                    cloudLow = o.optDouble("cloudLow", base.cloudLow),
                    cloudMid = o.optDouble("cloudMid", base.cloudMid),
                    cloudHigh = o.optDouble("cloudHigh", base.cloudHigh),
                    rain = o.optDouble("rain", base.rain),
                    fog = o.optDouble("fog", base.fog),
                    storm = o.optDouble("storm", base.storm),
                    realTime = o.optBoolean("realTime", base.realTime),
                    fastDay = o.optBoolean("fastDay", base.fastDay),
                    sunsetSymphony = o.optBoolean("sunsetSymphony", base.sunsetSymphony),
                    lhOn = o.optBoolean("lhOn", base.lhOn),
                    lhMode = LighthouseMode.entries.firstOrNull { it.name == o.optString("lhMode") } ?: base.lhMode,
                    lhStyle = LighthouseStyle.entries.firstOrNull { it.name == o.optString("lhStyle") || it.id == o.optString("lhStyle") } ?: base.lhStyle,
                    shipOn = o.optBoolean("shipOn", base.shipOn),
                    birdsOn = o.optBoolean("birdsOn", base.birdsOn),
                    dropsOn = o.optBoolean("dropsOn", base.dropsOn),
                    fastShip = o.optBoolean("fastShip", base.fastShip),
                    autoMode = o.optBoolean("autoMode", base.autoMode),
                    gyroMode = run {
                        val raw = o.optString("gyroType", "")
                        GyroMode.entries.firstOrNull { it.name == raw }
                            ?: if (o.has("gyroMode")) {
                                if (o.optBoolean("gyroMode", false)) GyroMode.FULL else GyroMode.OFF
                            } else {
                                base.gyroMode
                            }
                    },
                    waveBob = o.optDouble("waveBob", base.waveBob).coerceIn(0.0, 1.0),
                    scenicMoon = o.optBoolean("scenicMoon", base.scenicMoon),
                    nightShade = o.optDouble("nightShade", base.nightShade).coerceIn(-0.6, 0.8),
                    scrollMode = WallpaperScrollMode.entries.firstOrNull { it.name == o.optString("scrollMode") } ?: base.scrollMode,
                    qualityMode = QualityMode.entries.firstOrNull { it.name == o.optString("qualityMode") } ?: base.qualityMode,
                    colorProfile = ColorProfile.entries.firstOrNull { it.name == o.optString("colorProfile") } ?: base.colorProfile,
                    sunsetMode = SunsetMode.entries.firstOrNull { it.name == o.optString("sunsetMode") } ?: base.sunsetMode,
                    activeSunsetId = SunsetVariantId.entries.firstOrNull { it.name == o.optString("activeSunsetId") } ?: base.activeSunsetId,
                    showWeatherHud = o.optBoolean("showWeatherHud", base.showWeatherHud),
                    selectedShipId = ShipId.entries.firstOrNull { it.name == o.optString("selectedShipId") } ?: base.selectedShipId,
                    shipRotationMode = ShipRotationMode.entries.firstOrNull { it.name == o.optString("shipRotationMode") } ?: base.shipRotationMode,
                    shipQuality = ShipQuality.entries.firstOrNull { it.name == o.optString("shipQuality") } ?: base.shipQuality,
                    sunPathMode = SunPathMode.entries.firstOrNull { it.name == o.optString("sunPathMode") } ?: base.sunPathMode,
                    sunsetWaterPos = o.optDouble("sunsetWaterPos", base.sunsetWaterPos).coerceIn(0.0, 1.0),
                    moonPathMode = MoonPathMode.entries.firstOrNull { it.name == o.optString("moonPathMode") } ?: base.moonPathMode,
                    moonWaterPos = o.optDouble("moonWaterPos", base.moonWaterPos).coerceIn(0.0, 1.0),
                )
            } catch (_: Exception) {
                base
            }
        }
    }
}
