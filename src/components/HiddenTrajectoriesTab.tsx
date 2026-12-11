import { useEffect, useRef, useState } from 'react';
import { Eye, Maximize2, Moon, Ship, Sun, X } from 'lucide-react';
import {
  clamp,
  D,
  formatHours,
  moonAdjusted,
  solar,
  solarAdjusted,
  sunTimes,
  wrapDeg,
} from '../simulation/atmosphere';
import { simulateShipRoute } from '../simulation/overlay';
import {
  SHIP_CATALOG,
  type LiveShipSnapshot,
  type SeaState,
} from '../simulation/types';

export type TrajectoryTopic = 'sun' | 'moon' | 'ships';

interface HiddenTrajectoriesTabProps {
  seaState: SeaState;
  simHours: number;
  liveShipRef?: React.MutableRefObject<LiveShipSnapshot | null>;
}

const MODE_COLORS: string[] = [
  '#38bdf8', // 0: diagonal foreground
  '#fbbf24', // 1: mid L->R
  '#f472b6', // 2: mid R->L
  '#c084fc', // 3: fade to horizon point
  '#34d399', // 4: emerge from horizon point
  '#fb7185', // 5: far behind lighthouse L->R
  '#22d3ee', // 6: far behind lighthouse R->L
];

const MODE_SHORT_LABELS: string[] = [
  '0 · Диагональ',
  '1 · Горизонт →',
  '2 · Горизонт ←',
  '3 · Уход в точку',
  '4 · Выход из точки',
  '5 · За маяком →',
  '6 · За маяком ←',
];

function formatAzCompass(azRad: number): number {
  return (((azRad / D + 180) % 360) + 360) % 360;
}

