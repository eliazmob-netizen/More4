import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { SHIP_CATALOG, type ShipId } from '../simulation/types';
import { VingilotRenderer } from '../simulation/vingilotRenderer';

interface ShipInspector3DProps {
  initialShipId: ShipId;
  onBack: () => void;
}

type LightingMode = 'day' | 'sunset' | 'night';

const DEFAULT_CAMERA: Record<ShipId, { yaw: number; pitch: number; zoom: number }> = {
  vingilot_large: { yaw: 36, pitch: 14, zoom: 18 },
  vingilot_mini: { yaw: 38, pitch: 15, zoom: 13 },
};

function clamp(v: number, lo: number, hi: number): number {
  return Math.max(lo, Math.min(hi, v));
}

export function ShipInspector3D({ initialShipId, onBack }: ShipInspector3DProps) {
  const [selectedShipId, setSelectedShipId] = useState<ShipId>(initialShipId);
  const [lightingMode, setLightingMode] = useState<LightingMode>('sunset');
  const [oarsDeployed, setOarsDeployed] = useState(false);
  const [autoSpin, setAutoSpin] = useState(true);
  const [orbit, setOrbit] = useState(() => DEFAULT_CAMERA[initialShipId]);
  const [glError, setGlError] = useState<string | null>(null);

  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const pointersRef = useRef<Map<number, { x: number; y: number }>>(new Map());
  const pinchDistRef = useRef<number | null>(null);
  const yawRef = useRef<number>(DEFAULT_CAMERA[initialShipId].yaw);

  const stateRef = useRef({
    selectedShipId,
    lightingMode,
    oarsDeployed,
    autoSpin,
    orbit,
    oarDeploySmooth: oarsDeployed ? 1 : 0,
  });

  stateRef.current.selectedShipId = selectedShipId;
  stateRef.current.lightingMode = lightingMode;
  stateRef.current.oarsDeployed = oarsDeployed;
  stateRef.current.autoSpin = autoSpin;
  stateRef.current.orbit = orbit;

  const selectedShip = useMemo(
    () => SHIP_CATALOG.find((s) => s.id === selectedShipId) ?? SHIP_CATALOG[0],
    [selectedShipId],
  );

  const selectShip = useCallback((id: ShipId) => {
    setSelectedShipId(id);
    yawRef.current = DEFAULT_CAMERA[id].yaw;
    setOrbit(DEFAULT_CAMERA[id]);
  }, []);

  const resetCamera = useCallback(() => {
    const def = DEFAULT_CAMERA[stateRef.current.selectedShipId];
    yawRef.current = def.yaw;
    setOrbit(def);
  }, []);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    let disposed = false;
    let rafId = 0;
    let renderer: VingilotRenderer | null = null;
    let gl: WebGLRenderingContext | null = null;

    const initGl = () => {
      gl = canvas.getContext('webgl', {
        alpha: true,
        antialias: true,
        depth: true,
        powerPreference: 'high-performance',
      });
      if (!gl) {
        setGlError('WebGL недоступен для 3D-осмотра.');
        return;
      }
      setGlError(null);
      renderer?.dispose();
      renderer = new VingilotRenderer(gl);
    };

    initGl();

    const handleContextLost = (e: Event) => {
      e.preventDefault();
      cancelAnimationFrame(rafId);
    };
    const handleContextRestored = () => {
      initGl();
      rafId = requestAnimationFrame(tick);
    };

    canvas.addEventListener('webglcontextlost', handleContextLost);
    canvas.addEventListener('webglcontextrestored', handleContextRestored);

    let lastMs = performance.now();
    const startMs = lastMs;

    const tick = (nowMs: number) => {
      if (disposed) return;
      const dt = clamp((nowMs - lastMs) * 0.001, 0, 0.08);
      lastMs = nowMs;

      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const cssW = canvas.clientWidth || window.innerWidth;
      const cssH = canvas.clientHeight || window.innerHeight;
      const targetW = Math.max(2, Math.round(cssW * dpr));
      const targetH = Math.max(2, Math.round(cssH * dpr));
      if (canvas.width !== targetW || canvas.height !== targetH) {
        canvas.width = targetW;
        canvas.height = targetH;
      }

      const cur = stateRef.current;
      const targetDeploy = cur.oarsDeployed ? 1 : 0;
      cur.oarDeploySmooth += (targetDeploy - cur.oarDeploySmooth) * Math.min(1, dt * 4.5);

      if (cur.autoSpin && pointersRef.current.size === 0) {
        yawRef.current = (yawRef.current + dt * 14) % 360;
      }

      const tSec = (nowMs - startMs) * 0.001;
      if (renderer) {
        renderer.renderInspector({
          viewportW: targetW,
          viewportH: targetH,
          shipId: cur.selectedShipId,
          orbitYawDeg: yawRef.current,
          orbitPitchDeg: cur.orbit.pitch,
          zoomDist: cur.orbit.zoom,
          lightingMode: cur.lightingMode,
          timeSec: tSec,
          wind: cur.oarsDeployed ? 0.14 : 0.72,
          oarDeploy: cur.oarDeploySmooth,
          oarPhase: tSec * 2.1,
        });
      }

      rafId = requestAnimationFrame(tick);
    };

    rafId = requestAnimationFrame(tick);

    return () => {
      disposed = true;
      cancelAnimationFrame(rafId);
      canvas.removeEventListener('webglcontextlost', handleContextLost);
      canvas.removeEventListener('webglcontextrestored', handleContextRestored);
      renderer?.dispose();
    };
  }, []);

  const onPointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pointersRef.current.size === 2) {
      const pts = Array.from(pointersRef.current.values());
      pinchDistRef.current = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
    }
  };

  const onPointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const prevPt = pointersRef.current.get(e.pointerId);
    if (!prevPt) return;

    const dx = e.clientX - prevPt.x;
    const dy = e.clientY - prevPt.y;
    pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });

    if (pointersRef.current.size >= 2) {
      const pts = Array.from(pointersRef.current.values());
      const dist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
      if (pinchDistRef.current !== null && dist > 10) {
        const delta = pinchDistRef.current - dist;
        setOrbit((prev) => ({
          ...prev,
          zoom: clamp(prev.zoom + delta * 0.045, 7, 42),
        }));
      }
      pinchDistRef.current = dist;
      return;
    }

    setAutoSpin(false);
    yawRef.current = (yawRef.current - dx * 0.42 + 360) % 360;
    setOrbit((prev) => ({
      ...prev,
      yaw: yawRef.current,
      pitch: clamp(prev.pitch + dy * 0.32, -18, 65),
    }));
  };

  const onPointerUp = (e: React.PointerEvent<HTMLCanvasElement>) => {
    pointersRef.current.delete(e.pointerId);
    if (pointersRef.current.size < 2) {
      pinchDistRef.current = null;
    }
  };

  const onWheel = (e: React.WheelEvent<HTMLCanvasElement>) => {
    setOrbit((prev) => ({
      ...prev,
      zoom: clamp(prev.zoom + e.deltaY * 0.015, 7, 42),
    }));
  };

  const bgGradient =
    lightingMode === 'day'
      ? 'from-[#335a8a] via-[#547aa8] to-[#1a3352]'
      : lightingMode === 'sunset'
        ? 'from-[#1a1830] via-[#4a2e45] to-[#111524]'
        : 'from-[#040914] via-[#0c1a30] to-[#050b16]';

  return (
    <div className={`relative h-full w-full overflow-hidden bg-gradient-to-b ${bgGradient} text-white select-none`}>
      <canvas
        ref={canvasRef}
        className="block h-full w-full touch-none cursor-grab active:cursor-grabbing"
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={onPointerUp}
        onPointerCancel={onPointerUp}
        onWheel={onWheel}
      />

      {glError && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center px-6">
          <div className="rounded-xl border border-white/15 bg-black/75 px-4 py-3 text-sm text-red-200 backdrop-blur-md">
            {glError}
          </div>
        </div>
      )}

      {/* Top HUD */}
      <header className="pointer-events-none absolute inset-x-0 top-0 flex flex-wrap items-start justify-between gap-3 p-4 sm:p-5">
        <div className="pointer-events-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            className="rounded-xl border border-white/15 bg-[#0a1424]/75 px-3.5 py-2 text-xs font-medium text-white/95 backdrop-blur-md transition hover:border-amber-400/50 hover:bg-[#112038]/85"
          >
            ← Назад к сцене
          </button>
          <div className="rounded-xl border border-white/12 bg-[#0a1424]/70 px-3.5 py-2 backdrop-blur-md">
            <div className="text-xs font-semibold tracking-wide text-amber-300">3D-ОСМОТР КОРАБЛЕЙ</div>
            <div className="text-sm font-medium text-white">{selectedShip.title}</div>
          </div>
        </div>

        <div className="pointer-events-auto flex flex-wrap items-center gap-2">
          {SHIP_CATALOG.map((ship) => {
            const active = ship.id === selectedShipId;
            return (
              <button
                key={ship.id}
                type="button"
                onClick={() => selectShip(ship.id)}
                className={`rounded-xl border px-3 py-2 text-left transition backdrop-blur-md ${
                  active
                    ? 'border-amber-400/70 bg-amber-500/20 text-amber-100'
                    : 'border-white/12 bg-[#0a1424]/70 text-slate-200 hover:border-white/25'
                }`}
              >
                <div className="text-xs font-semibold">{ship.title}</div>
                <div className="font-mono text-[11px] tabular-nums text-slate-300">
                  {ship.mastCount} мачт · {ship.sailCount} парус · {ship.oarPairs} пар вёсел
                </div>
              </button>
            );
          })}
        </div>
      </header>

      {/* Bottom controls */}
      <footer className="pointer-events-none absolute inset-x-0 bottom-0 flex flex-wrap items-end justify-between gap-3 p-4 sm:p-5">
        <div className="pointer-events-auto rounded-xl border border-white/12 bg-[#0a1424]/75 px-3.5 py-2.5 backdrop-blur-md">
          <div className="text-[11px] text-slate-300">{selectedShip.subtitle}</div>
          <div className="mt-1 font-mono text-[11px] tabular-nums text-slate-400">
            Перетаскивание: 360° · Колёсико / щипок: зум ({orbit.zoom.toFixed(1)} м)
          </div>
        </div>

        <div className="pointer-events-auto flex flex-wrap items-center gap-2 rounded-xl border border-white/12 bg-[#0a1424]/75 p-2 backdrop-blur-md">
          <div className="flex items-center gap-1 border-r border-white/10 pr-2">
            {(
              [
                ['day', 'День'],
                ['sunset', 'Закат'],
                ['night', 'Ночь'],
              ] as const
            ).map(([mode, label]) => (
              <button
                key={mode}
                type="button"
                onClick={() => setLightingMode(mode)}
                className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition ${
                  lightingMode === mode
                    ? 'bg-amber-500/25 text-amber-200 ring-1 ring-amber-400/50'
                    : 'text-slate-300 hover:bg-white/10'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={() => setOarsDeployed((v) => !v)}
            className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition ${
              oarsDeployed
                ? 'bg-sky-500/25 text-sky-200 ring-1 ring-sky-400/50'
                : 'text-slate-300 hover:bg-white/10'
            }`}
          >
            {oarsDeployed ? 'Вёсла (штиль)' : 'Паруса (ветер)'}
          </button>

          <button
            type="button"
            onClick={() => setAutoSpin((v) => !v)}
            className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition ${
              autoSpin
                ? 'bg-emerald-500/20 text-emerald-200 ring-1 ring-emerald-400/40'
                : 'text-slate-300 hover:bg-white/10'
            }`}
          >
            {autoSpin ? 'Автоповорот' : 'Пауза'}
          </button>

          <div className="flex items-center gap-1 border-l border-white/10 pl-2">
            <button
              type="button"
              onClick={() => setOrbit((prev) => ({ ...prev, zoom: clamp(prev.zoom - 2.5, 7, 42) }))}
              className="rounded-lg px-2.5 py-1.5 font-mono text-xs text-slate-200 hover:bg-white/10"
              aria-label="Приблизить"
            >
              +
            </button>
            <button
              type="button"
              onClick={() => setOrbit((prev) => ({ ...prev, zoom: clamp(prev.zoom + 2.5, 7, 42) }))}
              className="rounded-lg px-2.5 py-1.5 font-mono text-xs text-slate-200 hover:bg-white/10"
              aria-label="Отдалить"
            >
              −
            </button>
            <button
              type="button"
              onClick={resetCamera}
              className="rounded-lg px-2.5 py-1.5 text-xs text-slate-300 hover:bg-white/10"
            >
              Сброс
            </button>
          </div>
        </div>
      </footer>
    </div>
  );
}
