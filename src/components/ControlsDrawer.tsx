import { type MutableRefObject, useRef, useState } from 'react';
import {
  BookOpen,
  CloudMoon,
  Compass,
  Crosshair,
  Layers,
  Lightbulb,
  Minus,
  Moon,
  Play,
  Plus,
  RefreshCw,
  Search,
  Ship,
  Shuffle,
  SlidersHorizontal,
  Sparkles,
  Sunset,
  Waves,
  X,
} from 'lucide-react';
import { formatHours, wrapDeg } from '../simulation/atmosphere';
import { SUNSET_VARIANT_ORDER, SUNSET_VARIANTS } from '../simulation/sunsets';
import {
  SHIP_CATALOG,
  type ColorProfile,
  type FpsStats,
  type GyroMode,
  type LighthouseMode,
  type LighthouseStyle,
  type LiveShipSnapshot,
  type QualityMode,
  type SeaState,
  type ShipQuality,
  type ShipRotationMode,
  type SunsetMode,
  type SunsetPalette,
  type WallpaperScrollMode,
  type WeatherPreset,
} from '../simulation/types';
import { HiddenTrajectoriesTab } from './HiddenTrajectoriesTab';
import { LighthousePreviewThumb } from './LighthousePreviewThumb';
import { ShipPreviewThumb } from './ShipPreviewThumb';

export const WEATHER_PRESETS: WeatherPreset[] = [
  { id: 'clear', label: 'Ясно', wind: 0.16, cloud: 0.12, cloudLow: 0.08, cloudMid: 0.12, cloudHigh: 0.15, rain: 0, fog: 0, storm: 0 },
  { id: 'breeze', label: 'Бриз', wind: 0.34, cloud: 0.38, cloudLow: 0.28, cloudMid: 0.42, cloudHigh: 0.36, rain: 0, fog: 0, storm: 0 },
  { id: 'cloudy', label: 'Облачно', wind: 0.42, cloud: 0.62, cloudLow: 0.55, cloudMid: 0.65, cloudHigh: 0.48, rain: 0, fog: 0, storm: 0 },
  { id: 'overcast', label: 'Пасмурно', wind: 0.5, cloud: 0.86, cloudLow: 0.82, cloudMid: 0.88, cloudHigh: 0.65, rain: 0.05, fog: 0.08, storm: 0 },
  { id: 'rain', label: 'Дождь', wind: 0.58, cloud: 0.88, cloudLow: 0.86, cloudMid: 0.9, cloudHigh: 0.7, rain: 0.68, fog: 0.15, storm: 0 },
  { id: 'storm', label: 'Шторм', wind: 0.94, cloud: 0.96, cloudLow: 0.95, cloudMid: 0.95, cloudHigh: 0.8, rain: 0.92, fog: 0.2, storm: 1 },
  { id: 'fog', label: 'Туман', wind: 0.14, cloud: 0.48, cloudLow: 0.42, cloudMid: 0.44, cloudHigh: 0.3, rain: 0, fog: 0.78, storm: 0 },
];

interface ControlsDrawerProps {
  seaState: SeaState;
  simHours: number;
  solarElDeg: number;
  activePalette: SunsetPalette;
  fpsStats: FpsStats;
  showFps: boolean;
  sourceStatus: string;
  cityQuery: string;
  isSearchingCity: boolean;
  isOpen: boolean;
  isFramingHomeCenter: boolean;
  isExploring: boolean;
  onToggleOpen: () => void;
  onOpenPresets: () => void;
  onOpenGuide: () => void;
  onToggleFramingHomeCenter: () => void;
  onResetExplore: () => void;
  onToggleFps: () => void;
  onAutoWeather: () => void;
  onSelectSunsetMode: (mode: SunsetMode) => void;
  onRollRandomSunset: () => void;
  onFrameSunsetLighthouse: () => void;
  onFrameSunsetMoon: () => void;
  onFrameAugustNight: () => void;
  onFrameCloudyNight: () => void;
  onPreviewMoon: () => void;
  onSelectTimePreset: (preset: 'dawn' | 'noon' | 'sunset' | 'dusk' | 'night') => void;
  onSelectWeatherPreset: (preset: WeatherPreset) => void;
  onSelectRainbow: () => void;
  onCallShip: () => void;
  onSelectGyroMode: (mode: GyroMode) => void;
  onUpdateState: (patch: Partial<SeaState>, bumpTime?: boolean) => void;
  onCityQueryChange: (q: string) => void;
  onSearchCity: () => void;
  onOpenShipsInspector3D?: () => void;
  liveShipRef?: MutableRefObject<LiveShipSnapshot | null>;
}

function SliderRow({
  label,
  valueText,
  value,
  min,
  max,
  step,
  onChange,
}: {
  label: string;
  valueText: string;
  value: number;
  min: number;
  max: number;
  step: number;
  onChange: (val: number) => void;
}) {
  return (
    <label className="flex items-center gap-3 text-xs text-slate-200">
      <span className="w-20 shrink-0 text-slate-300/85">{label}</span>
      <input
        type="range"
        className="ocean-slider min-w-0 flex-1"
        min={min}
        max={max}
        step={step}
        value={value}
        onChange={(e) => onChange(parseFloat(e.target.value))}
      />
      <span className="font-mono-tabular w-11 shrink-0 text-right text-[11px] text-slate-300">
        {valueText}
      </span>
    </label>
  );
}

