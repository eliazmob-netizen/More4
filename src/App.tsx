import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ControlsDrawer } from './components/ControlsDrawer';
import { GuideModal } from './components/GuideModal';
import { PresetsModal } from './components/PresetsModal';
import { SeaCanvas } from './components/SeaCanvas';
import { ShipInspector3D } from './components/ShipInspector3D';
import { WeatherHud } from './components/WeatherHud';
import {
  clamp,
  doyNow,
  findSunsetAboveWaterHour,
  findSunsetLighthouseHour,
  findSunsetSymphonyWindow,
  findTwilightSunsetMoonHour,
  formatHours,
  hoursNow,
  solar,
  sunTimes,
} from './simulation/atmosphere';
import {
  pickRandomSunset,
  resolveSunsetPalette,
  SUNSET_VARIANT_ORDER,
  SUNSET_VARIANTS,
} from './simulation/sunsets';
import type {
  CustomPresetSlot,
  FpsStats,
  GyroMode,
  LiveShipSnapshot,
  PresetId,
  SeaState,
  SunsetMode,
  SunsetPalette,
  SunsetVariantId,
  WeatherPreset,
} from './simulation/types';
import {
  fetchOpenMeteoWeather,
  getBrowserLocation,
  searchOpenMeteoCity,
} from './simulation/weatherApi';

const STORAGE_KEY_V2 = 'more3_web_prefs_v2';

function currentEpochDay(): number {
  return Math.floor(Date.now() / 86_400_000);
}

function defaultCustomSlots(): CustomPresetSlot[] {
  return [
    { id: 'custom_1', name: 'Мой пресет 1', saved: false, snapshot: null },
    { id: 'custom_2', name: 'Мой пресет 2', saved: false, snapshot: null },
    { id: 'custom_3', name: 'Мой пресет 3', saved: false, snapshot: null },
  ];
}

function nextSunsetInOrder(current: SunsetVariantId): SunsetVariantId {
  const idx = SUNSET_VARIANT_ORDER.indexOf(current);
  if (idx < 0) return SUNSET_VARIANT_ORDER[0];
  return SUNSET_VARIANT_ORDER[(idx + 1) % SUNSET_VARIANT_ORDER.length];
}

function buildPresetSnapshot(state: SeaState): Partial<SeaState> {
  return {
    t: state.t,
    lat: state.lat,
    lon: state.lon,
    utcOffsetSeconds: state.utcOffsetSeconds,
    cityName: state.cityName,
    cam: state.cam,
    camPitch: state.camPitch,
    windDir: state.windDir,
    wind: state.wind,
    cloud: state.cloud,
    cloudLow: state.cloudLow,
    cloudMid: state.cloudMid,
    cloudHigh: state.cloudHigh,
    rain: state.rain,
    fog: state.fog,
    storm: state.storm,
    realTime: state.realTime,
    fastDay: state.fastDay,
    sunsetSymphony: state.sunsetSymphony,
    lhOn: state.lhOn,
    lhMode: state.lhMode,
    lhStyle: state.lhStyle,
    shipOn: state.shipOn,
    birdsOn: state.birdsOn,
    dropsOn: state.dropsOn,
    fastShip: state.fastShip,
    autoMode: state.autoMode,
    gyroMode: state.gyroMode,
    waveBob: state.waveBob,
    scenicMoon: state.scenicMoon,
    nightShade: state.nightShade,
    scrollMode: state.scrollMode,
    qualityMode: state.qualityMode,
    colorProfile: state.colorProfile,
    sunsetMode: state.sunsetMode,
    activeSunsetId: state.activeSunsetId,
    sunPathMode: state.sunPathMode,
    sunsetWaterPos: state.sunsetWaterPos,
    moonPathMode: state.moonPathMode,
    moonWaterPos: state.moonWaterPos,
    showWeatherHud: state.showWeatherHud,
    selectedShipId: state.selectedShipId,
    shipRotationMode: state.shipRotationMode,
    shipQuality: state.shipQuality,
  };
}

function normalizeGyroMode(raw: unknown, fallback: GyroMode = 'off'): GyroMode {
  if (raw === 'horizon' || raw === 'full' || raw === 'off') return raw;
  if (raw === true) return 'full';
  if (raw === false) return 'off';
  return fallback;
}

function normalizeWaveBob(raw: unknown, fallback = 0): number {
  if (typeof raw !== 'number' || !Number.isFinite(raw)) return fallback;
  return clamp(raw, 0, 1);
}

function loadLegacyShipPrefs(): Pick<SeaState, 'selectedShipId' | 'shipRotationMode' | 'shipQuality'> {
  try {
    const raw = localStorage.getItem('more3_ship_prefs');
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<Pick<SeaState, 'selectedShipId' | 'shipRotationMode' | 'shipQuality'>>;
      const selectedShipId = parsed.selectedShipId === 'vingilot_mini' ? 'vingilot_mini' : 'vingilot_large';
      const shipRotationMode = parsed.shipRotationMode === 'random_all' ? 'random_all' : 'single';
      const shipQuality =
        parsed.shipQuality === 'low' || parsed.shipQuality === 'good' || parsed.shipQuality === 'best'
          ? parsed.shipQuality
          : 'auto';
      return { selectedShipId, shipRotationMode, shipQuality };
    }
  } catch {
    // ignore storage failures
  }
  return {
    selectedShipId: 'vingilot_large',
    shipRotationMode: 'random_all',
    shipQuality: 'auto',
  };
}

interface PersistedWebPrefs {
  activePresetId: PresetId;
  sunsetCycleDay: number;
  customSlots: CustomPresetSlot[];
  seaState: Partial<SeaState>;
}

