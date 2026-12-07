import { useId } from 'react';
import type { LighthouseStyle } from '../simulation/types';

interface LighthousePreviewThumbProps {
  style: LighthouseStyle;
  className?: string;
}

const STYLE_LABELS: Record<LighthouseStyle, string> = {
  cottage: 'Маяк с домиком',
  striped: 'Полосатый маяк',
  stone: 'Каменный маяк',
  portland_head: 'Маяк Портленд-Хед (США)',
  eddystone: 'Маяк Эддистоун (Великобритания)',
  petit_minou: 'Маяк Пети-Мину (Франция)',
  fanad_head: 'Маяк Фанади-Хед (Ирландия)',
  dragonfire: 'Маяк Цитадель Драконьего Огня',
  st_clement: 'Маяк Часовня Святого Климента',
};

export function LighthousePreviewThumb({ style, className = '' }: LighthousePreviewThumbProps) {
  const uid = useId().replace(/[^a-zA-Z0-9]/g, '');
  const skyGradId = `lh-sky-${uid}`;
  const seaGradId = `lh-sea-${uid}`;
  const beamGradId = `lh-beam-${uid}`;

  const cx =
    style === 'cottage'
      ? 67
      : style === 'portland_head'
        ? 102
        : style === 'fanad_head'
          ? 64
          : style === 'st_clement'
            ? 60
            : 80;
  const horizonY = 66;
  const baseY = horizonY - 4;
  const topY = style === 'st_clement' ? 31 : 27;
  const lanternY = topY - 4;
  const baseHalfW = style === 'eddystone' ? 9.2 : style === 'dragonfire' ? 8.8 : 7.6;
  const topHalfW = style === 'eddystone' ? 4.4 : style === 'dragonfire' ? 6.0 : 4.8;

  const isDragon = style === 'dragonfire';
  const isClement = style === 'st_clement';
  const beamColor = isDragon ? '#48b8ff' : '#ffe299';

  return (
    <svg viewBox="0 0 160 92" className={className} role="img" aria-label={STYLE_LABELS[style]}>
      <defs>
        <linearGradient id={skyGradId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={isDragon ? '#12182b' : '#173558'} />
          <stop offset="70%" stopColor={isDragon ? '#2e354d' : '#3e6184'} />
          <stop offset="100%" stopColor="#0a223b" />
        </linearGradient>
        <linearGradient id={seaGradId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#0e2c47" />
          <stop offset="100%" stopColor="#071625" />
        </linearGradient>
        <linearGradient id={beamGradId} x1="0" y1="0" x2="1" y2="0">
          <stop offset="0%" stopColor={beamColor} stopOpacity="0.14" />
          <stop offset="100%" stopColor={beamColor} stopOpacity="0.78" />
        </linearGradient>
      </defs>

      <rect x="0" y="0" width="160" height={horizonY} fill={`url(#${skyGradId})`} />
      <rect x="0" y={horizonY} width="160" height={92 - horizonY} fill={`url(#${seaGradId})`} />

      {/* Lighthouse beam or flame aura */}
      {isDragon ? (
        <circle cx={cx} cy={lanternY} r="18" fill="#38bdf8" fillOpacity="0.28" />
      ) : (
        <polygon
          points={`${cx},${lanternY} 0,${lanternY - 12} 0,${lanternY + 12}`}
          fill={`url(#${beamGradId})`}
        />
      )}

      {/* Organic rocky island */}
      <polygon
        points={`18,${horizonY + 3} 42,${horizonY - 5} 78,${horizonY - 8} 118,${horizonY - 4} 144,${horizonY + 3}`}
        fill={isDragon ? '#191a22' : '#282421'}
      />
      {(style === 'portland_head' || style === 'fanad_head' || style === 'st_clement') && (
        <polygon
          points={`34,${horizonY - 3} 78,${horizonY - 8} 122,${horizonY - 3}`}
          fill="#2f4a24"
          fillOpacity="0.7"
        />
      )}
      <line
        x1="16"
        y1={horizonY + 3}
        x2="146"
        y2={horizonY + 3}
        stroke="#7eb4d8"
        strokeOpacity="0.35"
        strokeWidth="1.1"
      />

      {/* Petit Minou arched stone viaduct on right */}
      {style === 'petit_minou' && (
        <>
          <polygon
            points={`${cx + 4},${baseY - 14} 138,${baseY - 4} 138,${baseY + 2} ${cx + 4},${baseY + 2}`}
            fill="#5f5b55"
          />
          <circle cx="107" cy={baseY - 2} r="6.5" fill="#173558" />
        </>
      )}

      {/* Main tower */}
      {style === 'eddystone' ? (
        <>
          <rect x={cx - 10.5} y={baseY - 5} width="21" height="5" fill="#4f4c48" />
          <path
            d={`M${cx - baseHalfW},${baseY - 5} Q${cx - 5.2},${(baseY + topY) * 0.52} ${cx - topHalfW},${topY} L${cx + topHalfW},${topY} Q${cx + 5.2},${(baseY + topY) * 0.52} ${cx + baseHalfW},${baseY - 5} Z`}
            fill="#ece8df"
          />
          <rect x={cx - 6.6} y={topY + 6} width="13.2" height="5.5" fill="#c22620" />
          <rect x={cx - 7.3} y={topY + 17} width="14.6" height="5.5" fill="#c22620" />
        </>
      ) : (
        <polygon
          points={`${cx - baseHalfW},${baseY} ${cx - topHalfW},${topY} ${cx + topHalfW},${topY} ${cx + baseHalfW},${baseY}`}
          fill={
            style === 'stone' || style === 'petit_minou' || style === 'st_clement'
              ? '#787268'
              : style === 'dragonfire'
                ? '#1f232c'
                : '#ece8df'
          }
        />
      )}

      {/* Style-specific foreground architecture */}
      {style === 'cottage' && (
        <>
          <rect x={cx - baseHalfW * 0.96} y={baseY - 7} width={baseHalfW * 1.92} height={7} fill="#625e58" />
          <rect x={cx + baseHalfW * 0.56} y={horizonY - 19} width={37} height={baseY - (horizonY - 19)} fill="#e7e2D8" />
          <rect x={cx + baseHalfW * 0.56} y={baseY - 4.5} width={37} height={4.5} fill="#4a4642" />
          <polygon
            points={`${cx + baseHalfW * 0.56 - 3},${horizonY - 19} ${cx + baseHalfW * 0.56 + 18.5},${horizonY - 29} ${cx + baseHalfW * 0.56 + 40},${horizonY - 19}`}
            fill="#1f242c"
          />
          <rect x={cx + baseHalfW * 0.56 + 26} y={horizonY - 32} width={4.8} height={9} fill="#3e3834" />
          <rect x={cx + baseHalfW * 0.56 + 6} y={horizonY - 14} width={5.6} height={5} fill="#ffca68" />
          <rect x={cx + baseHalfW * 0.56 + 24} y={horizonY - 14} width={5.6} height={5} fill="#ffca68" />
        </>
      )}

      {style === 'portland_head' && (
        <>
          {/* Stone foundation + left veranda wing + pitched red roof + 2 compact chimneys + right gable */}
          <rect x="41" y={baseY - 3.5} width="49" height="3.5" fill="#524f4c" />
          <rect x="42" y={baseY - 12} width="32" height="8.5" fill="#eceae2" />
          <rect x="43" y={baseY - 10.5} width="26" height="6.5" fill="#23372d" />
          <polygon points={`41,${baseY - 12} 79,${baseY - 26} 79,${baseY - 12}`} fill="#9f2b22" />
          <rect x="55" y={baseY - 23} width="2.2" height="5" fill="#6f251e" />
          <rect x="70" y={baseY - 27} width="2.2" height="4" fill="#6f251e" />
          <rect x="52" y={baseY - 20} width="12" height="6" fill="#eceae2" />
          <polygon points={`51,${baseY - 20} 58,${baseY - 25} 65,${baseY - 20}`} fill="#8f241c" />
          <polygon points={`73,${baseY - 18} 81,${baseY - 27} 89,${baseY - 18} 89,${baseY} 73,${baseY}`} fill="#dcd9d0" />
          <rect x="76" y={baseY - 14} width="3" height="4" fill="#ffca68" />
          <rect x="82" y={baseY - 14} width="3" height="4" fill="#ffca68" />
        </>
      )}

      {style === 'fanad_head' && (
        <>
          <rect x={cx + 12} y={baseY - 12} width="34" height="12" fill="#e4e2da" />
          <polygon points={`${cx + 10},${baseY - 12} ${cx + 48},${baseY - 12} ${cx + 45},${baseY - 20} ${cx + 12},${baseY - 20}`} fill="#262c34" />
          <rect x={cx + 22} y={baseY - 24} width="3" height="5" fill="#eceae2" />
          <rect x={cx + 37} y={baseY - 23} width="3" height="5" fill="#eceae2" />
          <polygon points={`${cx + 4},${baseY - 12} ${cx + 12},${baseY - 20} ${cx + 20},${baseY - 12} ${cx + 20},${baseY} ${cx + 4},${baseY}`} fill="#efede6" />
          <rect x={cx + 10} y={baseY - 10} width="3.5" height="4.5" fill="#ffca68" />
          <rect x={cx + 27} y={baseY - 9} width="3.5" height="4.5" fill="#ffca68" />
          {/* Curved stone retaining wall */}
          <path d={`M42,${baseY - 4} Q78,${baseY - 1} 118,${baseY + 2} L118,${baseY + 5} L42,${baseY + 4} Z`} fill="#6f6a61" />
        </>
      )}

      {style === 'dragonfire' && (
        <>
          <rect x={cx - 7.5} y={topY + 11} width="15" height="2.8" fill="#a85a24" />
          <rect x={cx - 8.2} y={topY + 22} width="16.4" height="2.8" fill="#a85a24" />
        </>
      )}

      {style === 'st_clement' && (
        <>
          <polygon points={`${cx + 5},${baseY - 11} ${cx + 32},${baseY - 24} ${cx + 32},${baseY - 11}`} fill="#22252b" />
          <polygon points={`${cx + 22},${baseY - 16} ${cx + 33},${baseY - 27} ${cx + 44},${baseY - 16} ${cx + 44},${baseY} ${cx + 22},${baseY}`} fill="#6e685f" />
          <rect x={cx + 27} y={baseY - 10} width="2.4" height="6" fill="#ffbf50" />
          <rect x={cx + 31.8} y={baseY - 12} width="2.6" height="8" fill="#ffbf50" />
          <rect x={cx + 36.8} y={baseY - 10} width="2.4" height="6" fill="#ffbf50" />
          <line x1={cx + 33} y1={baseY - 27} x2={cx + 33} y2={baseY - 32} stroke="#282420" strokeWidth="1.3" />
          <line x1={cx + 31} y1={baseY - 30} x2={cx + 35} y2={baseY - 30} stroke="#282420" strokeWidth="1.1" />
        </>
      )}

      {style === 'striped' && (
        <rect x={cx - baseHalfW * 0.84} y={(baseY + topY) * 0.48} width={baseHalfW * 1.68} height={8} fill="#c22620" />
      )}

      {/* Crown / lantern / cupola per style */}
      {isDragon ? (
        <>
          <rect x={cx - topHalfW * 1.15} y={topY - 3} width={topHalfW * 2.3} height="3" fill="#171920" />
          <polygon points={`${cx - 4.5},${topY - 3} ${cx},${topY - 15} ${cx + 4.5},${topY - 3}`} fill="#38bdf8" />
        </>
      ) : isClement ? (
        <>
          <rect x={cx - topHalfW * 1.25} y={topY - 3} width={topHalfW * 2.5} height="3" fill="#6b655c" />
          <rect x={cx - 4.5} y={topY - 10} width="1.4" height="7" fill="#3a2a1e" />
          <rect x={cx + 3.1} y={topY - 10} width="1.4" height="7" fill="#3a2a1e" />
          <rect x={cx - 1.8} y={topY - 8.5} width="3.6" height="4" fill="#ffda75" />
          <polygon points={`${cx - 6.8},${topY - 10} ${cx},${topY - 21} ${cx + 6.8},${topY - 10}`} fill="#4a392a" />
          <line x1={cx} y1={topY - 21} x2={cx} y2={topY - 25} stroke="#1a1c20" strokeWidth="1.1" />
        </>
      ) : (
        <>
          <rect x={cx - topHalfW * 1.6} y={topY - 2.2} width={topHalfW * 3.2} height={2.8} fill={style === 'eddystone' ? '#8c1916' : '#151920'} />
          <rect x={cx - topHalfW * 0.84} y={lanternY - 3.2} width={topHalfW * 1.68} height={7.2} fill="#ffdc7a" />
          <polygon
            points={`${cx - topHalfW * 1.3},${lanternY - 3.2} ${cx},${lanternY - 12.5} ${cx + topHalfW * 1.3},${lanternY - 3.2}`}
            fill={style === 'striped' || style === 'eddystone' ? '#8c1916' : '#1c2027'}
          />
          {(style === 'cottage' || style === 'portland_head' || style === 'fanad_head') && (
            <line x1={cx} y1={lanternY - 12.5} x2={cx} y2={lanternY - 17} stroke="#1c2027" strokeWidth="1.2" />
          )}
        </>
      )}
    </svg>
  );
}