export function ControlsDrawer({
  seaState,
  simHours,
  solarElDeg,
  activePalette,
  fpsStats,
  showFps,
  sourceStatus,
  cityQuery,
  isSearchingCity,
  isOpen,
  isFramingHomeCenter,
  isExploring,
  onToggleOpen,
  onOpenPresets,
  onOpenGuide,
  onToggleFramingHomeCenter,
  onResetExplore,
  onToggleFps,
  onAutoWeather,
  onSelectSunsetMode,
  onRollRandomSunset,
  onFrameSunsetLighthouse,
  onFrameSunsetMoon,
  onFrameAugustNight,
  onFrameCloudyNight,
  onPreviewMoon,
  onSelectTimePreset,
  onSelectWeatherPreset,
  onSelectRainbow,
  onCallShip,
  onSelectGyroMode,
  onUpdateState,
  onCityQueryChange,
  onSearchCity,
  onOpenShipsInspector3D,
  liveShipRef,
}: ControlsDrawerProps) {
  const [activeTab, setActiveTab] = useState<'sunset' | 'weather' | 'ships' | 'lighthouse' | 'scene' | 'hidden'>('sunset');
  const [hiddenUnlocked, setHiddenUnlocked] = useState(false);
  const titleTapRef = useRef<{ count: number; lastMs: number }>({ count: 0, lastMs: 0 });

  const handleHeaderTap = () => {
    const now = Date.now();
    if (now - titleTapRef.current.lastMs > 4000) {
      titleTapRef.current.count = 0;
    }
    titleTapRef.current.lastMs = now;
    titleTapRef.current.count += 1;
    if (!hiddenUnlocked && titleTapRef.current.count >= 10) {
      setHiddenUnlocked(true);
      setActiveTab('hidden');
    }
  };

  const mainSectionClass =
    'space-y-2.5 rounded-2xl border border-sky-200/26 bg-[#0b1b32]/97 p-3.5 shadow-md';
  const mainHeadingClass = 'text-[13px] font-extrabold tracking-wide text-white';
  const subGroupClass = 'space-y-2 rounded-xl border border-white/15 bg-[#0f223d]/85 p-2.5';

  const nightPct = Math.round(seaState.nightShade * 100);
  const nightLabel = nightPct > 0 ? `+${nightPct}%` : `${nightPct}%`;

  return (
    <>
      {showFps && (
        <div className="pointer-events-none fixed top-4 left-4 z-20 font-mono-tabular text-[11px] text-slate-200/80 drop-shadow-[0_1px_2px_rgba(0,0,0,0.8)]">
          {fpsStats.fps} к/с · {fpsStats.sceneWidth}×{fpsStats.sceneHeight}
        </div>
      )}

      {isFramingHomeCenter && (
        <div className="fixed bottom-5 left-1/2 z-20 flex -translate-x-1/2 items-center gap-3 rounded-2xl border border-amber-400/55 bg-[#09172a]/92 px-4 py-2.5 shadow-xl backdrop-blur-md">
          <span className="text-xs font-semibold text-amber-100">
            Проведите пальцем, чтобы зафиксировать ключевой экран ({Math.round(seaState.cam)}° ·{' '}
            {seaState.camPitch >= 0 ? `+${seaState.camPitch.toFixed(0)}°` : `${seaState.camPitch.toFixed(0)}°`})
          </span>
          <button
            type="button"
            onClick={onToggleFramingHomeCenter}
            className="rounded-lg bg-amber-400 px-3 py-1.5 text-xs font-bold text-slate-950"
          >
            Готово
          </button>
        </div>
      )}

      {!isFramingHomeCenter && isExploring && !isOpen && (
        <div className="fixed bottom-5 left-1/2 z-20 flex -translate-x-1/2 items-center gap-2.5 rounded-2xl border border-sky-300/30 bg-[#081526]/86 px-3.5 py-2 shadow-lg backdrop-blur-md">
          <span className="text-[11px] text-slate-200">Временный осмотр (ключевой кадр сохранён)</span>
          <button
            type="button"
            onClick={onResetExplore}
            className="rounded-lg bg-sky-400/20 px-2.5 py-1 text-[11px] font-bold text-sky-200 hover:bg-sky-400/30"
          >
            Вернуть кадр
          </button>
        </div>
      )}

      <div className="fixed top-4 right-4 z-20 flex items-center gap-2">
        <button
          type="button"
          onClick={onOpenPresets}
          title="Режимы и предустановки"
          className="inline-flex h-10 items-center gap-1.5 rounded-full border border-white/20 bg-[#081526]/82 px-3.5 text-xs font-bold text-white backdrop-blur-md transition hover:bg-[#0f233f] focus-visible:outline-2 focus-visible:outline-amber-400 whitespace-nowrap shrink-0"
        >
          <Layers className="h-3.5 w-3.5 text-sky-300" />
          <span>Пресеты</span>
        </button>

        <button
          type="button"
          onClick={onRollRandomSunset}
          title="Случайный красивый закат"
          className="inline-flex h-10 items-center gap-1.5 rounded-full border border-white/18 bg-[#081526]/75 px-3.5 text-xs font-semibold text-amber-100 backdrop-blur-md transition hover:bg-[#0f233f] focus-visible:outline-2 focus-visible:outline-amber-400 whitespace-nowrap shrink-0"
        >
          <Shuffle className="h-3.5 w-3.5 text-amber-400" />
          <span className="hidden sm:inline">Новый закат</span>
        </button>

        <button
          type="button"
          onClick={onToggleOpen}
          onDoubleClick={onToggleFps}
          aria-label={isOpen ? 'Закрыть настройки' : 'Открыть настройки'}
          className="inline-flex h-10 w-10 items-center justify-center rounded-full border border-white/20 bg-[#081526]/82 text-slate-100 backdrop-blur-md transition hover:bg-[#0f233f] focus-visible:outline-2 focus-visible:outline-amber-400 shrink-0"
        >
          {isOpen ? <X className="h-4 w-4" /> : <SlidersHorizontal className="h-4 w-4" />}
        </button>
      </div>

      {isOpen && (
        <aside className="fixed right-4 bottom-4 z-20 flex max-h-[calc(100dvh-5rem)] w-[min(calc(100vw-2rem),440px)] md:w-[min(calc(100vw-2rem),660px)] flex-col overflow-hidden rounded-3xl border border-white/25 bg-[#050e1b]/97 shadow-2xl backdrop-blur-xl">
          <div className="flex items-center justify-between gap-2 border-b border-white/16 bg-[#0a182d] px-4 py-3">
            <div className="min-w-0 cursor-pointer select-none" onClick={handleHeaderTap}>
              <p className="truncate text-sm font-extrabold text-white">Ручная настройка сцены</p>
              <p className="font-mono-tabular truncate text-[11px] font-semibold text-slate-200/90">
                Солнце {solarElDeg.toFixed(1)}° · {activePalette.label} · {formatHours(simHours)}
              </p>
            </div>
            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={onOpenGuide}
                title="Открыть подробный гид"
                className="inline-flex h-8 items-center gap-1 rounded-lg border border-emerald-300/35 bg-emerald-500/18 px-2.5 text-xs font-bold text-emerald-100 transition hover:bg-emerald-500/28"
              >
                <BookOpen className="h-3.5 w-3.5" />
                <span>Гид</span>
              </button>
              <button
                type="button"
                onClick={onAutoWeather}
                className={`inline-flex h-8 items-center gap-1.5 rounded-lg px-2.5 text-xs font-extrabold transition whitespace-nowrap ${
                  seaState.autoMode
                    ? 'bg-amber-400 text-slate-950'
                    : 'border border-white/24 bg-white/14 text-white hover:bg-white/22'
                }`}
              >
                <RefreshCw className="h-3.5 w-3.5" />
                <span>Авто</span>
              </button>
            </div>
          </div>

          <div className={`grid gap-1.5 border-b border-white/16 bg-[#081425] p-2 ${hiddenUnlocked ? 'grid-cols-6' : 'grid-cols-5'}`}>
            {(
              [
                ['sunset', 'Закаты'],
                ['weather', 'Погода'],
                ['ships', 'Корабли'],
                ['lighthouse', 'Маяки'],
                ['scene', 'Сцена'],
                ...(hiddenUnlocked ? ([['hidden', 'Скрытое']] as const) : []),
              ] as const
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                onClick={() => setActiveTab(id)}
                className={`rounded-xl py-2 text-[11px] sm:text-xs font-extrabold transition whitespace-nowrap ${
                  activeTab === id
                    ? 'bg-amber-400 text-slate-950 shadow-sm'
                    : 'border border-white/14 bg-white/[0.08] text-slate-100 hover:bg-white/[0.15] hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <div className="ocean-scroll flex-1 space-y-3 overflow-y-auto p-3.5">
            {activeTab === 'sunset' && (
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                <div className={mainSectionClass}>
                  <div className="flex items-center justify-between">
                    <span className={mainHeadingClass}>Режим заката</span>
                    <span className="text-[11px] text-slate-300/75">
                      {seaState.sunsetMode === 'auto'
                        ? 'Подбирается по погоде'
                        : seaState.sunsetMode === 'random'
                          ? 'Случайная палитра (нажмите для смены)'
                          : 'Выбран вручную'}
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-1.5">
                    <button
                      type="button"
                      onClick={() => onSelectSunsetMode('auto')}
                      className={`rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                        seaState.sunsetMode === 'auto'
                          ? 'bg-amber-400 text-slate-950'
                          : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                      }`}
                    >
                      По погоде
                    </button>
                    <button
                      type="button"
                      onClick={() => onSelectSunsetMode('random')}
                      className={`rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                        seaState.sunsetMode === 'random'
                          ? 'bg-amber-400 text-slate-950'
                          : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                      }`}
                    >
                      Случайный ↻
                    </button>
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>
                    Палитра неба, облаков и воды
                  </span>
                  <div className="grid grid-cols-2 gap-1.5">
                    {SUNSET_VARIANT_ORDER.map((id) => {
                      const variant = SUNSET_VARIANTS[id];
                      const selected =
                        seaState.sunsetMode === id ||
                        (seaState.sunsetMode !== 'auto' && seaState.activeSunsetId === id);
                      const sw = `rgb(${Math.round(variant.horizonGlow[0] * 255)}, ${Math.round(
                        variant.horizonGlow[1] * 255,
                      )}, ${Math.round(variant.horizonGlow[2] * 255)})`;
                      return (
                        <button
                          key={id}
                          type="button"
                          onClick={() => onSelectSunsetMode(id)}
                          className={`flex items-center gap-2 rounded-lg px-3 py-2 text-left text-xs transition ${
                            selected
                              ? 'border border-amber-400/70 bg-amber-500/20 font-semibold text-white'
                              : 'border border-white/10 bg-white/[0.04] text-slate-200 hover:bg-white/10'
                          }`}
                        >
                          <span
                            className="h-3 w-3 shrink-0 rounded-full border border-white/30"
                            style={{ backgroundColor: sw }}
                          />
                          <span className="truncate">{variant.label}</span>
                        </button>
                      );
                    })}
                    <button
                      type="button"
                      onClick={onFrameSunsetLighthouse}
                      className="flex items-center gap-2 rounded-lg border border-white/12 bg-white/[0.05] px-3 py-2 text-left text-xs text-amber-200 transition hover:bg-white/12 whitespace-nowrap"
                    >
                      <Sunset className="h-3.5 w-3.5 shrink-0 text-amber-400" />
                      <span className="truncate">Закат и маяк</span>
                    </button>
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>
                    Ночные и сумеречные сцены
                  </span>
                  <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-3">
                    <button
                      type="button"
                      onClick={onFrameSunsetMoon}
                      className="flex items-center gap-1.5 rounded-lg border border-white/12 bg-white/[0.05] px-2.5 py-2 text-left text-xs text-amber-100 transition hover:bg-white/12 whitespace-nowrap"
                    >
                      <Moon className="h-3.5 w-3.5 shrink-0 text-amber-300" />
                      <span className="truncate">Закат + луна</span>
                    </button>
                    <button
                      type="button"
                      onClick={onFrameAugustNight}
                      className="flex items-center gap-1.5 rounded-lg border border-white/12 bg-white/[0.05] px-2.5 py-2 text-left text-xs text-sky-100 transition hover:bg-white/12 whitespace-nowrap"
                    >
                      <Sparkles className="h-3.5 w-3.5 shrink-0 text-sky-300" />
                      <span className="truncate">Август и маяк</span>
                    </button>
                    <button
                      type="button"
                      onClick={onFrameCloudyNight}
                      className="flex items-center gap-1.5 rounded-lg border border-white/12 bg-white/[0.05] px-2.5 py-2 text-left text-xs text-slate-100 transition hover:bg-white/12 whitespace-nowrap"
                    >
                      <CloudMoon className="h-3.5 w-3.5 shrink-0 text-indigo-300" />
                      <span className="truncate">Облачная ночь</span>
                    </button>
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>Время суток</span>
                  <div className="flex flex-wrap gap-1.5">
                    {(
                      [
                        ['dawn', 'Рассвет'],
                        ['noon', 'Полдень'],
                        ['sunset', 'Закат'],
                        ['dusk', 'Сумерки'],
                        ['night', 'Ночь'],
                      ] as const
                    ).map(([id, label]) => (
                      <button
                        key={id}
                        type="button"
                        onClick={() => onSelectTimePreset(id)}
                        className="rounded-lg border border-white/12 bg-white/6 px-3 py-1.5 text-xs text-slate-100 transition hover:bg-white/14 whitespace-nowrap"
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                  <SliderRow
                    label="Час"
                    valueText={formatHours(simHours)}
                    value={simHours}
                    min={0}
                    max={23.95}
                    step={0.05}
                    onChange={(v) =>
                      onUpdateState({ t: v, realTime: false, fastDay: false, sunsetSymphony: false }, true)
                    }
                  />
                  <div className="flex gap-3 pt-1 text-xs font-semibold text-slate-100">
                    <label className="flex cursor-pointer items-center gap-2">
                      <input
                        type="checkbox"
                        checked={seaState.realTime}
                        onChange={(e) =>
                          onUpdateState({ realTime: e.target.checked, fastDay: false, sunsetSymphony: false }, true)
                        }
                        className="accent-amber-500"
                      />
                      <span>По часам</span>
                    </label>
                    <label className="flex cursor-pointer items-center gap-2">
                      <input
                        type="checkbox"
                        checked={seaState.fastDay}
                        onChange={(e) =>
                          onUpdateState({
                            fastDay: e.target.checked,
                            realTime: false,
                            autoMode: false,
                            sunsetSymphony: false,
                          })
                        }
                        className="accent-amber-500"
                      />
                      <span>Сутки за минуту</span>
                    </label>
                  </div>
                </div>

                <div className={`md:col-span-2 ${mainSectionClass}`}>
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className={mainHeadingClass}>Траектория солнца</span>
                    <span className="text-[11px] text-slate-300/80">
                      {seaState.sunPathMode === 'anchored'
                        ? 'Точка заката фиксирована вдоль воды'
                        : 'Астрономический азимут по сезону'}
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-1.5">
                    <button
                      type="button"
                      onClick={() => onUpdateState({ sunPathMode: 'natural' }, true)}
                      className={`rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                        seaState.sunPathMode === 'natural'
                          ? 'bg-amber-400 text-slate-950'
                          : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                      }`}
                    >
                      Естественная (по сезону)
                    </button>
                    <button
                      type="button"
                      onClick={() => onUpdateState({ sunPathMode: 'anchored' }, true)}
                      className={`rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                        seaState.sunPathMode === 'anchored'
                          ? 'bg-amber-400 text-slate-950'
                          : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                      }`}
                    >
                      Точка заката на воде
                    </button>
                  </div>

                  {seaState.sunPathMode === 'anchored' && (
                    <div className="space-y-2.5 pt-1">
                      <svg
                        viewBox="0 0 320 44"
                        preserveAspectRatio="none"
                        className="h-11 w-full rounded-xl border border-white/12"
                      >
                        <defs>
                          <linearGradient id="horizonBarSky" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" stopColor="#153257" />
                            <stop offset="96%" stopColor="#8A4B38" />
                            <stop offset="100%" stopColor="#0A2845" />
                          </linearGradient>
                          <linearGradient id="horizonBarSea" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" stopColor="#0A2845" />
                            <stop offset="100%" stopColor="#051322" />
                          </linearGradient>
                        </defs>
                        <rect x="0" y="0" width="320" height="27" fill="url(#horizonBarSky)" />
                        <rect x="0" y="27" width="320" height="17" fill="url(#horizonBarSea)" />
                        <line x1="80" y1="4" x2="80" y2="40" stroke="white" strokeOpacity="0.22" strokeDasharray="4 4" strokeWidth="1.2" />
                        <line x1="160" y1="4" x2="160" y2="40" stroke="white" strokeOpacity="0.22" strokeDasharray="4 4" strokeWidth="1.2" />
                        <line x1="240" y1="4" x2="240" y2="40" stroke="white" strokeOpacity="0.22" strokeDasharray="4 4" strokeWidth="1.2" />
                        <line x1="0" y1="27" x2="320" y2="27" stroke="white" strokeOpacity="0.45" strokeWidth="1.3" />
                        {/* Маяк (реальная позиция на горизонте относительно камеры) */}
                        {(() => {
                          const lhFracRaw = 0.5 + wrapDeg(268 - seaState.cam) / 22;
                          const lhX = Math.max(6, Math.min(314, lhFracRaw * 320));
                          const lhInView = lhFracRaw >= 0 && lhFracRaw <= 1;
                          return (
                            <>
                              <rect x={lhX - 3} y="10" width="6" height="17" fill="#ECE8DF" fillOpacity={lhInView ? 1 : 0.45} />
                              <circle cx={lhX} cy="9" r="3" fill="#FFE082" fillOpacity={lhInView ? 1 : 0.4} />
                            </>
                          );
                        })()}
                        {/* Точка захода солнца вдоль воды */}
                        <circle
                          cx={Math.max(10, Math.min(310, seaState.sunsetWaterPos * 320))}
                          cy="23"
                          r="11"
                          fill="#FF9E44"
                          fillOpacity="0.34"
                        />
                        <circle
                          cx={Math.max(10, Math.min(310, seaState.sunsetWaterPos * 320))}
                          cy="23"
                          r="5.5"
                          fill="#FFD166"
                          stroke="#FFFFFF"
                          strokeWidth="1.3"
                        />
                      </svg>

                      <p className="text-[10px] leading-snug text-slate-300/75">
                        Пунктир: четверти кадра (25% / 50% / 75%) · Башня маяка показывает его реальное место на горизонте
                      </p>

                      <SliderRow
                        label="Вход в воду"
                        valueText={`${Math.round(seaState.sunsetWaterPos * 100)}%`}
                        value={seaState.sunsetWaterPos}
                        min={0}
                        max={1}
                        step={0.01}
                        onChange={(v) => onUpdateState({ sunPathMode: 'anchored', sunsetWaterPos: v }, true)}
                      />

                      <button
                        type="button"
                        onClick={() => onUpdateState({ sunPathMode: 'anchored', sunsetWaterPos: 0.66 }, true)}
                        className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition whitespace-nowrap ${
                          Math.abs(seaState.sunsetWaterPos - 0.66) < 0.03
                            ? 'bg-amber-400 text-slate-950'
                            : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                        }`}
                      >
                        У маяка (3-я четверть · 66%)
                      </button>
                    </div>
                  )}
                </div>

                <div className={`md:col-span-2 ${mainSectionClass}`}>
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className={mainHeadingClass}>Траектория луны</span>
                    <span className="text-[11px] text-slate-300/80">
                      {seaState.moonPathMode === 'anchored'
                        ? 'Точка луны фиксирована вдоль воды'
                        : 'Астрономический азимут по фазе'}
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-1.5">
                    <button
                      type="button"
                      onClick={() => onUpdateState({ moonPathMode: 'natural' }, true)}
                      className={`rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                        seaState.moonPathMode === 'natural'
                          ? 'bg-sky-300 text-slate-950'
                          : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                      }`}
                    >
                      Естественная (по фазе)
                    </button>
                    <button
                      type="button"
                      onClick={() => onUpdateState({ moonPathMode: 'anchored', scenicMoon: true }, true)}
                      className={`rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                        seaState.moonPathMode === 'anchored'
                          ? 'bg-sky-300 text-slate-950'
                          : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                      }`}
                    >
                      Точка луны на воде
                    </button>
                  </div>

                  {seaState.moonPathMode === 'anchored' && (
                    <div className="space-y-2.5 pt-1">
                      <svg
                        viewBox="0 0 320 44"
                        preserveAspectRatio="none"
                        className="h-11 w-full rounded-xl border border-white/12"
                      >
                        <defs>
                          <linearGradient id="horizonMoonSky" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" stopColor="#071326" />
                            <stop offset="96%" stopColor="#173255" />
                            <stop offset="100%" stopColor="#061A30" />
                          </linearGradient>
                          <linearGradient id="horizonMoonSea" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" stopColor="#081E36" />
                            <stop offset="100%" stopColor="#04101D" />
                          </linearGradient>
                        </defs>
                        <rect x="0" y="0" width="320" height="27" fill="url(#horizonMoonSky)" />
                        <rect x="0" y="27" width="320" height="17" fill="url(#horizonMoonSea)" />
                        <line x1="80" y1="4" x2="80" y2="40" stroke="white" strokeOpacity="0.22" strokeDasharray="4 4" strokeWidth="1.2" />
                        <line x1="160" y1="4" x2="160" y2="40" stroke="white" strokeOpacity="0.22" strokeDasharray="4 4" strokeWidth="1.2" />
                        <line x1="240" y1="4" x2="240" y2="40" stroke="white" strokeOpacity="0.22" strokeDasharray="4 4" strokeWidth="1.2" />
                        <line x1="0" y1="27" x2="320" y2="27" stroke="white" strokeOpacity="0.45" strokeWidth="1.3" />
                        {/* Маяк (реальная позиция на горизонте относительно камеры) */}
                        {(() => {
                          const lhFracRaw = 0.5 + wrapDeg(268 - seaState.cam) / 22;
                          const lhX = Math.max(6, Math.min(314, lhFracRaw * 320));
                          const lhInView = lhFracRaw >= 0 && lhFracRaw <= 1;
                          return (
                            <>
                              <rect x={lhX - 3} y="10" width="6" height="17" fill="#ECE8DF" fillOpacity={lhInView ? 1 : 0.45} />
                              <circle cx={lhX} cy="9" r="3" fill="#FFE082" fillOpacity={lhInView ? 1 : 0.4} />
                            </>
                          );
                        })()}
                        {/* Точка луны вдоль воды */}
                        <circle
                          cx={Math.max(10, Math.min(310, seaState.moonWaterPos * 320))}
                          cy="17"
                          r="11"
                          fill="#93C5FD"
                          fillOpacity="0.30"
                        />
                        <circle
                          cx={Math.max(10, Math.min(310, seaState.moonWaterPos * 320))}
                          cy="17"
                          r="5.2"
                          fill="#E2EEFF"
                          stroke="#93C5FD"
                          strokeWidth="1.2"
                        />
                      </svg>

                      <p className="text-[10px] leading-snug text-slate-300/75">
                        Пунктир: четверти кадра (25% / 50% / 75%) · Башня маяка показывает его реальное место на горизонте
                      </p>

                      <SliderRow
                        label="Положение луны"
                        valueText={`${Math.round(seaState.moonWaterPos * 100)}%`}
                        value={seaState.moonWaterPos}
                        min={0}
                        max={1}
                        step={0.01}
                        onChange={(v) => onUpdateState({ moonPathMode: 'anchored', scenicMoon: true, moonWaterPos: v }, true)}
                      />

                      <div className="flex flex-wrap items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => onUpdateState({ moonPathMode: 'anchored', scenicMoon: true, moonWaterPos: 0.66 }, true)}
                          className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition whitespace-nowrap ${
                            Math.abs(seaState.moonWaterPos - 0.66) < 0.03
                              ? 'bg-sky-300 text-slate-950'
                              : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                          }`}
                        >
                          У маяка (3-я четверть · 66%)
                        </button>
                        <button
                          type="button"
                          onClick={() => onUpdateState({ scenicMoon: !seaState.scenicMoon }, true)}
                          className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition whitespace-nowrap ${
                            seaState.scenicMoon
                              ? 'border border-sky-300/60 bg-sky-400/20 text-sky-100'
                              : 'border border-white/12 bg-white/[0.05] text-slate-300 hover:bg-white/12'
                          }`}
                        >
                          Луна в кадре
                        </button>
                        <button
                          type="button"
                          onClick={onPreviewMoon}
                          className="inline-flex items-center gap-1.5 rounded-lg border border-sky-300/50 bg-sky-400/15 px-3 py-1.5 text-xs font-semibold text-sky-100 transition hover:bg-sky-400/25 whitespace-nowrap"
                        >
                          <Moon className="h-3.5 w-3.5 shrink-0 text-sky-300" />
                          <span>Показать луну на небе</span>
                        </button>
                      </div>

                      <p className="text-[11px] leading-snug text-slate-300/80">
                        {solarElDeg > 1.2
                          ? 'Сейчас светло (день или высокий закат) — луна появится в сумерках/ночью или по кнопке «Показать луну на небе».'
                          : !seaState.scenicMoon || seaState.autoMode
                            ? 'Включён расчёт по реальной фазе: сегодня луна может быть ниже горизонта.'
                            : `Луна на небе в положении ${Math.round(seaState.moonWaterPos * 100)}%.`}
                      </p>
                    </div>
                  )}
                </div>
              </div>
            )}

            {activeTab === 'weather' && (
              <>
                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>Город и живая погода</span>
                  <div className="flex gap-1.5">
                    <input
                      type="text"
                      value={cityQuery}
                      onChange={(e) => onCityQueryChange(e.target.value)}
                      onKeyDown={(e) => e.key === 'Enter' && onSearchCity()}
                      placeholder="Город для реальной погоды"
                      className="min-w-0 flex-1 rounded-lg border border-white/14 bg-white/[0.05] px-3 py-2 text-xs text-white placeholder:text-slate-400 focus:border-amber-400/60 focus:outline-none"
                    />
                    <button
                      type="button"
                      onClick={onSearchCity}
                      disabled={isSearchingCity}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-white/16 bg-white/10 px-3 py-2 text-xs font-semibold text-white hover:bg-white/18 disabled:opacity-50 whitespace-nowrap shrink-0"
                    >
                      <Search className="h-3.5 w-3.5" />
                      <span>Найти</span>
                    </button>
                  </div>
                  {sourceStatus && (
                    <p className="text-[11px] leading-snug text-slate-300/85">{sourceStatus}</p>
                  )}
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>Быстрая погода</span>
                  <div className="flex flex-wrap gap-1.5">
                    {WEATHER_PRESETS.map((preset) => (
                      <button
                        key={preset.id}
                        type="button"
                        onClick={() => onSelectWeatherPreset(preset)}
                        className="rounded-lg border border-white/12 bg-white/[0.05] px-3 py-1.5 text-xs text-slate-100 transition hover:bg-white/14 whitespace-nowrap"
                      >
                        {preset.label}
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={onSelectRainbow}
                      className="rounded-lg border border-white/12 bg-white/[0.05] px-3 py-1.5 text-xs text-slate-100 transition hover:bg-white/14 whitespace-nowrap"
                    >
                      Радуга
                    </button>
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>Параметры атмосферы</span>
                  <SliderRow
                    label="Облака"
                    valueText={`${Math.round(seaState.cloud * 100)}%`}
                    value={seaState.cloud}
                    min={0}
                    max={1}
                    step={0.01}
                    onChange={(v) =>
                      onUpdateState({
                        autoMode: false,
                        cloud: v,
                        cloudLow: Math.min(1, v * 0.85),
                        cloudMid: Math.min(1, v * 0.95),
                        cloudHigh: Math.min(1, v * 0.72),
                      })
                    }
                  />
                  <SliderRow
                    label="Ветер"
                    valueText={`${Math.round(seaState.wind * 100)}%`}
                    value={seaState.wind}
                    min={0}
                    max={1}
                    step={0.01}
                    onChange={(v) =>
                      onUpdateState({
                        autoMode: false,
                        wind: v,
                        storm: seaState.rain > 0.8 && v > 0.8 ? 1 : 0,
                      })
                    }
                  />
                  <SliderRow
                    label="Дождь"
                    valueText={`${Math.round(seaState.rain * 100)}%`}
                    value={seaState.rain}
                    min={0}
                    max={1}
                    step={0.01}
                    onChange={(v) =>
                      onUpdateState({
                        autoMode: false,
                        rain: v,
                        storm: v > 0.8 && seaState.wind > 0.8 ? 1 : 0,
                      })
                    }
                  />
                  <SliderRow
                    label="Туман"
                    valueText={`${Math.round(seaState.fog * 100)}%`}
                    value={seaState.fog}
                    min={0}
                    max={1}
                    step={0.01}
                    onChange={(v) => onUpdateState({ autoMode: false, fog: v })}
                  />
                </div>
              </>
            )}

            {activeTab === 'ships' && (
              <>
                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>
                    Выбор корабля
                  </span>
                  <div className="grid grid-cols-2 gap-2">
                    {SHIP_CATALOG.map((entry) => {
                      const isSelected =
                        seaState.shipRotationMode === 'single' &&
                        seaState.selectedShipId === entry.id;
                      return (
                        <button
                          key={entry.id}
                          type="button"
                          onClick={() =>
                            onUpdateState({
                              selectedShipId: entry.id,
                              shipRotationMode: 'single',
                              shipOn: true,
                            })
                          }
                          className={`group flex flex-col overflow-hidden rounded-xl border p-1.5 text-left transition ${
                            isSelected
                              ? 'border-amber-400/80 bg-amber-500/15 text-white'
                              : 'border-white/10 bg-white/[0.04] text-slate-200 hover:bg-white/10'
                          }`}
                        >
                          <ShipPreviewThumb
                            shipId={entry.id}
                            className="aspect-[16/9] w-full rounded-lg border border-white/10"
                          />
                          <span className="mt-1.5 truncate text-xs font-semibold">
                            {entry.title}
                          </span>
                          <span className="truncate text-[10px] text-slate-300/80">
                            {entry.subtitle}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>Управление и чередование</span>
                  <div className="flex flex-wrap items-center gap-3">
                    <label className="flex cursor-pointer items-center gap-1.5 text-xs font-medium text-slate-100">
                      <input
                        type="checkbox"
                        checked={seaState.shipOn}
                        onChange={(e) => onUpdateState({ shipOn: e.target.checked })}
                        className="accent-amber-500"
                      />
                      <span>Показывать корабли</span>
                    </label>
                    <button
                      type="button"
                      onClick={onCallShip}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-amber-300/35 bg-amber-500/15 px-3 py-2 text-xs font-semibold text-amber-100 hover:bg-amber-500/25 whitespace-nowrap"
                    >
                      <Play className="h-3.5 w-3.5 text-amber-300" />
                      <span>Вызвать сейчас</span>
                    </button>
                    <label className="flex cursor-pointer items-center gap-1.5 text-xs text-slate-200">
                      <input
                        type="checkbox"
                        checked={seaState.fastShip}
                        onChange={(e) => onUpdateState({ fastShip: e.target.checked })}
                        className="accent-amber-500"
                      />
                      <span>Быстрый</span>
                    </label>
                  </div>

                  <div className={subGroupClass}>
                    <span className="block text-[11px] font-semibold text-slate-300">
                      Показ кораблей
                    </span>
                    <div className="grid grid-cols-2 gap-1.5">
                      {(
                        [
                          ['single', 'Один'],
                          ['random_all', 'Все подряд'],
                        ] as [ShipRotationMode, string][]
                      ).map(([mode, label]) => (
                        <button
                          key={mode}
                          type="button"
                          onClick={() =>
                            onUpdateState({ shipRotationMode: mode, shipOn: true })
                          }
                          className={`rounded-lg py-1.5 text-xs font-medium transition whitespace-nowrap ${
                            seaState.shipRotationMode === mode
                              ? 'bg-amber-400 font-semibold text-slate-950'
                              : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>

                    <span className="block pt-1 text-[11px] font-semibold text-slate-300">
                      Качество корабля
                    </span>
                    <div className="grid grid-cols-4 gap-1.5">
                      {(
                        [
                          ['auto', 'Авто'],
                          ['low', 'Низкое'],
                          ['good', 'Хорошее'],
                          ['best', 'Лучшее'],
                        ] as [ShipQuality, string][]
                      ).map(([qId, label]) => (
                        <button
                          key={qId}
                          type="button"
                          onClick={() => onUpdateState({ shipQuality: qId })}
                          className={`rounded-lg py-1.5 text-[11px] font-medium transition whitespace-nowrap ${
                            seaState.shipQuality === qId
                              ? 'bg-white/22 font-semibold text-white'
                              : 'border border-white/10 bg-white/[0.04] text-slate-300 hover:bg-white/10'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                  </div>

                  <p className="text-[11px] leading-snug text-slate-300/80">
                    В штиль и при слабом ветре (&lt; 18%) вёсла выходят в уключины и гребут, а при свежем ветре убираются внутрь судна.
                  </p>

                  {onOpenShipsInspector3D && (
                    <button
                      type="button"
                      onClick={onOpenShipsInspector3D}
                      className="inline-flex w-full items-center justify-center gap-1.5 rounded-lg border border-sky-300/35 bg-sky-500/10 px-3 py-2 text-xs font-semibold text-sky-200 transition hover:bg-sky-500/20"
                    >
                      <Ship className="h-3.5 w-3.5 text-sky-300" />
                      <span>Рассмотреть корабли в 3D (360°)</span>
                    </button>
                  )}
                </div>
              </>
            )}

            {activeTab === 'lighthouse' && (
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                <div className={mainSectionClass}>
                  <div className="flex items-center justify-between gap-2">
                    <span className={mainHeadingClass}>Вариант маяка</span>
                    <label className="flex cursor-pointer items-center gap-2 text-xs font-semibold text-slate-200">
                      <input
                        type="checkbox"
                        checked={seaState.lhOn}
                        onChange={(e) => onUpdateState({ lhOn: e.target.checked })}
                        className="accent-amber-500"
                      />
                      <span>Маяк включён</span>
                    </label>
                  </div>

                  <div className="space-y-2">
                    {(
                      [
                        ['cottage', 'Маяк с домиком', 'Белая башня с галереей, домик смотрителя с двумя окнами и трубой'],
                        ['striped', 'Полосатый', 'Классический красно-белый прибрежный маяк'],
                        ['stone', 'Каменный', 'Древняя скальная башня из тесаного камня'],
                        ['portland_head', 'Портленд-Хед (США)', 'Белая башня и двухэтажный дом смотрителя с красной черепицей и верандой'],
                        ['eddystone', 'Эддистоун (Великобритания)', 'Полосатая башня «ствол дуба» на ступенчатом гранитном барабане'],
                        ['petit_minou', 'Пети-Мину (Франция)', 'Каменный маяк с пристройкой и изогнутым арочным виадуком'],
                        ['fanad_head', 'Фанади-Хед (Ирландия)', 'Комплекс белых домиков за каменной оградой, шиферные крыши и башня'],
                        ['dragonfire', 'Цитадель Драконьего Огня', 'Чёрная обсидиановая твердыня с медными поясами и синим пламенем'],
                        ['st_clement', 'Часовня Святого Климента', 'Каменная башня со звонницей и готической часовней с витражами'],
                      ] as [LighthouseStyle, string, string][]
                    ).map(([styleId, title, desc]) => {
                      const isSelected = seaState.lhStyle === styleId;
                      return (
                        <button
                          key={styleId}
                          type="button"
                          onClick={() => onUpdateState({ lhStyle: styleId, lhOn: true })}
                          className={`flex w-full items-center gap-3 rounded-xl border p-2.5 text-left transition ${
                            isSelected
                              ? 'border-sky-300/70 bg-[#142c4c]'
                              : 'border-white/14 bg-white/[0.04] hover:border-white/25 hover:bg-white/[0.08]'
                          }`}
                        >
                          <LighthousePreviewThumb
                            style={styleId}
                            className="h-14 w-24 shrink-0 rounded-lg border border-white/10"
                          />
                          <div className="min-w-0 flex-1">
                            <p className="truncate text-xs font-bold text-white">{title}</p>
                            <p className="mt-0.5 line-clamp-2 text-[11px] leading-snug text-slate-300/80">
                              {desc}
                            </p>
                          </div>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <div className="flex items-center gap-2">
                    <Lightbulb className="h-4 w-4 text-amber-300" />
                    <span className={mainHeadingClass}>Режим луча</span>
                  </div>

                  <div className={subGroupClass}>
                    <span className="block text-[11px] font-semibold text-slate-300">
                      Вращение прожектора
                    </span>
                    <div className="grid grid-cols-3 gap-1.5">
                      {(
                        [
                          ['fixed', 'Фикс'],
                          ['slow', 'Медленно'],
                          ['fast', 'Быстро'],
                        ] as [LighthouseMode, string][]
                      ).map(([id, label]) => (
                        <button
                          key={id}
                          type="button"
                          onClick={() => onUpdateState({ lhMode: id })}
                          className={`rounded-lg py-2 text-xs font-semibold transition whitespace-nowrap ${
                            seaState.lhMode === id
                              ? 'bg-amber-400 text-slate-950'
                              : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                  </div>

                  <p className="text-[11px] leading-snug text-slate-300/80">
                    Маяк стоит на каменной гряде в правой части кадра. В сумерки и ночью зажигаются фонарь и тёплые окна домика.
                  </p>

                  <a
                    href="/lighthouses.html"
                    className="inline-flex w-full items-center justify-center gap-1.5 rounded-lg border border-amber-300/35 bg-amber-500/10 px-3 py-2 text-xs font-semibold text-amber-200 transition hover:bg-amber-500/20"
                  >
                    <Lightbulb className="h-3.5 w-3.5 text-amber-300" />
                    <span>Открыть галерею 20 маяков</span>
                  </a>
                </div>
              </div>
            )}

            {activeTab === 'scene' && (
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>
                    Ключевой экран и режим обоев
                  </span>

                  <div className={subGroupClass}>
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-semibold text-slate-200">
                        Режим экранов (экономия заряда)
                      </span>
                      <span className="text-[10px] text-emerald-300">
                        {seaState.scrollMode === 'fixed' ? 'Секторный рендер' : 'Полный 360°'}
                      </span>
                    </div>
                    <div className="grid grid-cols-2 gap-1.5">
                      {(
                        [
                          ['fixed', '1 экран (Эконом)'],
                          ['panorama', 'Панорама 360°'],
                        ] as [WallpaperScrollMode, string][]
                      ).map(([mode, label]) => (
                        <button
                          key={mode}
                          type="button"
                          onClick={() => onUpdateState({ scrollMode: mode })}
                          className={`rounded-lg py-2 text-xs font-semibold transition whitespace-nowrap ${
                            seaState.scrollMode === mode
                              ? 'bg-emerald-400 text-slate-950'
                              : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={onToggleFramingHomeCenter}
                    className={`inline-flex w-full items-center justify-center gap-1.5 rounded-lg px-3 py-2 text-xs font-semibold transition whitespace-nowrap ${
                      isFramingHomeCenter
                        ? 'bg-amber-400 text-slate-950'
                        : 'border border-amber-300/35 bg-amber-500/15 text-amber-100 hover:bg-amber-500/25'
                    }`}
                  >
                    <Crosshair className="h-3.5 w-3.5" />
                    <span>Выставить ключевой кадр пальцем</span>
                  </button>

                  <div className={subGroupClass}>
                    <div className="flex items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold text-slate-200">
                        <Compass className="h-3.5 w-3.5 text-sky-300" />
                        <span>Режим гироскопа</span>
                      </span>
                      <span className="text-[10px] text-sky-200/80">
                        {seaState.gyroMode === 'off'
                          ? 'Отключён'
                          : seaState.gyroMode === 'horizon'
                            ? 'Влево-вправо по горизонту'
                            : 'Поворот и наклон 3D'}
                      </span>
                    </div>
                    <div className="grid grid-cols-3 gap-1.5">
                      {(
                        [
                          ['off', 'Выкл'],
                          ['horizon', 'По горизонту'],
                          ['full', 'Полный 3D'],
                        ] as [GyroMode, string][]
                      ).map(([mode, label]) => (
                        <button
                          key={mode}
                          type="button"
                          onClick={() => onSelectGyroMode(mode)}
                          className={`rounded-lg py-1.5 text-[11px] font-semibold transition whitespace-nowrap ${
                            seaState.gyroMode === mode
                              ? 'bg-amber-400 text-slate-950'
                              : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                    <p className="text-[10px] leading-snug text-slate-300/80">
                      {seaState.gyroMode === 'off'
                        ? 'Обзор поворотом и наклоном устройства выключен.'
                        : seaState.gyroMode === 'horizon'
                          ? 'Кадр смещается только вдоль горизонта влево-вправо, не уходя в небо или к воде.'
                          : 'Полный 3D-обзор: поворот по горизонту, наклон к небу и к волнам.'}
                    </p>
                  </div>

                  <div className={subGroupClass}>
                    <div className="flex items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold text-slate-200">
                        <Waves className="h-3.5 w-3.5 text-sky-300" />
                        <span>Качка на волнах</span>
                      </span>
                      <span className="font-mono-tabular text-[11px] font-bold text-sky-200">
                        {Math.round(seaState.waveBob * 100) === 0
                          ? 'Выкл'
                          : `${Math.round(seaState.waveBob * 100)}%`}
                      </span>
                    </div>
                    <input
                      type="range"
                      className="ocean-slider w-full"
                      min={0}
                      max={1}
                      step={0.01}
                      value={seaState.waveBob}
                      onChange={(e) => onUpdateState({ waveBob: parseFloat(e.target.value) })}
                    />
                    <div className="grid grid-cols-4 gap-1.5">
                      {(
                        [
                          [0, 'Выкл', Math.round(seaState.waveBob * 100) === 0],
                          [0.35, 'Лёгкая', Math.round(seaState.waveBob * 100) >= 1 && Math.round(seaState.waveBob * 100) <= 45],
                          [0.65, 'Средняя', Math.round(seaState.waveBob * 100) >= 46 && Math.round(seaState.waveBob * 100) <= 79],
                          [1.0, 'Штормовая', Math.round(seaState.waveBob * 100) >= 80],
                        ] as [number, string, boolean][]
                      ).map(([val, label, selected]) => (
                        <button
                          key={label}
                          type="button"
                          onClick={() => onUpdateState({ waveBob: val })}
                          className={`rounded-lg py-1.5 text-[11px] font-medium transition whitespace-nowrap ${
                            selected
                              ? 'bg-sky-400 font-semibold text-slate-950'
                              : 'border border-white/10 bg-white/[0.04] text-slate-300 hover:bg-white/10'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                    <p className="text-[10px] leading-snug text-slate-300/80">
                      Плавное покачивание камеры на воде с поправкой на силу ветра.
                    </p>
                  </div>

                  <SliderRow
                    label="Горизонт"
                    valueText={`${Math.round(seaState.cam)}°`}
                    value={seaState.cam}
                    min={0}
                    max={360}
                    step={1}
                    onChange={(v) =>
                      onUpdateState({
                        cam: v,
                        windDir: (((seaState.windDir - seaState.cam + v) % 360) + 360) % 360,
                      })
                    }
                  />
                  <SliderRow
                    label="Наклон"
                    valueText={`${seaState.camPitch >= 0 ? `+${seaState.camPitch.toFixed(0)}` : seaState.camPitch.toFixed(0)}°`}
                    value={seaState.camPitch}
                    min={-20}
                    max={20}
                    step={1}
                    onChange={(v) => onUpdateState({ camPitch: v })}
                  />
                  <p className="text-[11px] leading-snug text-slate-400">
                    Закрытие меню (×) позволяет свободно крутить камеру для просмотра, не сбивая сохранённый ключевой кадр.
                  </p>
                </div>

                <div className={mainSectionClass}>
                  <div className="flex items-center justify-between gap-2">
                    <span className={mainHeadingClass}>Оттенок ночи</span>
                    <span className="font-mono-tabular rounded-md bg-white/10 px-2 py-0.5 text-[11px] font-bold text-sky-200">
                      {nightLabel}
                    </span>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateState({
                          nightShade: Math.max(-0.6, Math.round((seaState.nightShade - 0.1) * 100) / 100),
                        })
                      }
                      aria-label="Сделать ночь темнее"
                      className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-white/14 bg-white/[0.06] text-slate-100 hover:bg-white/14"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <input
                      type="range"
                      className="ocean-slider min-w-0 flex-1"
                      min={-0.6}
                      max={0.8}
                      step={0.05}
                      value={seaState.nightShade}
                      onChange={(e) =>
                        onUpdateState({ nightShade: parseFloat(e.target.value) })
                      }
                    />
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateState({
                          nightShade: Math.min(0.8, Math.round((seaState.nightShade + 0.1) * 100) / 100),
                        })
                      }
                      aria-label="Сделать ночь светлее"
                      className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-white/14 bg-white/[0.06] text-slate-100 hover:bg-white/14"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="flex justify-between text-[10px] text-slate-400">
                    <span>Темнее (OLED)</span>
                    <button
                      type="button"
                      onClick={() => onUpdateState({ nightShade: 0 })}
                      className="text-sky-300 hover:underline"
                    >
                      Сброс 0%
                    </button>
                    <span>Светлее (детали волн)</span>
                  </div>
                </div>

                <div className={mainSectionClass}>
                  <span className={`block ${mainHeadingClass}`}>Графика и объекты</span>

                  <div className={subGroupClass}>
                    <span className="block text-[11px] font-semibold text-slate-300">Цветопередача</span>
                    <div className="grid grid-cols-2 gap-1.5">
                      {(
                        [
                          ['vivid', 'Красота'],
                          ['real', 'Реальные цвета'],
                        ] as [ColorProfile, string][]
                      ).map(([id, label]) => (
                        <button
                          key={id}
                          type="button"
                          onClick={() => onUpdateState({ colorProfile: id })}
                          className={`rounded-lg py-1.5 text-xs font-medium transition ${
                            seaState.colorProfile === id
                              ? 'bg-amber-400 font-semibold text-slate-950'
                              : 'border border-white/12 bg-white/[0.05] text-slate-200 hover:bg-white/12'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>

                    <span className="block pt-1 text-[11px] font-semibold text-slate-300">Качество рендера</span>
                    <div className="grid grid-cols-3 gap-1.5 pt-1">
                      {(
                        [
                          ['auto', 'Качество: авто'],
                          ['eco', 'Эконом 20'],
                          ['max', 'Максимум'],
                        ] as [QualityMode, string][]
                      ).map(([id, label]) => (
                        <button
                          key={id}
                          type="button"
                          onClick={() => onUpdateState({ qualityMode: id })}
                          className={`rounded-lg py-1.5 text-[11px] font-medium transition whitespace-nowrap ${
                            seaState.qualityMode === id
                              ? 'bg-white/22 font-semibold text-white'
                              : 'border border-white/10 bg-white/[0.04] text-slate-300 hover:bg-white/10'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="flex flex-wrap gap-x-4 gap-y-2 pt-1 text-xs text-slate-200">
                    <label className="flex cursor-pointer items-center gap-2">
                      <input
                        type="checkbox"
                        checked={seaState.birdsOn}
                        onChange={(e) => onUpdateState({ birdsOn: e.target.checked })}
                        className="accent-amber-500"
                      />
                      <span>Чайки</span>
                    </label>
                    <label className="flex cursor-pointer items-center gap-2">
                      <input
                        type="checkbox"
                        checked={seaState.dropsOn}
                        onChange={(e) => onUpdateState({ dropsOn: e.target.checked })}
                        className="accent-amber-500"
                      />
                      <span>Капли</span>
                    </label>
                    <label className="flex cursor-pointer items-center gap-2">
                      <input
                        type="checkbox"
                        checked={seaState.showWeatherHud}
                        onChange={(e) => onUpdateState({ showWeatherHud: e.target.checked })}
                        className="accent-amber-500"
                      />
                      <span>Плашка погоды</span>
                    </label>
                  </div>
                </div>
              </div>
            )}

            {activeTab === 'hidden' && hiddenUnlocked && (
              <HiddenTrajectoriesTab
                seaState={seaState}
                simHours={simHours}
                liveShipRef={liveShipRef}
              />
            )}
          </div>
        </aside>
      )}
    </>
  );
}