function createInitialBundle(): {
  seaState: SeaState;
  activePresetId: PresetId;
  sunsetCycleDay: number;
  customSlots: CustomPresetSlot[];
} {
  const lat = 55.75;
  const lon = 37.62;
  const doy = doyNow();
  const cam = 260.5;
  const camPitch = 5;
  const sunsetHour = findSunsetAboveWaterHour(lat, doy, 2.2);
  const initialRandomId = pickRandomSunset();
  const palette = SUNSET_VARIANTS[initialRandomId];
  const shipPrefs = loadLegacyShipPrefs();

  const baseState: SeaState = {
    t: sunsetHour,
    lat,
    lon,
    utcOffsetSeconds: null,
    cityName: '',
    cam,
    camPitch,
    windDir: 48,
    wind: palette.suggestedWind ?? 0.24,
    cloud: palette.suggestedCloud ?? 0.42,
    cloudLow: (palette.suggestedCloud ?? 0.42) * 0.72,
    cloudMid: (palette.suggestedCloud ?? 0.42) * 0.92,
    cloudHigh: (palette.suggestedCloud ?? 0.42) * 0.65,
    rain: 0,
    fog: palette.suggestedFog ?? 0,
    storm: 0,
    flash: 0,
    bolt: 0.5,
    realTime: false,
    fastDay: false,
    sunsetSymphony: false,
    doy,
    lhOn: true,
    lhMode: 'slow',
    lhStyle: 'cottage',
    shipOn: true,
    birdsOn: true,
    dropsOn: true,
    fastShip: false,
    autoMode: false,
    gyroMode: 'off',
    waveBob: 0,
    scenicMoon: true,
    nightShade: 0,
    scrollMode: 'fixed',
    qualityMode: 'auto',
    colorProfile: 'vivid',
    sunsetMode: 'random',
    activeSunsetId: initialRandomId,
    sunPathMode: 'anchored',
    sunsetWaterPos: 0.66,
    moonPathMode: 'anchored',
    moonWaterPos: 0.66,
    showWeatherHud: false,
    temperatureC: null,
    weatherCode: -1,
    precipitationMm: 0,
    ...shipPrefs,
  };

  let activePresetId: PresetId = 'daily_sunset';
  let sunsetCycleDay = currentEpochDay();
  let customSlots = defaultCustomSlots();

  try {
    const raw = localStorage.getItem(STORAGE_KEY_V2);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<PersistedWebPrefs>;
      if (parsed.activePresetId) activePresetId = parsed.activePresetId;
      if (typeof parsed.sunsetCycleDay === 'number') sunsetCycleDay = parsed.sunsetCycleDay;
      if (Array.isArray(parsed.customSlots) && parsed.customSlots.length === 3) {
        customSlots = parsed.customSlots;
      }
      if (parsed.seaState) {
        Object.assign(baseState, parsed.seaState, {
          doy,
          gyroMode: normalizeGyroMode(parsed.seaState.gyroMode, baseState.gyroMode),
          waveBob: normalizeWaveBob(parsed.seaState.waveBob, baseState.waveBob),
        });
      }
    }
  } catch {
    // ignore storage failures
  }

  const today = currentEpochDay();
  if (activePresetId === 'daily_sunset' && today > sunsetCycleDay) {
    const nextVariant = nextSunsetInOrder(baseState.activeSunsetId);
    const nextPalette = SUNSET_VARIANTS[nextVariant];
    baseState.sunsetMode = 'random';
    baseState.activeSunsetId = nextVariant;
    baseState.t = findSunsetAboveWaterHour(baseState.lat, doy, 2.2);
    baseState.cloud = nextPalette.suggestedCloud ?? 0.36;
    baseState.cloudLow = baseState.cloud * 0.72;
    baseState.cloudMid = baseState.cloud * 0.92;
    baseState.cloudHigh = baseState.cloud * 0.66;
    baseState.wind = nextPalette.suggestedWind ?? 0.22;
    baseState.fog = nextPalette.suggestedFog ?? 0;
    baseState.rain = 0;
    baseState.storm = 0;
    sunsetCycleDay = today;
  }

  return { seaState: baseState, activePresetId, sunsetCycleDay, customSlots };
}

