import { useId } from 'react';
import type { LighthouseStyle } from '../simulation/types';

interface LighthousePreviewThumbProps {
  style: LighthouseStyle;
  className?: string;
}

export function LighthousePreviewThumb({ style, className = '' }: LighthousePreviewThumbProps) {
  const uid = useId().replace(/[^a-zA-Z0-9]/g, '');
  const skyGradId = `lh-sky-${uid}`;
  const seaGradId = `lh-sea-${uid}`;
  const beamGradId = `lh-beam-${uid}`;

  const cx = style === 'cottage' ? 67 : 80;
  const horizonY = 66;
  const baseY = horizonY - 4;
  const topY = 27;
  const lanternY = 23;
  const baseHalfW = 7.6;
  const topHalfW = 4.8;

  const label =
    style === 'cottage'
      ? 'Маяк с домиком'
      : style === 'striped'
        ? 'Полосатый маяк'
        : 'Каменный маяк';

  return (
    <svg viewBox="0 0 160 92" className={className} role="img" aria-label={label}>
      <defs>
        <linearGradient id={skyGradId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#173558" />
          <stop offset="70%" stopColor="#3e6184" />
          <stop offset="100%" stopColor="#0a223b" />
        </linearGradient>
        <linearGradient id={seaGradId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#0e2c47" />
          <stop offset="100%" stopColor="#071625" />
        </linearGradient>
        <linearGradient id={beamGradId} x1="0" y1="0" x2="1" y2="0">
          <stop offset="0%" stopColor="#ffe299" stopOpacity="0.16" />
          <stop offset="100%" stopColor="#ffe299" stopOpacity="0.78" />
        </linearGradient>
      </defs>

      <rect x="0" y="0" width="160" height={horizonY} fill={`url(#${skyGradId})`} />
      <rect x="0" y={horizonY} width="160" height={92 - horizonY} fill={`url(#${seaGradId})`} />

      {/* Lighthouse beam sweeping left */}
      <polygon
        points={`${cx},${lanternY} 0,${lanternY - 12} 0,${lanternY + 12}`}
        fill={`url(#${beamGradId})`}
      />

      {/* Craggy boulder island */}
      <polygon
        points={`22,${horizonY + 3} 45,${horizonY - 5} 77,${horizonY - 8} 115,${horizonY - 4} 140,${horizonY + 3}`}
        fill="#282421"
      />
      <line
        x1="20"
        y1={horizonY + 3}
        x2="142"
        y2={horizonY + 3}
        stroke="#7eb4d8"
        strokeOpacity="0.35"
        strokeWidth="1.1"
      />

      {/* Tower */}
      <polygon
        points={`${cx - baseHalfW},${baseY} ${cx - topHalfW},${topY} ${cx + topHalfW},${topY} ${cx + baseHalfW},${baseY}`}
        fill={style === 'stone' ? '#7d786f' : '#ece8df'}
      />

      {style === 'cottage' && (
        <>
          <rect x={cx - baseHalfW * 0.96} y={baseY - 7} width={baseHalfW * 1.92} height={7} fill="#625e58" />
          {/* Keeper's cottage attached on right */}
          <rect x={cx + baseHalfW * 0.56} y={horizonY - 19} width={37} height={baseY - (horizonY - 19)} fill="#e7e2d8" />
          <rect x={cx + baseHalfW * 0.56} y={baseY - 4.5} width={37} height={4.5} fill="#4a4642" />
          {/* Slate gable roof + right-slope chimney */}
          <polygon
            points={`${cx + baseHalfW * 0.56 - 3},${horizonY - 19} ${cx + baseHalfW * 0.56 + 18.5},${horizonY - 29} ${cx + baseHalfW * 0.56 + 40},${horizonY - 19}`}
            fill="#1f242c"
          />
          <rect x={cx + baseHalfW * 0.56 + 26} y={horizonY - 32} width={4.8} height={9} fill="#3e3834" />
          {/* Two glowing windows */}
          <rect x={cx + baseHalfW * 0.56 + 6} y={horizonY - 14} width={5.6} height={5} fill="#ffca68" />
          <rect x={cx + baseHalfW * 0.56 + 24} y={horizonY - 14} width={5.6} height={5} fill="#ffca68" />
        </>
      )}

      {style === 'striped' && (
        <rect x={cx - baseHalfW * 0.84} y={(baseY + topY) * 0.48} width={baseHalfW * 1.68} height={8} fill="#c22620" />
      )}

      {/* Gallery, lantern and conical cupola */}
      <rect x={cx - topHalfW * 1.6} y={topY - 2.2} width={topHalfW * 3.2} height={2.8} fill="#151920" />
      <rect x={cx - topHalfW * 0.84} y={lanternY - 3.2} width={topHalfW * 1.68} height={7.2} fill="#ffdc7a" />
      <polygon
        points={`${cx - topHalfW * 1.3},${lanternY - 3.2} ${cx},${lanternY - 12.5} ${cx + topHalfW * 1.3},${lanternY - 3.2}`}
        fill={style === 'striped' ? '#8c1916' : '#1c2027'}
      />
      {style === 'cottage' && (
        <line x1={cx} y1={lanternY - 12.5} x2={cx} y2={lanternY - 17} stroke="#1c2027" strokeWidth="1.2" />
      )}
    </svg>
  );
}