function drawSkyTrajectory(
  canvas: HTMLCanvasElement,
  kind: 'sun' | 'moon',
  seaState: SeaState,
  simHours: number,
  liveSnap: LiveShipSnapshot | null,
  detailed: boolean,
) {
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  const w = canvas.width;
  const h = canvas.height;
  const camEff = liveSnap?.camEff ?? seaState.cam;
  const aspect = liveSnap?.aspect ?? 9 / 16;
  const nowMs = Date.now();

  ctx.clearRect(0, 0, w, h);

  // Background sky & sea bands
  const minEl = -14;
  const maxEl = 54;
  const spanAz = detailed ? 240 : 190; // degrees centered on camEff
  const padL = detailed ? 46 : 12;
  const padR = detailed ? 20 : 12;
  const padT = detailed ? 26 : 10;
  const padB = detailed ? 36 : 14;
  const plotW = Math.max(20, w - padL - padR);
  const plotH = Math.max(20, h - padT - padB);

  const toX = (compassDeg: number) => {
    const rel = wrapDeg(compassDeg - camEff);
    return padL + ((rel + spanAz * 0.5) / spanAz) * plotW;
  };
  const toY = (elDeg: number) => {
    const t = (elDeg - minEl) / (maxEl - minEl);
    return padT + (1 - t) * plotH;
  };

  const horY = toY(0);

  // Sky gradient
  const skyGrad = ctx.createLinearGradient(0, padT, 0, horY);
  if (kind === 'sun') {
    skyGrad.addColorStop(0, '#0a1932');
    skyGrad.addColorStop(0.6, '#183459');
    skyGrad.addColorStop(1, '#4c384f');
  } else {
    skyGrad.addColorStop(0, '#050d1c');
    skyGrad.addColorStop(0.7, '#0d1e3a');
    skyGrad.addColorStop(1, '#193254');
  }
  ctx.fillStyle = skyGrad;
  ctx.fillRect(padL, padT, plotW, Math.max(0, horY - padT));

  // Below-horizon sea band
  const seaGrad = ctx.createLinearGradient(0, horY, 0, padT + plotH);
  seaGrad.addColorStop(0, '#0b2238');
  seaGrad.addColorStop(1, '#040c18');
  ctx.fillStyle = seaGrad;
  ctx.fillRect(padL, horY, plotW, Math.max(0, padT + plotH - horY));

  ctx.save();
  ctx.beginPath();
  ctx.rect(padL, padT, plotW, plotH);
  ctx.clip();

  // Portrait 9:16 FOV (±33.7°) & Landscape 16:9 FOV (±50.0°) bands around camEff
  const halfPortrait = 33.7;
  const halfLandscape = 50.0;
  const pLeft = toX(camEff - halfPortrait);
  const pRight = toX(camEff + halfPortrait);
  const lLeft = toX(camEff - halfLandscape);
  const lRight = toX(camEff + halfLandscape);

  ctx.fillStyle = 'rgba(56, 189, 248, 0.06)';
  ctx.fillRect(lLeft, padT, lRight - lLeft, plotH);
  ctx.fillStyle = 'rgba(251, 191, 36, 0.09)';
  ctx.fillRect(pLeft, padT, pRight - pLeft, plotH);

  // Vertical elevation grid + FOV boundaries
  ctx.strokeStyle = 'rgba(255,255,255,0.08)';
  ctx.lineWidth = 1;
  for (const elTick of [15, 30, 45]) {
    const yy = toY(elTick);
    ctx.beginPath();
    ctx.moveTo(padL, yy);
    ctx.lineTo(padL + plotW, yy);
    ctx.stroke();
  }

  // Max top-of-screen elevation line (~28-36° depending on camPitch)
  const normAspect = clamp((aspect - 0.85) / 0.65, 0, 1);
  const halfFovV = Math.atan((0.5 * (1 + normAspect * 0.1)) / 1.15) / D;
  const topVisibleEl = clamp(seaState.camPitch + halfFovV - 4.5, 10, 48);
  const topVisY = toY(topVisibleEl);
  ctx.setLineDash([4, 4]);
  ctx.strokeStyle = 'rgba(148, 163, 184, 0.35)';
  ctx.beginPath();
  ctx.moveTo(pLeft, topVisY);
  ctx.lineTo(pRight, topVisY);
  ctx.stroke();
  ctx.setLineDash([]);

  // FOV edge lines
  ctx.strokeStyle = 'rgba(251, 191, 36, 0.42)';
  ctx.setLineDash([4, 3]);
  ctx.beginPath();
  ctx.moveTo(pLeft, padT);
  ctx.lineTo(pLeft, padT + plotH);
  ctx.moveTo(pRight, padT);
  ctx.lineTo(pRight, padT + plotH);
  ctx.stroke();

  ctx.strokeStyle = 'rgba(56, 189, 248, 0.35)';
  ctx.beginPath();
  ctx.moveTo(lLeft, padT);
  ctx.lineTo(lLeft, padT + plotH);
  ctx.moveTo(lRight, padT);
  ctx.lineTo(lRight, padT + plotH);
  ctx.stroke();
  ctx.setLineDash([]);

  // Horizon line
  ctx.strokeStyle = 'rgba(125, 211, 252, 0.55)';
  ctx.lineWidth = 1.4;
  ctx.beginPath();
  ctx.moveTo(padL, horY);
  ctx.lineTo(padL + plotW, horY);
  ctx.stroke();

  // Lighthouse silhouette at compass 268°
  const lhX = toX(268);
  const lhTopY = toY(5.6);
  const lhBaseY = toY(-0.5);
  const lhH = Math.max(12, lhBaseY - lhTopY);
  const lhW = Math.max(4, lhH * 0.28);

  // Soft beam cone from lantern
  if (seaState.lhOn) {
    const beamGrad = ctx.createLinearGradient(lhX, lhTopY, lhX + (detailed ? 90 : 38), lhTopY - 8);
    beamGrad.addColorStop(0, 'rgba(253, 224, 71, 0.36)');
    beamGrad.addColorStop(1, 'rgba(253, 224, 71, 0)');
    ctx.fillStyle = beamGrad;
    ctx.beginPath();
    ctx.moveTo(lhX, lhTopY + 2);
    ctx.lineTo(lhX + (detailed ? 95 : 40), lhTopY - (detailed ? 16 : 8));
    ctx.lineTo(lhX + (detailed ? 95 : 40), lhTopY + (detailed ? 14 : 6));
    ctx.closePath();
    ctx.fill();
  }

  // Island + tower
  ctx.fillStyle = '#0f172a';
  ctx.beginPath();
  ctx.ellipse(lhX, lhBaseY, lhW * 2.2, Math.max(2.5, lhH * 0.18), 0, Math.PI, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = '#e2e8f0';
  ctx.beginPath();
  ctx.moveTo(lhX - lhW * 0.5, lhBaseY);
  ctx.lineTo(lhX - lhW * 0.32, lhTopY + 2);
  ctx.lineTo(lhX + lhW * 0.32, lhTopY + 2);
  ctx.lineTo(lhX + lhW * 0.5, lhBaseY);
  ctx.closePath();
  ctx.fill();
  ctx.fillStyle = seaState.lhOn ? '#fde047' : '#64748b';
  ctx.beginPath();
  ctx.arc(lhX, lhTopY + 2, detailed ? 3.2 : 2.2, 0, Math.PI * 2);
  ctx.fill();

  // Water anchor point (if anchored)
  const anchorPos = kind === 'sun' ? seaState.sunsetWaterPos : seaState.moonWaterPos;
  const isAnchored =
    kind === 'sun' ? seaState.sunPathMode === 'anchored' : seaState.moonPathMode === 'anchored';
  if (isAnchored) {
    const anchorCompass = seaState.cam + (clamp(anchorPos, 0, 1) - 0.5) * 22.0;
    const ax = toX(anchorCompass);
    ctx.strokeStyle = kind === 'sun' ? 'rgba(251, 146, 60, 0.7)' : 'rgba(147, 197, 253, 0.7)';
    ctx.lineWidth = 1.2;
    ctx.beginPath();
    ctx.moveTo(ax, horY - 7);
    ctx.lineTo(ax, horY + 7);
    ctx.stroke();
  }

  // Sample 24h trajectory
  const samples: { h: number; az: number; el: number; solarEl: number }[] = [];
  for (let i = 0; i <= 96; i++) {
    const hVal = (i / 96) * 24;
    const solRaw = solar(hVal, seaState.lat, seaState.doy);
    const pos =
      kind === 'sun'
        ? solarAdjusted(
            hVal,
            seaState.lat,
            seaState.doy,
            seaState.sunPathMode,
            seaState.sunsetWaterPos,
            seaState.cam,
          )
        : moonAdjusted(
            hVal,
            seaState.lat,
            seaState.doy,
            nowMs,
            seaState.scenicMoon,
            seaState.autoMode,
            seaState.moonPathMode,
            seaState.moonWaterPos,
            seaState.cam,
          );
    samples.push({
      h: hVal,
      az: formatAzCompass(pos.az),
      el: pos.el / D,
      solarEl: solRaw.el / D,
    });
  }

  // Draw path segments cleanly (skip wrap jumps)
  for (let i = 1; i < samples.length; i++) {
    const a = samples[i - 1];
    const b = samples[i];
    const dAz = Math.abs(wrapDeg(b.az - a.az));
    const relA = wrapDeg(a.az - camEff);
    const relB = wrapDeg(b.az - camEff);
    if (dAz > 40 || Math.abs(relB - relA) > 120) continue;

    const x1 = toX(a.az);
    const y1 = toY(a.el);
    const x2 = toX(b.az);
    const y2 = toY(b.el);
    const midEl = (a.el + b.el) * 0.5;
    const midSol = (a.solarEl + b.solarEl) * 0.5;

    ctx.beginPath();
    ctx.moveTo(x1, y1);
    ctx.lineTo(x2, y2);

    if (kind === 'sun') {
      if (midEl < 0) {
        ctx.setLineDash([3, 4]);
        ctx.strokeStyle = 'rgba(100, 116, 139, 0.42)';
        ctx.lineWidth = detailed ? 1.5 : 1.1;
      } else if (midEl < 12) {
        ctx.setLineDash([]);
        ctx.strokeStyle = '#fb923c';
        ctx.lineWidth = detailed ? 3.0 : 2.1;
      } else {
        ctx.setLineDash([]);
        ctx.strokeStyle = '#fde047';
        ctx.lineWidth = detailed ? 2.6 : 1.8;
      }
    } else {
      if (midEl < 0) {
        ctx.setLineDash([3, 4]);
        ctx.strokeStyle = 'rgba(100, 116, 139, 0.35)';
        ctx.lineWidth = detailed ? 1.5 : 1.1;
      } else if (midSol > 4) {
        ctx.setLineDash([3, 3]);
        ctx.strokeStyle = 'rgba(148, 163, 184, 0.45)';
        ctx.lineWidth = detailed ? 1.8 : 1.2;
      } else {
        ctx.setLineDash([]);
        ctx.strokeStyle = '#93c5fd';
        ctx.lineWidth = detailed ? 3.0 : 2.1;
      }
    }
    ctx.stroke();
  }
  ctx.setLineDash([]);

  // Time markers in detailed view
  if (detailed) {
    ctx.font = '600 10px ui-monospace, SFMono-Regular, monospace';
    ctx.textAlign = 'center';
    for (const hTick of [0, 6, 12, 18, 21]) {
      const idx = Math.round((hTick / 24) * 96);
      const pt = samples[idx];
      if (!pt) continue;
      const rel = wrapDeg(pt.az - camEff);
      if (Math.abs(rel) > spanAz * 0.47 || pt.el < minEl + 2 || pt.el > maxEl - 4) continue;
      const px = toX(pt.az);
      const py = toY(pt.el);
      ctx.fillStyle = pt.el >= 0 ? 'rgba(248, 250, 252, 0.85)' : 'rgba(148, 163, 184, 0.65)';
      ctx.beginPath();
      ctx.arc(px, py, 2.5, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillText(`${String(hTick).padStart(2, '0')}:00`, px, py - 7);
    }
  }

  // Current object position
  const curPos =
    kind === 'sun'
      ? solarAdjusted(
          simHours,
          seaState.lat,
          seaState.doy,
          seaState.sunPathMode,
          seaState.sunsetWaterPos,
          seaState.cam,
        )
      : moonAdjusted(
          simHours,
          seaState.lat,
          seaState.doy,
          nowMs,
          seaState.scenicMoon,
          seaState.autoMode,
          seaState.moonPathMode,
          seaState.moonWaterPos,
          seaState.cam,
        );
  const curAz = formatAzCompass(curPos.az);
  const curEl = curPos.el / D;
  const cx = toX(curAz);
  const cy = toY(curEl);

  const glow = ctx.createRadialGradient(cx, cy, 1, cx, cy, detailed ? 18 : 11);
  if (kind === 'sun') {
    glow.addColorStop(0, 'rgba(255, 240, 160, 0.95)');
    glow.addColorStop(0.45, 'rgba(251, 146, 60, 0.55)');
    glow.addColorStop(1, 'rgba(251, 146, 60, 0)');
  } else {
    glow.addColorStop(0, 'rgba(224, 242, 254, 0.95)');
    glow.addColorStop(0.5, 'rgba(96, 165, 250, 0.45)');
    glow.addColorStop(1, 'rgba(96, 165, 250, 0)');
  }
  ctx.fillStyle = glow;
  ctx.beginPath();
  ctx.arc(cx, cy, detailed ? 18 : 11, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = kind === 'sun' ? '#fef08a' : '#e0f2fe';
  ctx.strokeStyle = kind === 'sun' ? '#f97316' : '#38bdf8';
  ctx.lineWidth = 1.6;
  ctx.beginPath();
  ctx.arc(cx, cy, detailed ? 6.5 : 4.2, 0, Math.PI * 2);
  ctx.fill();
  ctx.stroke();

  if (detailed) {
    ctx.fillStyle = '#ffffff';
    ctx.font = '700 11px ui-sans-serif, system-ui, sans-serif';
    ctx.textAlign = cx > w * 0.72 ? 'right' : 'left';
    const lx = cx > w * 0.72 ? cx - 10 : cx + 10;
    ctx.fillText(
      `${kind === 'sun' ? 'Солнце' : 'Луна'} · ${Math.round(curAz)}° / ${curEl.toFixed(1)}°`,
      lx,
      clamp(cy + 4, padT + 14, padT + plotH - 8),
    );
  }

  ctx.restore();

  // Frame border + axis labels
  ctx.strokeStyle = 'rgba(255,255,255,0.16)';
  ctx.lineWidth = 1;
  ctx.strokeRect(padL, padT, plotW, plotH);

  if (detailed) {
    ctx.fillStyle = 'rgba(203, 213, 225, 0.85)';
    ctx.font = '600 10px ui-monospace, SFMono-Regular, monospace';
    ctx.textAlign = 'right';
    for (const elTick of [0, 15, 30, 45]) {
      ctx.fillText(`${elTick}°`, padL - 6, toY(elTick) + 3);
    }

    ctx.textAlign = 'center';
    for (const relDeg of [-90, -45, 0, 45, 90]) {
      const comp = (((camEff + relDeg) % 360) + 360) % 360;
      const x = toX(comp);
      if (x >= padL + 16 && x <= padL + plotW - 16) {
        ctx.fillText(`${Math.round(comp)}°`, x, padT + plotH + 14);
      }
    }
    ctx.fillStyle = '#fde047';
    ctx.fillText('Маяк 268°', clamp(lhX, padL + 36, padL + plotW - 36), padT + 14);
  }
}

function drawShipsTrajectory(
  canvas: HTMLCanvasElement,
  seaState: SeaState,
  liveSnap: LiveShipSnapshot | null,
  detailed: boolean,
) {
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  const w = canvas.width;
  const h = canvas.height;
  const camEff = liveSnap?.camEff ?? seaState.cam;
  const panoramaActive = seaState.scrollMode === 'panorama' || seaState.gyroMode !== 'off';

  ctx.clearRect(0, 0, w, h);

  const padL = detailed ? 48 : 10;
  const padR = detailed ? 20 : 10;
  const padT = detailed ? 22 : 10;
  const padB = detailed ? 32 : 12;
  const plotW = Math.max(20, w - padL - padR);
  const plotH = Math.max(20, h - padT - padB);

  const xMax = 240;
  const zMax = 720;
  const toX = (x: number) => padL + ((x + xMax) / (2 * xMax)) * plotW;
  const toY = (z: number) => padT + (1 - z / zMax) * plotH;

  // Deep radar ocean background
  const bg = ctx.createLinearGradient(0, padT, 0, padT + plotH);
  bg.addColorStop(0, '#040c18');
  bg.addColorStop(0.55, '#091b30');
  bg.addColorStop(1, '#0c2744');
  ctx.fillStyle = bg;
  ctx.fillRect(padL, padT, plotW, plotH);

  ctx.save();
  ctx.beginPath();
  ctx.rect(padL, padT, plotW, plotH);
  ctx.clip();

  // Horizontal distance rings (100m, 290m romantic horizon, 460m fade start, 680m vanish)
  const rings: [number, string, string][] = [
    [100, 'rgba(148, 163, 184, 0.16)', '100 м'],
    [290, 'rgba(251, 113, 133, 0.35)', '290 м · ½ маяка'],
    [460, 'rgba(167, 139, 250, 0.25)', '460 м · растворение'],
    [680, 'rgba(56, 189, 248, 0.35)', '680 м · горизонт'],
  ];
  for (const [zr, color, label] of rings) {
    const yy = toY(zr);
    ctx.strokeStyle = color;
    ctx.lineWidth = zr === 290 ? 1.3 : 1;
    ctx.setLineDash(zr === 290 ? [5, 4] : [3, 4]);
    ctx.beginPath();
    ctx.moveTo(padL, yy);
    ctx.lineTo(padL + plotW, yy);
    ctx.stroke();
    if (detailed) {
      ctx.fillStyle = color.replace(/0\.[0-9]+/, '0.9');
      ctx.font = '600 9px ui-monospace, SFMono-Regular, monospace';
      ctx.textAlign = 'left';
      ctx.fillText(label, padL + 6, yy - 4);
    }
  }
  ctx.setLineDash([]);

  // Camera FOV cones from (0, 0)
  const cx0 = toX(0);
  const cz0 = toY(0);
  // 16:9 cone (±50°)
  const dx16 = Math.tan(50 * D) * zMax;
  ctx.fillStyle = 'rgba(56, 189, 248, 0.06)';
  ctx.beginPath();
  ctx.moveTo(cx0, cz0);
  ctx.lineTo(toX(-dx16), toY(zMax));
  ctx.lineTo(toX(dx16), toY(zMax));
  ctx.closePath();
  ctx.fill();

  // 9:16 portrait cone (±33.7°)
  const dx9 = Math.tan(33.7 * D) * zMax;
  ctx.fillStyle = 'rgba(251, 191, 36, 0.09)';
  ctx.beginPath();
  ctx.moveTo(cx0, cz0);
  ctx.lineTo(toX(-dx9), toY(zMax));
  ctx.lineTo(toX(dx9), toY(zMax));
  ctx.closePath();
  ctx.fill();

  ctx.strokeStyle = 'rgba(251, 191, 36, 0.35)';
  ctx.setLineDash([4, 3]);
  ctx.beginPath();
  ctx.moveTo(cx0, cz0);
  ctx.lineTo(toX(-dx9), toY(zMax));
  ctx.moveTo(cx0, cz0);
  ctx.lineTo(toX(dx9), toY(zMax));
  ctx.stroke();
  ctx.setLineDash([]);

  // Lighthouse ray & island marker (~225 m along compass 268° relative to camEff)
  const lhRelDeg = wrapDeg(268 - camEff);
  if (Math.abs(lhRelDeg) < 72) {
    const lhTan = Math.tan(lhRelDeg * D);
    const lhZ = 225;
    const lhX = lhTan * lhZ;
    const lxPx = toX(lhX);
    const lyPx = toY(lhZ);

    // Occlusion wedge behind lighthouse
    ctx.fillStyle = 'rgba(253, 224, 71, 0.08)';
    ctx.beginPath();
    ctx.moveTo(lxPx - 5, lyPx);
    ctx.lineTo(lxPx + 5, lyPx);
    ctx.lineTo(toX(lhTan * zMax + 26), toY(zMax));
    ctx.lineTo(toX(lhTan * zMax - 26), toY(zMax));
    ctx.closePath();
    ctx.fill();

    // Ray from camera to lighthouse
    ctx.strokeStyle = 'rgba(253, 224, 71, 0.45)';
    ctx.setLineDash([3, 3]);
    ctx.beginPath();
    ctx.moveTo(cx0, cz0);
    ctx.lineTo(lxPx, lyPx);
    ctx.stroke();
    ctx.setLineDash([]);

    // Island icon
    ctx.fillStyle = '#fde047';
    ctx.strokeStyle = '#0f172a';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.arc(lxPx, lyPx, detailed ? 6.5 : 4.2, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
    if (detailed) {
      ctx.fillStyle = '#fef08a';
      ctx.font = '700 10px ui-sans-serif, system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('Маяк 268°', lxPx, lyPx - 10);
    }
  }

  // Draw all 7 actual simulated routes (0..6)
  for (let m = 0; m < 7; m++) {
    const pts = simulateShipRoute(m, seaState.wind, seaState.fastShip);
    if (pts.length < 2) continue;
    const isActiveMode = liveSnap?.active && liveSnap.mode === m;
    ctx.strokeStyle = MODE_COLORS[m];
    ctx.globalAlpha = isActiveMode ? 1 : 0.72;
    ctx.lineWidth = isActiveMode ? (detailed ? 3.2 : 2.2) : (detailed ? 2.0 : 1.4);
    ctx.beginPath();
    for (let i = 0; i < pts.length; i++) {
      const px = toX(pts[i].x);
      const py = toY(pts[i].z);
      if (i === 0) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    }
    ctx.stroke();

    // Arrowhead near 75% along route
    const arrowIdx = Math.min(pts.length - 2, Math.max(1, Math.floor(pts.length * 0.72)));
    const pA = pts[arrowIdx];
    const pB = pts[arrowIdx + 1];
    const ang = Math.atan2(toY(pB.z) - toY(pA.z), toX(pB.x) - toX(pA.x));
    const ax = toX(pB.x);
    const ay = toY(pB.z);
    const aLen = detailed ? 7 : 4.5;
    ctx.beginPath();
    ctx.moveTo(ax, ay);
    ctx.lineTo(ax - Math.cos(ang - 0.5) * aLen, ay - Math.sin(ang - 0.5) * aLen);
    ctx.moveTo(ax, ay);
    ctx.lineTo(ax - Math.cos(ang + 0.5) * aLen, ay - Math.sin(ang + 0.5) * aLen);
    ctx.stroke();

    // Start dot
    ctx.fillStyle = MODE_COLORS[m];
    ctx.beginPath();
    ctx.arc(toX(pts[0].x), toY(pts[0].z), detailed ? 3 : 2, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.globalAlpha = 1;

  // Live active ship position + heading
  if (liveSnap?.active) {
    const sx = toX(liveSnap.x);
    const sy = toY(liveSnap.z);
    // Pulsing halo
    const pulse = 0.5 + 0.5 * Math.sin(Date.now() * 0.006);
    ctx.strokeStyle = 'rgba(255, 255, 255, 0.85)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.arc(sx, sy, (detailed ? 9 : 6) + pulse * 4, 0, Math.PI * 2);
    ctx.stroke();

    // Heading triangle
    const screenAng = Math.atan2(Math.sin(liveSnap.psi), -Math.cos(liveSnap.psi));
    ctx.save();
    ctx.translate(sx, sy);
    ctx.rotate(screenAng);
    ctx.fillStyle = '#ffffff';
    ctx.beginPath();
    const r = detailed ? 6.5 : 4.5;
    ctx.moveTo(0, -r);
    ctx.lineTo(r * 0.65, r * 0.75);
    ctx.lineTo(-r * 0.65, r * 0.75);
    ctx.closePath();
    ctx.fill();
    ctx.restore();

    if (detailed) {
      const shipName = SHIP_CATALOG.find((c) => c.id === liveSnap.shipId)?.title ?? 'Корабль';
      ctx.fillStyle = '#ffffff';
      ctx.font = '700 10px ui-sans-serif, system-ui, sans-serif';
      ctx.textAlign = sx > w * 0.65 ? 'right' : 'left';
      const tx = sx > w * 0.65 ? sx - 12 : sx + 12;
      ctx.fillText(
        `${shipName} · x=${Math.round(liveSnap.x)}м z=${Math.round(liveSnap.z)}м`,
        tx,
        clamp(sy + 4, padT + 14, padT + plotH - 6),
      );
    }
  }

  // Camera origin marker
  ctx.fillStyle = '#38bdf8';
  ctx.beginPath();
  ctx.arc(cx0, cz0 - 3, detailed ? 4.5 : 3, 0, Math.PI * 2);
  ctx.fill();

  ctx.restore();

  ctx.strokeStyle = 'rgba(255,255,255,0.16)';
  ctx.lineWidth = 1;
  ctx.strokeRect(padL, padT, plotW, plotH);

  if (detailed) {
    ctx.fillStyle = 'rgba(203, 213, 225, 0.85)';
    ctx.font = '600 10px ui-monospace, SFMono-Regular, monospace';
    ctx.textAlign = 'right';
    for (const zTick of [0, 290, 460, 680]) {
      ctx.fillText(`${zTick}м`, padL - 5, toY(zTick) + 3);
    }
    ctx.textAlign = 'center';
    for (const xTick of [-200, -100, 0, 100, 200]) {
      ctx.fillText(`${xTick}м`, toX(xTick), padT + plotH + 14);
    }
    ctx.fillStyle = 'rgba(148, 163, 184, 0.85)';
    ctx.textAlign = 'right';
    ctx.fillText(panoramaActive ? 'Панорама (круг)' : '1 экран', padL + plotW, padT - 6);
  }
}

function LiveTrajectoryCanvas({
  topic,
  seaState,
  simHours,
  liveShipRef,
  detailed,
  className,
  width,
  height,
}: {
  topic: TrajectoryTopic;
  seaState: SeaState;
  simHours: number;
  liveShipRef?: React.MutableRefObject<LiveShipSnapshot | null>;
  detailed: boolean;
  className?: string;
  width: number;
  height: number;
}) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const stateRef = useRef({ topic, seaState, simHours, detailed });
  stateRef.current = { topic, seaState, simHours, detailed };

  useEffect(() => {
    let rafId = 0;
    let lastDraw = 0;
    const tick = (now: number) => {
      rafId = window.requestAnimationFrame(tick);
      if (now - lastDraw < 140) return;
      lastDraw = now;
      const cv = canvasRef.current;
      if (!cv) return;
      const cur = stateRef.current;
      const snap = liveShipRef?.current ?? null;
      if (cur.topic === 'ships') {
        drawShipsTrajectory(cv, cur.seaState, snap, cur.detailed);
      } else {
        drawSkyTrajectory(cv, cur.topic, cur.seaState, cur.simHours, snap, cur.detailed);
      }
    };
    // Immediate first paint
    const cv = canvasRef.current;
    if (cv) {
      const snap = liveShipRef?.current ?? null;
      if (topic === 'ships') drawShipsTrajectory(cv, seaState, snap, detailed);
      else drawSkyTrajectory(cv, topic, seaState, simHours, snap, detailed);
    }
    rafId = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(rafId);
  }, [topic, seaState, simHours, detailed, liveShipRef]);

  return (
    <canvas
      ref={canvasRef}
      width={width}
      height={height}
      className={className}
    />
  );
}

export function HiddenTrajectoriesTab({
  seaState,
  simHours,
  liveShipRef,
}: HiddenTrajectoriesTabProps) {
  const [expanded, setExpanded] = useState<TrajectoryTopic | null>(null);
  const [liveHudTick, setLiveHudTick] = useState(0);

  useEffect(() => {
    const id = window.setInterval(() => setLiveHudTick((t) => t + 1), 450);
    return () => window.clearInterval(id);
  }, []);

  void liveHudTick;
  const snap = liveShipRef?.current ?? null;
  const camEff = snap?.camEff ?? seaState.cam;

  const sunNow = solarAdjusted(
    simHours,
    seaState.lat,
    seaState.doy,
    seaState.sunPathMode,
    seaState.sunsetWaterPos,
    seaState.cam,
  );
  const sunTimesToday = sunTimes(seaState.lat, seaState.doy);
  const moonNow = moonAdjusted(
    simHours,
    seaState.lat,
    seaState.doy,
    Date.now(),
    seaState.scenicMoon,
    seaState.autoMode,
    seaState.moonPathMode,
    seaState.moonWaterPos,
    seaState.cam,
  );

  const cards: {
    id: TrajectoryTopic;
    title: string;
    subtitle: string;
    caption: string;
    icon: typeof Sun;
    accent: string;
  }[] = [
    {
      id: 'sun',
      title: 'Траектория солнца',
      subtitle: `${seaState.sunPathMode === 'anchored' ? 'Портретный фокус' : 'Реальный путь'} · ${Math.round(formatAzCompass(sunNow.az))}° / ${(sunNow.el / D).toFixed(1)}°`,
      caption: `Показывает суточную дугу солнца, точку заката относительно маяка (268°), рамки 9:16 и 16:9 и текущее солнце в ${formatHours(simHours)}. Восход ~${formatHours(sunTimesToday.up)}, закат ~${formatHours(sunTimesToday.dn)}.`,
      icon: Sun,
      accent: 'text-amber-300',
    },
    {
      id: 'moon',
      title: 'Траектория луны',
      subtitle: `${seaState.scenicMoon && !seaState.autoMode ? 'Художественная' : 'Астрономическая'} · ${Math.round(formatAzCompass(moonNow.az))}° / ${(moonNow.el / D).toFixed(1)}°`,
      caption: `Живой путь луны за сутки (${seaState.moonPathMode === 'anchored' ? 'привязка к точке над водой' : 'естественный ход'}), фаза ${Math.round(moonNow.phase * 100)}% и положение относительно луча маяка.`,
      icon: Moon,
      accent: 'text-sky-300',
    },
    {
      id: 'ships',
      title: 'Маршруты кораблей (0–6)',
      subtitle: snap?.active
        ? `В море: маршрут ${snap.mode} · ${Math.round(snap.z)} м${snap.behindLighthouse ? ' (за маяком)' : ''}`
        : 'Схема 7 маршрутов относительно маяка',
      caption: `Карта сверху: маршруты 0–2 на ближнем и среднем плане, 3 и 4 — уход/выход из точки на горизонте (до 700 м), а 5 и 6 — дальний проход (½ маяка) за островом с уходом вдаль.`,
      icon: Ship,
      accent: 'text-emerald-300',
    },
  ];

  const expandedCard = cards.find((c) => c.id === expanded) ?? null;

  return (
    <div className="space-y-3">
      <div className="rounded-2xl border border-amber-300/25 bg-amber-400/10 px-3.5 py-2.5 text-xs text-amber-100">
        <div className="flex items-center gap-2 font-bold">
          <Eye className="h-4 w-4 text-amber-300 shrink-0" />
          <span>Скрытый радар траекторий (живое превью)</span>
        </div>
        <p className="mt-1 text-[11px] leading-snug text-amber-100/80">
          Все 3 схемы строятся в реальном времени по текущим настройкам камеры ({Math.round(camEff)}°),
          погоды, координат и положения объектов. Нажмите на любое превью для большого просмотра.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
        {cards.map((card) => {
          const Icon = card.icon;
          return (
            <button
              key={card.id}
              type="button"
              onClick={() => setExpanded(card.id)}
              className="group flex flex-col overflow-hidden rounded-2xl border border-sky-200/25 bg-[#0b1b32]/95 text-left shadow-md transition hover:border-amber-300/60 hover:bg-[#102442]"
            >
              <div className="relative w-full bg-[#040c18]">
                <LiveTrajectoryCanvas
                  topic={card.id}
                  seaState={seaState}
                  simHours={simHours}
                  liveShipRef={liveShipRef}
                  detailed={false}
                  width={360}
                  height={220}
                  className="block h-36 w-full object-cover"
                />
                <span className="absolute top-2 right-2 inline-flex items-center gap-1 rounded-lg bg-[#050e1b]/80 px-2 py-1 text-[10px] font-bold text-slate-100 backdrop-blur-sm transition group-hover:bg-amber-400 group-hover:text-slate-950">
                  <Maximize2 className="h-3 w-3" />
                  Увеличить
                </span>
              </div>
              <div className="space-y-1 p-3">
                <div className="flex items-center gap-1.5">
                  <Icon className={`h-4 w-4 shrink-0 ${card.accent}`} />
                  <span className="text-xs font-extrabold text-white">{card.title}</span>
                </div>
                <p className="font-mono-tabular text-[10px] font-semibold text-sky-200/90">
                  {card.subtitle}
                </p>
                <p className="text-[11px] leading-snug text-slate-300/90">{card.caption}</p>
              </div>
            </button>
          );
        })}
      </div>

      {expanded && expandedCard && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-md"
          onClick={() => setExpanded(null)}
        >
          <div
            className="flex max-h-[92dvh] w-full max-w-4xl flex-col overflow-hidden rounded-3xl border border-white/25 bg-[#071323] shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-3 border-b border-white/15 bg-[#0a192e] px-5 py-3.5">
              <div className="min-w-0">
                <h3 className="truncate text-sm font-extrabold text-white">{expandedCard.title}</h3>
                <p className="font-mono-tabular truncate text-xs text-sky-200/90">
                  {expandedCard.subtitle} · Камера {Math.round(camEff)}°
                </p>
              </div>
              <button
                type="button"
                onClick={() => setExpanded(null)}
                aria-label="Закрыть схему"
                className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-white/20 bg-white/10 text-white hover:bg-white/20"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="ocean-scroll flex-1 overflow-y-auto p-4 space-y-3">
              <LiveTrajectoryCanvas
                topic={expanded}
                seaState={seaState}
                simHours={simHours}
                liveShipRef={liveShipRef}
                detailed
                width={960}
                height={540}
                className="block h-auto w-full rounded-2xl border border-white/15 bg-[#040c18]"
              />

              <p className="text-xs leading-relaxed text-slate-200">{expandedCard.caption}</p>

              {expanded === 'ships' ? (
                <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-4">
                  {MODE_SHORT_LABELS.map((lbl, idx) => (
                    <div
                      key={lbl}
                      className={`flex items-center gap-2 rounded-xl border px-2.5 py-1.5 text-[11px] ${
                        snap?.active && snap.mode === idx
                          ? 'border-white/50 bg-white/15 font-bold text-white'
                          : 'border-white/10 bg-white/[0.04] text-slate-300'
                      }`}
                    >
                      <span
                        className="h-2.5 w-2.5 shrink-0 rounded-full"
                        style={{ backgroundColor: MODE_COLORS[idx] }}
                      />
                      <span className="truncate">{lbl}</span>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="flex flex-wrap gap-3 text-[11px] text-slate-300">
                  <span className="inline-flex items-center gap-1.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-amber-400/70" />
                    Рамка 9:16 (±34°)
                  </span>
                  <span className="inline-flex items-center gap-1.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-sky-400/70" />
                    Рамка 16:9 (±50°)
                  </span>
                  <span className="inline-flex items-center gap-1.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-yellow-300" />
                    Маяк (268°)
                  </span>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