export default function App() {
  const initialBundle = useMemo(() => createInitialBundle(), []);
  const [seaState, setSeaState] = useState<SeaState>(initialBundle.seaState);
  const [activePresetId, setActivePresetId] = useState<PresetId>(initialBundle.activePresetId);
  const [sunsetCycleDay, setSunsetCycleDay] = useState<number>(initialBundle.sunsetCycleDay);
  const [customSlots, setCustomSlots] = useState<CustomPresetSlot[]>(initialBundle.customSlots);
  const [exploreLook, setExploreLook] = useState<{ yaw: number; pitch: number }>({ yaw: 0, pitch: 0 });
  const [isFramingHomeCenter, setIsFramingHomeCenter] = useState(false);

  const [timeRevision, setTimeRevision] = useState(1);
  const [spawnShipRequest, setSpawnShipRequest] = useState(0);
  const [showPresetsMenu, setShowPresetsMenu] = useState(true);
  const [showGuideModal, setShowGuideModal] = useState(false);
  const [isControlsOpen, setIsControlsOpen] = useState(false);
  const [showFps, setShowFps] = useState(false);
  const [cityQuery, setCityQuery] = useState('');
  const [isSearchingCity, setIsSearchingCity] = useState(false);
  const [sourceStatus, setSourceStatus] = useState('');
  const [isSceneReady, setIsSceneReady] = useState(false);
  const [viewMode, setViewMode] = useState<'scene' | 'ships3d'>(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get('view') === 'ships3d' || window.location.hash === '#ships3d') {
      return 'ships3d';
    }
    return 'scene';
  });

  const initialPalette = useMemo(
    () => resolveSunsetPalette(seaState.sunsetMode, seaState.activeSunsetId, seaState),
    [seaState],
  );
  const [telemetry, setTelemetry] = useState<{
    fpsStats: FpsStats;
    elDeg: number;
    simHours: number;
    palette: SunsetPalette;
  }>(() => ({
    fpsStats: { fps: 30, sceneWidth: 0, sceneHeight: 0, screenWidth: 0, screenHeight: 0 },
    elDeg: 4.0,
    simHours: seaState.t,
    palette: initialPalette,
  }));

  const autoTimerRef = useRef<number | null>(null);
  const liveShipRef = useRef<LiveShipSnapshot | null>(null);

  const stopAutoWeather = useCallback(() => {
    if (autoTimerRef.current !== null) {
      window.clearInterval(autoTimerRef.current);
      autoTimerRef.current = null;
    }
  }, []);

  useEffect(() => () => stopAutoWeather(), [stopAutoWeather]);

  useEffect(() => {
    if (isSceneReady) return;
    const timer = window.setTimeout(() => setIsSceneReady(true), 4500);
    return () => window.clearTimeout(timer);
  }, [isSceneReady]);

  useEffect(() => {
    const syncFromLocation = () => {
      const params = new URLSearchParams(window.location.search);
      setViewMode(params.get('view') === 'ships3d' || window.location.hash === '#ships3d' ? 'ships3d' : 'scene');
    };
    window.addEventListener('popstate', syncFromLocation);
    window.addEventListener('hashchange', syncFromLocation);
    return () => {
      window.removeEventListener('popstate', syncFromLocation);
      window.removeEventListener('hashchange', syncFromLocation);
    };
  }, []);

  const openShipsInspector3D = useCallback(() => {
    const url = new URL(window.location.href);
    url.searchParams.set('view', 'ships3d');
    window.history.pushState({}, '', url.toString());
    setViewMode('ships3d');
    setIsControlsOpen(false);
    setShowPresetsMenu(false);
  }, []);

  const closeShipsInspector3D = useCallback(() => {
    const url = new URL(window.location.href);
    url.searchParams.delete('view');
    if (url.hash === '#ships3d') url.hash = '';
    window.history.pushState({}, '', url.toString());
    setViewMode('scene');
  }, []);

  useEffect(() => {
    try {
      const payload: PersistedWebPrefs = {
        activePresetId,
        sunsetCycleDay,
        customSlots,
        seaState: buildPresetSnapshot(seaState),
      };
      localStorage.setItem(STORAGE_KEY_V2, JSON.stringify(payload));
    } catch {
      // ignore storage failures
    }
  }, [activePresetId, sunsetCycleDay, customSlots, seaState]);

  const applyLiveWeather = useCallback(async (lat: number, lon: number, cityOverride?: string) => {
    try {
      const snap = await fetchOpenMeteoWeather(lat, lon);
      const nowH = hoursNow(snap.utcOffsetSeconds);
      setSeaState((prev) => ({
        ...prev,
        lat,
        lon,
        utcOffsetSeconds: snap.utcOffsetSeconds,
        cityName: cityOverride ?? prev.cityName,
        t: nowH,
        wind: snap.wind,
        cloud: snap.cloud,
        cloudLow: snap.cloudLow,
        cloudMid: snap.cloudMid,
        cloudHigh: snap.cloudHigh,
        rain: snap.rain,
        fog: snap.fog,
        storm: snap.storm,
        windDir: snap.windDir,
        temperatureC: snap.temperatureC,
        weatherCode: snap.weatherCode,
        precipitationMm: snap.precipitationMm,
        realTime: true,
        fastDay: false,
        sunsetSymphony: false,
        autoMode: true,
        sunsetMode: 'auto',
      }));
      setTimeRevision((r) => r + 1);
      setSourceStatus(
        `Авто · Open-Meteo · ${lat.toFixed(2)}°, ${lon.toFixed(2)}° · ${Math.round(snap.windSpeedKmh)} км/ч, облачность ${Math.round(snap.cloudCoverPercent)}% · ${formatHours(nowH)}`,
      );
    } catch {
      setSourceStatus('Нет связи с сервисом погоды — показаны последние данные.');
    }
  }, []);

  const handleToggleAutoWeather = useCallback(async () => {
    if (seaState.autoMode) {
      stopAutoWeather();
      setSeaState((prev) => ({
        ...prev,
        autoMode: false,
        sunsetSymphony: false,
        sunsetMode: 'random',
        activeSunsetId: pickRandomSunset(prev.activeSunsetId),
      }));
      setSourceStatus('');
      return;
    }
    stopAutoWeather();
    setSourceStatus('Определяю местоположение…');
    const coords = await getBrowserLocation();
    const targetLat = coords?.lat ?? seaState.lat;
    const targetLon = coords?.lon ?? seaState.lon;
    if (!coords) {
      setSourceStatus('Геолокация недоступна — загружаю погоду для выбранных координат.');
    }
    await applyLiveWeather(targetLat, targetLon);
    autoTimerRef.current = window.setInterval(() => {
      void applyLiveWeather(targetLat, targetLon);
    }, 600_000);
  }, [applyLiveWeather, seaState.autoMode, seaState.lat, seaState.lon, stopAutoWeather]);

  const handleSearchCity = useCallback(async () => {
    const q = cityQuery.trim();
    if (!q) return;
    setIsSearchingCity(true);
    try {
      const found = await searchOpenMeteoCity(q);
      if (!found) {
        setSourceStatus('Город не найден');
        return;
      }
      stopAutoWeather();
      await applyLiveWeather(found.latitude, found.longitude, found.name);
      autoTimerRef.current = window.setInterval(() => {
        void applyLiveWeather(found.latitude, found.longitude, found.name);
      }, 600_000);
    } catch {
      setSourceStatus('Нет связи с геокодером Open-Meteo');
    } finally {
      setIsSearchingCity(false);
    }
  }, [applyLiveWeather, cityQuery, stopAutoWeather]);

  const handleUpdateState = useCallback(
    (patch: Partial<SeaState>, bumpTime = false) => {
      if (patch.autoMode === false) stopAutoWeather();
      setSeaState((prev) => {
        const nextPatch =
          (patch.moonPathMode === 'anchored' || patch.moonWaterPos !== undefined) &&
          patch.scenicMoon === undefined
            ? { ...patch, scenicMoon: true, autoMode: false }
            : patch.scenicMoon === true || patch.moonPathMode === 'anchored' || patch.moonWaterPos !== undefined
              ? { ...patch, autoMode: false }
              : patch;
        return { ...prev, ...nextPatch };
      });
      if (bumpTime) setTimeRevision((r) => r + 1);
    },
    [stopAutoWeather],
  );

  const handleSelectSunsetMode = useCallback(
    (mode: SunsetMode) => {
      stopAutoWeather();
      setSeaState((prev) => {
        const nextId =
          mode === 'random'
            ? pickRandomSunset(prev.activeSunsetId)
            : mode === 'auto'
              ? prev.activeSunsetId
              : mode;
        const palette = SUNSET_VARIANTS[nextId];
        const sunsetHour = findSunsetAboveWaterHour(prev.lat, prev.doy, 2.2);
        const currentEl = solar(prev.t, prev.lat, prev.doy).el * (180 / Math.PI);
        const needSunsetTime = currentEl < -5 || currentEl > 14;
        const targetCloud = mode !== 'auto' && palette.suggestedCloud !== undefined
          ? palette.suggestedCloud
          : prev.cloud;

        return {
          ...prev,
          autoMode: false,
          realTime: false,
          fastDay: false,
          sunsetSymphony: false,
          sunsetMode: mode,
          activeSunsetId: nextId,
          t: needSunsetTime ? sunsetHour : prev.t,
          cloud: targetCloud,
          cloudLow: targetCloud * 0.72,
          cloudMid: targetCloud * 0.92,
          cloudHigh: targetCloud * 0.66,
          wind: mode !== 'auto' && palette.suggestedWind !== undefined ? palette.suggestedWind : prev.wind,
          fog: mode !== 'auto' && palette.suggestedFog !== undefined ? palette.suggestedFog : prev.fog,
          rain: mode !== 'auto' ? 0 : prev.rain,
          storm: mode !== 'auto' ? 0 : prev.storm,
        };
      });
      setTimeRevision((r) => r + 1);
    },
    [stopAutoWeather],
  );

  const handleRollRandomSunset = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => {
      const nextId = pickRandomSunset(prev.activeSunsetId);
      const palette = SUNSET_VARIANTS[nextId];
      const sunsetHour = findSunsetAboveWaterHour(prev.lat, prev.doy, 2.2);
      const cloud = palette.suggestedCloud ?? 0.38;
      return {
        ...prev,
        autoMode: false,
        realTime: false,
        fastDay: false,
        sunsetSymphony: false,
        sunsetMode: 'random',
        activeSunsetId: nextId,
        t: sunsetHour,
        cloud,
        cloudLow: cloud * 0.72,
        cloudMid: cloud * 0.94,
        cloudHigh: cloud * 0.68,
        wind: palette.suggestedWind ?? 0.24,
        fog: palette.suggestedFog ?? 0,
        rain: 0,
        storm: 0,
      };
    });
    setTimeRevision((r) => r + 1);
  }, [stopAutoWeather]);

  const handleFrameSunsetLighthouse = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => {
      const nextId =
        prev.sunsetMode === 'random' ? pickRandomSunset(prev.activeSunsetId) : prev.activeSunsetId;
      const targetCam = 263;
      const targetHour = findSunsetLighthouseHour(prev.lat, prev.doy, targetCam, prev.sunPathMode);
      return {
        ...prev,
        autoMode: false,
        realTime: false,
        fastDay: false,
        sunsetSymphony: false,
        t: targetHour,
        cam: targetCam,
        camPitch: 0,
        lhOn: true,
        shipOn: true,
        activeSunsetId: nextId,
      };
    });
    setTimeRevision((r) => r + 1);
    setSpawnShipRequest((s) => s + 1);
  }, [stopAutoWeather]);

  const handleFrameSunsetMoon = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => {
      const nextId =
        prev.sunsetMode === 'random' ? pickRandomSunset(prev.activeSunsetId) : prev.activeSunsetId;
      const targetCam = 260.5;
      const targetHour = findTwilightSunsetMoonHour(prev.lat, prev.doy, targetCam - 4.5);
      return {
        ...prev,
        autoMode: false,
        realTime: false,
        fastDay: false,
        sunsetSymphony: false,
        scenicMoon: true,
        t: targetHour,
        cam: targetCam,
        camPitch: 1,
        cloud: 0.26,
        cloudLow: 0.18,
        cloudMid: 0.26,
        cloudHigh: 0.22,
        wind: 0.22,
        rain: 0,
        fog: 0,
        storm: 0,
        lhOn: true,
        lhMode: 'slow',
        shipOn: true,
        activeSunsetId: nextId,
      };
    });
    setTimeRevision((r) => r + 1);
    setSpawnShipRequest((s) => s + 1);
  }, [stopAutoWeather]);

  const handleFrameAugustNight = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => ({
      ...prev,
      autoMode: false,
      realTime: false,
      fastDay: false,
      sunsetSymphony: false,
      scenicMoon: true,
      t: 23.4,
      cam: 260.5,
      camPitch: 1,
      cloud: 0.16,
      cloudLow: 0.1,
      cloudMid: 0.16,
      cloudHigh: 0.18,
      wind: 0.22,
      rain: 0,
      fog: 0,
      storm: 0,
      lhOn: true,
      lhMode: 'slow',
      shipOn: true,
    }));
    setTimeRevision((r) => r + 1);
    setSpawnShipRequest((s) => s + 1);
  }, [stopAutoWeather]);

  const handleFrameCloudyNight = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => ({
      ...prev,
      autoMode: false,
      realTime: false,
      fastDay: false,
      sunsetSymphony: false,
      scenicMoon: true,
      t: 23.4,
      cam: 260.5,
      camPitch: 1,
      cloud: 0.68,
      cloudLow: 0.55,
      cloudMid: 0.66,
      cloudHigh: 0.5,
      wind: 0.36,
      rain: 0,
      fog: 0,
      storm: 0,
      lhOn: true,
      lhMode: 'slow',
      shipOn: true,
    }));
    setTimeRevision((r) => r + 1);
    setSpawnShipRequest((s) => s + 1);
  }, [stopAutoWeather]);

  const handlePreviewMoon = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => {
      const doy = doyNow();
      const curEl = solar(prev.t, prev.lat, doy).el * (180 / Math.PI);
      const targetCam = 260.5;
      const targetHour = curEl > 0.2 ? findTwilightSunsetMoonHour(prev.lat, doy, targetCam - 4.5) : prev.t;
      const safeCloud = Math.min(prev.cloud, 0.32);
      return {
        ...prev,
        autoMode: false,
        realTime: false,
        fastDay: false,
        sunsetSymphony: false,
        scenicMoon: true,
        moonPathMode: 'anchored',
        t: targetHour,
        doy,
        cam: targetCam,
        camPitch: 1,
        cloud: safeCloud,
        cloudLow: safeCloud * 0.72,
        cloudMid: safeCloud * 0.9,
        cloudHigh: safeCloud * 0.7,
        rain: 0,
        fog: 0,
        storm: 0,
        lhOn: true,
        shipOn: true,
      };
    });
    setTimeRevision((r) => r + 1);
    setSpawnShipRequest((s) => s + 1);
  }, [stopAutoWeather]);

  const handleSelectTimePreset = useCallback(
    (preset: 'dawn' | 'noon' | 'sunset' | 'dusk' | 'night') => {
      stopAutoWeather();
      setSeaState((prev) => {
        const st = sunTimes(prev.lat, prev.doy);
        let target = 12;
        if (preset === 'dawn') target = (st.up + 0.3 + 24) % 24;
        if (preset === 'noon') target = 12;
        if (preset === 'sunset') target = findSunsetAboveWaterHour(prev.lat, prev.doy, 2.2);
        if (preset === 'dusk') target = (st.dn + 0.75 + 24) % 24;
        if (preset === 'night') target = 23.5;

        const nextSunsetId =
          preset === 'sunset' && prev.sunsetMode === 'random'
            ? pickRandomSunset(prev.activeSunsetId)
            : prev.activeSunsetId;

        return {
          ...prev,
          autoMode: false,
          realTime: false,
          fastDay: false,
          sunsetSymphony: false,
          t: target,
          activeSunsetId: nextSunsetId,
        };
      });
      setTimeRevision((r) => r + 1);
    },
    [stopAutoWeather],
  );

  const handleSelectWeatherPreset = useCallback(
    (preset: WeatherPreset) => {
      stopAutoWeather();
      setSeaState((prev) => ({
        ...prev,
        autoMode: false,
        wind: preset.wind,
        cloud: preset.cloud,
        cloudLow: preset.cloudLow,
        cloudMid: preset.cloudMid,
        cloudHigh: preset.cloudHigh,
        rain: preset.rain,
        fog: preset.fog,
        storm: preset.storm,
      }));
    },
    [stopAutoWeather],
  );

  const handleSelectRainbow = useCallback(() => {
    stopAutoWeather();
    setSeaState((prev) => {
      const doy = doyNow();
      const st = sunTimes(prev.lat, doy);
      const tRainbow = st.dn - 2.2;
      const tNorm = ((tRainbow % 24) + 24) % 24;
      const sp = solar(tNorm, prev.lat, doy);
      const cam = ((((sp.az * (180 / Math.PI) + 180) + 180) % 360) + 360) % 360;
      return {
        ...prev,
        autoMode: false,
        realTime: false,
        fastDay: false,
        sunsetSymphony: false,
        t: tNorm,
        doy,
        wind: 0.3,
        cloud: 0.5,
        cloudLow: 0.42,
        cloudMid: 0.48,
        cloudHigh: 0.35,
        rain: 0.2,
        fog: 0,
        storm: 0,
        cam,
        camPitch: 0,
        windDir: (cam + 160) % 360,
      };
    });
    setTimeRevision((r) => r + 1);
  }, [stopAutoWeather]);

  const handleSelectPreset = useCallback(
    async (id: PresetId) => {
      setExploreLook({ yaw: 0, pitch: 0 });
      setIsFramingHomeCenter(false);
      setActivePresetId(id);

      if (id === 'manual') {
        setShowPresetsMenu(false);
        setIsControlsOpen(true);
        return;
      }

      if (id === 'custom_1' || id === 'custom_2' || id === 'custom_3') {
        const slot = customSlots.find((c) => c.id === id);
        if (!slot?.saved || !slot.snapshot) return;
        stopAutoWeather();
        setSeaState((prev) => ({
          ...prev,
          ...slot.snapshot,
          gyroMode: normalizeGyroMode(slot.snapshot?.gyroMode, prev.gyroMode),
          waveBob: normalizeWaveBob(slot.snapshot?.waveBob, prev.waveBob),
          doy: doyNow(),
        }));
        setTimeRevision((r) => r + 1);
        if (slot.snapshot.shipOn !== false) {
          setSpawnShipRequest((s) => s + 1);
        }
        setShowPresetsMenu(false);
        setIsControlsOpen(false);
        return;
      }

      stopAutoWeather();
      const doy = doyNow();

      if (id === 'auto_full') {
        setSeaState((prev) => ({
          ...prev,
          cam: 260.5,
          camPitch: 5,
          scrollMode: 'fixed',
          lhOn: true,
          lhMode: 'slow',
          shipOn: true,
          shipRotationMode: 'random_all',
          autoMode: true,
          realTime: true,
          fastDay: false,
          sunsetSymphony: false,
          sunsetMode: 'auto',
          showWeatherHud: false,
          doy,
        }));
        setShowPresetsMenu(false);
        setIsControlsOpen(false);
        setSpawnShipRequest((s) => s + 1);
        setSourceStatus('Определяю местоположение…');
        const coords = await getBrowserLocation();
        const targetLat = coords?.lat ?? seaState.lat;
        const targetLon = coords?.lon ?? seaState.lon;
        await applyLiveWeather(targetLat, targetLon);
        autoTimerRef.current = window.setInterval(() => {
          void applyLiveWeather(targetLat, targetLon);
        }, 600_000);
        return;
      }

      if (id === 'auto_clear_time') {
        setSeaState((prev) => ({
          ...prev,
          cam: 260.5,
          camPitch: 5,
          scrollMode: 'fixed',
          autoMode: false,
          realTime: true,
          fastDay: false,
          sunsetSymphony: false,
          t: hoursNow(prev.utcOffsetSeconds),
          wind: 0.22,
          cloud: 0.25,
          cloudLow: 0.18,
          cloudMid: 0.24,
          cloudHigh: 0.16,
          rain: 0,
          fog: 0,
          storm: 0,
          sunsetMode: 'auto',
          lhOn: true,
          shipOn: true,
          shipRotationMode: 'random_all',
          showWeatherHud: false,
          doy,
        }));
        setTimeRevision((r) => r + 1);
        setSpawnShipRequest((s) => s + 1);
        setShowPresetsMenu(false);
        setIsControlsOpen(false);
        return;
      }

      if (id === 'clear_noon') {
        setSeaState((prev) => ({
          ...prev,
          cam: 260.5,
          camPitch: 5,
          scrollMode: 'fixed',
          autoMode: false,
          realTime: false,
          fastDay: false,
          sunsetSymphony: false,
          t: 12.0,
          wind: 0.22,
          cloud: 0.25,
          cloudLow: 0.18,
          cloudMid: 0.24,
          cloudHigh: 0.16,
          rain: 0,
          fog: 0,
          storm: 0,
          sunsetMode: 'auto',
          lhOn: true,
          shipOn: true,
          shipRotationMode: 'random_all',
          showWeatherHud: false,
          doy,
        }));
        setTimeRevision((r) => r + 1);
        setSpawnShipRequest((s) => s + 1);
        setShowPresetsMenu(false);
        setIsControlsOpen(false);
        return;
      }

      if (id === 'daily_sunset') {
        const nextId = nextSunsetInOrder(seaState.activeSunsetId);
        const palette = SUNSET_VARIANTS[nextId];
        const targetCam = 260.5;
        const win = findSunsetSymphonyWindow(seaState.lat, doy);
        const cloud = palette.suggestedCloud ?? 0.36;
        setSunsetCycleDay(currentEpochDay());
        setSeaState((prev) => ({
          ...prev,
          cam: targetCam,
          camPitch: 5,
          scrollMode: 'fixed',
          autoMode: false,
          realTime: false,
          fastDay: false,
          sunsetSymphony: true,
          sunsetMode: 'random',
          activeSunsetId: nextId,
          t: win.startHour,
          cloud,
          cloudLow: cloud * 0.72,
          cloudMid: cloud * 0.92,
          cloudHigh: cloud * 0.66,
          wind: palette.suggestedWind ?? 0.22,
          fog: palette.suggestedFog ?? 0,
          rain: 0,
          storm: 0,
          lhOn: true,
          shipOn: true,
          shipRotationMode: 'random_all',
          showWeatherHud: false,
          doy,
        }));
        setTimeRevision((r) => r + 1);
        setSpawnShipRequest((s) => s + 1);
        setShowPresetsMenu(false);
        setIsControlsOpen(false);
      }
    },
    [applyLiveWeather, customSlots, seaState.activeSunsetId, seaState.lat, seaState.lon, stopAutoWeather],
  );

  const handleSaveCustomSlot = useCallback(
    (id: CustomPresetSlot['id']) => {
      const snapshot = buildPresetSnapshot(seaState);
      setCustomSlots((prev) =>
        prev.map((slot) => (slot.id === id ? { ...slot, saved: true, snapshot } : slot)),
      );
      setActivePresetId(id);
    },
    [seaState],
  );

  const handleRenameCustomSlot = useCallback(
    (id: CustomPresetSlot['id'], newName: string) => {
      setCustomSlots((prev) =>
        prev.map((slot) => (slot.id === id ? { ...slot, name: newName } : slot)),
      );
    },
    [],
  );

  useEffect(() => {
    if (activePresetId !== 'daily_sunset') return;
    const id = window.setInterval(() => {
      const today = currentEpochDay();
      if (today > sunsetCycleDay) {
        setSunsetCycleDay(today);
        setSeaState((prev) => {
          const nextVariant = nextSunsetInOrder(prev.activeSunsetId);
          const pal = SUNSET_VARIANTS[nextVariant];
          const cloud = pal.suggestedCloud ?? 0.36;
          return {
            ...prev,
            sunsetMode: 'random',
            activeSunsetId: nextVariant,
            t: findSunsetAboveWaterHour(prev.lat, doyNow(), 2.2),
            cloud,
            cloudLow: cloud * 0.72,
            cloudMid: cloud * 0.92,
            cloudHigh: cloud * 0.66,
            wind: pal.suggestedWind ?? 0.22,
            fog: pal.suggestedFog ?? 0,
            rain: 0,
            storm: 0,
          };
        });
        setTimeRevision((r) => r + 1);
      }
    }, 60_000);
    return () => window.clearInterval(id);
  }, [activePresetId, sunsetCycleDay]);

  const handleDragLook = useCallback(
    (dx: number, dy: number) => {
      if (isFramingHomeCenter) {
        setSeaState((prev) => {
          const nextCam = (((prev.cam - dx * 0.22) % 360) + 360) % 360;
          const nextPitch = clamp(prev.camPitch + dy * 0.12, -30, 30);
          const nextWindDir = (((prev.windDir - prev.cam + nextCam) % 360) + 360) % 360;
          return {
            ...prev,
            cam: nextCam,
            camPitch: nextPitch,
            windDir: nextWindDir,
          };
        });
      } else {
        setExploreLook((prev) => ({
          yaw: (((prev.yaw - dx * 0.22) % 360) + 360) % 360,
          pitch: clamp(prev.pitch + dy * 0.12, -30, 30),
        }));
      }
    },
    [isFramingHomeCenter],
  );

  const handleDoubleTapReset = useCallback(() => {
    setExploreLook({ yaw: 0, pitch: 0 });
  }, []);

  const handleAdvanceSunsetSymphony = useCallback(() => {
    setSeaState((prev) => {
      if (!prev.sunsetSymphony) return prev;
      const nextVariant = nextSunsetInOrder(prev.activeSunsetId);
      const pal = SUNSET_VARIANTS[nextVariant];
      const cloud = pal.suggestedCloud ?? 0.36;
      return {
        ...prev,
        sunsetMode: 'random',
        activeSunsetId: nextVariant,
        cloud,
        cloudLow: cloud * 0.72,
        cloudMid: cloud * 0.92,
        cloudHigh: cloud * 0.66,
        wind: pal.suggestedWind ?? 0.22,
        fog: pal.suggestedFog ?? 0,
        rain: 0,
        storm: 0,
      };
    });
  }, []);

  const handleTelemetry = useCallback(
    (fpsStats: FpsStats, elDeg: number, simHours: number, palette: SunsetPalette) => {
      setTelemetry({ fpsStats, elDeg, simHours, palette });
    },
    [],
  );

  const isSunsetActive = telemetry.elDeg > -6 && telemetry.elDeg < 15;
  const isExploring = Math.abs(exploreLook.yaw) > 0.2 || Math.abs(exploreLook.pitch) > 0.2;

  if (viewMode === 'ships3d') {
    return (
      <main className="relative h-full w-full overflow-hidden bg-[#06101c]">
        <ShipInspector3D initialShipId={seaState.selectedShipId} onBack={closeShipsInspector3D} />
      </main>
    );
  }

  return (
    <main className="relative h-full w-full overflow-hidden bg-[#142038]">
      <SeaCanvas
        seaState={seaState}
        exploreLook={exploreLook}
        timeRevision={timeRevision}
        spawnShipRequest={spawnShipRequest}
        liveShipRef={liveShipRef}
        onReady={() => setIsSceneReady(true)}
        onDragLook={handleDragLook}
        onDoubleTapReset={handleDoubleTapReset}
        onAdvanceSunsetSymphony={handleAdvanceSunsetSymphony}
        onTelemetry={handleTelemetry}
      />

      {!isSceneReady && (
        <div
          className="pointer-events-auto absolute inset-0 z-40 flex flex-col items-center justify-end overflow-hidden bg-gradient-to-b from-[#1a2946] via-[#5c485f] via-45% to-[#10243d] px-6 pb-16 transition-opacity duration-500"
          role="status"
          aria-live="polite"
        >
          <svg
            viewBox="0 0 800 500"
            className="pointer-events-none absolute inset-0 h-full w-full object-cover opacity-80"
            preserveAspectRatio="xMidYMid slice"
            aria-hidden="true"
          >
            <defs>
              <linearGradient id="bootSky" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor="#1b2b4a" />
                <stop offset="48%" stopColor="#8d4f5c" />
                <stop offset="72%" stopColor="#f29b58" />
                <stop offset="100%" stopColor="#102740" />
              </linearGradient>
              <radialGradient id="bootSun" cx="50%" cy="68%" r="36%">
                <stop offset="0%" stopColor="#fff0b5" stopOpacity="0.95" />
                <stop offset="45%" stopColor="#ff9a4c" stopOpacity="0.45" />
                <stop offset="100%" stopColor="#ff9a4c" stopOpacity="0" />
              </radialGradient>
              <linearGradient id="bootBeam" x1="0" y1="0" x2="1" y2="0">
                <stop offset="0%" stopColor="#ffe79e" stopOpacity="0.58" />
                <stop offset="100%" stopColor="#ffe79e" stopOpacity="0" />
              </linearGradient>
            </defs>
            <rect width="800" height="500" fill="url(#bootSky)" />
            <circle cx="430" cy="300" r="220" fill="url(#bootSun)" />
            <circle cx="430" cy="305" r="34" fill="#ffe7a8" opacity="0.9" />
            <rect x="0" y="330" width="800" height="170" fill="#132b45" />
            <rect x="385" y="336" width="90" height="8" rx="4" fill="#ffb86c" opacity="0.4" />
            <rect x="398" y="352" width="64" height="5" rx="2.5" fill="#ffa154" opacity="0.28" />
            <path d="M 110 330 Q 170 302 245 330 Z" fill="#1a1f2b" />
            <polygon points="182,226 168,314 196,314" fill="#272936" />
            <rect x="174" y="214" width="16" height="12" fill="#323544" />
            <circle cx="182" cy="220" r="6" fill="#fff0ad" />
            <polygon points="182,220 520,175 520,255" fill="url(#bootBeam)" />
          </svg>

          <div className="relative z-10 max-w-md rounded-2xl border border-white/15 bg-[#091526]/75 px-5 py-4 text-center shadow-2xl backdrop-blur-md">
            <div className="mx-auto mb-2.5 h-6 w-6 animate-spin rounded-full border-2 border-amber-300/30 border-t-amber-300" />
            <h2 className="text-sm font-semibold text-white">
              Настраиваем графику под мощность вашего устройства
            </h2>
            <p className="mt-1.5 text-xs leading-relaxed text-slate-200">
              Вычисляем оптимальное качество волн, неба и 3D-кораблей — пожалуйста, подождите загрузки анимации.
            </p>
          </div>
        </div>
      )}

      <WeatherHud
        seaState={seaState}
        simHours={telemetry.simHours}
        solarElDeg={telemetry.elDeg}
        activePalette={telemetry.palette}
        isSunsetActive={isSunsetActive}
      />

      <ControlsDrawer
        seaState={seaState}
        simHours={telemetry.simHours}
        solarElDeg={telemetry.elDeg}
        activePalette={telemetry.palette}
        fpsStats={telemetry.fpsStats}
        showFps={showFps}
        sourceStatus={sourceStatus}
        cityQuery={cityQuery}
        isSearchingCity={isSearchingCity}
        isOpen={isControlsOpen}
        isFramingHomeCenter={isFramingHomeCenter}
        isExploring={isExploring}
        liveShipRef={liveShipRef}
        onToggleOpen={() => {
          setIsControlsOpen((v) => !v);
          setIsFramingHomeCenter(false);
        }}
        onOpenPresets={() => setShowPresetsMenu(true)}
        onOpenGuide={() => setShowGuideModal(true)}
        onOpenShipsInspector3D={openShipsInspector3D}
        onToggleFramingHomeCenter={() => {
          setExploreLook({ yaw: 0, pitch: 0 });
          setIsFramingHomeCenter((v) => {
            const next = !v;
            if (next) setIsControlsOpen(false);
            return next;
          });
        }}
        onResetExplore={handleDoubleTapReset}
        onToggleFps={() => setShowFps((v) => !v)}
        onAutoWeather={handleToggleAutoWeather}
        onSelectSunsetMode={handleSelectSunsetMode}
        onRollRandomSunset={handleRollRandomSunset}
        onFrameSunsetLighthouse={handleFrameSunsetLighthouse}
        onFrameSunsetMoon={handleFrameSunsetMoon}
        onFrameAugustNight={handleFrameAugustNight}
        onFrameCloudyNight={handleFrameCloudyNight}
        onPreviewMoon={handlePreviewMoon}
        onSelectTimePreset={handleSelectTimePreset}
        onSelectWeatherPreset={handleSelectWeatherPreset}
        onSelectRainbow={handleSelectRainbow}
        onCallShip={() => {
          setSeaState((prev) => ({ ...prev, shipOn: true }));
          setSpawnShipRequest((s) => s + 1);
        }}
        onSelectGyroMode={async (mode: GyroMode) => {
          if (mode !== 'off') {
            const devOri = window.DeviceOrientationEvent as unknown as {
              requestPermission?: () => Promise<'granted' | 'denied'>;
            };
            if (typeof devOri?.requestPermission === 'function') {
              try {
                const res = await devOri.requestPermission();
                if (res !== 'granted') return;
              } catch {
                // ignore permission error on browsers without prompt
              }
            }
          }
          setSeaState((prev) => ({ ...prev, gyroMode: mode }));
        }}
        onUpdateState={handleUpdateState}
        onCityQueryChange={setCityQuery}
        onSearchCity={handleSearchCity}
      />

      <PresetsModal
        isOpen={showPresetsMenu}
        activePresetId={activePresetId}
        customSlots={customSlots}
        onClose={() => setShowPresetsMenu(false)}
        onSelectPreset={(id) => {
          void handleSelectPreset(id);
        }}
        onSaveCustomSlot={handleSaveCustomSlot}
        onRenameCustomSlot={handleRenameCustomSlot}
        onOpenGuide={() => setShowGuideModal(true)}
      />

      <GuideModal
        isOpen={showGuideModal}
        onClose={() => setShowGuideModal(false)}
        onOpenPresets={() => setShowPresetsMenu(true)}
      />
    </main>
  );
}
