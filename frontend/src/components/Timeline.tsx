import { useEffect, useRef, useState } from 'react';
import { linePath } from '../lib/series';

export interface Band {
  name: string;
  color: string;
  min: number;
  max: number;
  /** Bars start at zero. Points are single days, with a line for their weekly average. */
  bars?: boolean;
  values: (number | null)[];
  line?: (number | null)[];
  text: (value: number) => string;
}

const [BAND, GAP, RIGHT, BOTTOM] = [92, 34, 8, 24];

/** Several measures under each other on the same days. Each has its own scale, so no line can be moved to fit another. */
export function Timeline({ labels, bands, title }: { labels: string[]; bands: Band[]; title: string }) {
  const box = useRef<HTMLDivElement>(null);
  const [width, setWidth] = useState(600);
  const [active, setActive] = useState<number | null>(null);
  useEffect(() => {
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(box.current!);
    return () => observer.disconnect();
  }, []);

  const step = (width - RIGHT) / labels.length;
  const x = (i: number) => (i + 0.5) * step;
  const height = bands.length * (BAND + GAP) + BOTTOM;
  const every = Math.ceil(64 / step); // room for one date label
  const latest = labels.findLastIndex((_, i) => bands.some((b) => b.values[i] !== null));
  const shown = active ?? Math.max(0, latest);
  return (
    <div>
      <div ref={box}>
        <svg width={width} height={height} role="img" aria-label={`${title}. The numbers are in the table below.`}
          onPointerMove={(e) => setActive(Math.max(0, Math.min(labels.length - 1, Math.floor((e.clientX - e.currentTarget.getBoundingClientRect().left) / step))))}
          onPointerLeave={() => setActive(null)}>
          {bands.map(({ name, color, min, max, bars, values, line, text }, b) => {
            const top = b * (BAND + GAP) + GAP - 6;
            const y = (v: number) => top + BAND - ((Math.min(v, max) - min) / (max - min)) * BAND;
            const value = values[shown];
            return (
              <g key={name}>
                <text y={top - 10} fontSize="14" fontWeight="600" fill="#23271b">{name}</text>
                <text x={width - RIGHT} y={top - 10} textAnchor="end" fontSize="14" fill="#5d6353">
                  {labels[shown]}: {value === null ? 'no check-in' : text(value)}
                </text>
                <line x2={width - RIGHT} y1={top + BAND} y2={top + BAND} stroke="#dce0d3" />
                <line x2={width - RIGHT} y1={top} y2={top} stroke="#dce0d3" strokeDasharray="2 4" />
                {values.map((v, i) => v !== null && (bars
                  ? <rect key={i} x={i * step + Math.min(1, step / 6)} width={Math.max(1, step - Math.min(2, step / 3))} y={y(v)} height={top + BAND - y(v)} rx={Math.min(2, step / 4)} fill={color} opacity={active === null || active === i ? 1 : 0.5} />
                  : <circle key={i} cx={x(i)} cy={y(v)} r={active === i ? 5 : 3} fill={color} opacity={line && active !== i ? 0.35 : 1} />))}
                {line && <path d={linePath(line, x, y)} fill="none" stroke={color} strokeWidth={2.5} strokeLinejoin="round" />}
              </g>
            );
          })}
          {active !== null && <line x1={x(active)} x2={x(active)} y1={GAP - 6} y2={height - BOTTOM} stroke="#23271b" strokeOpacity={0.35} />}
          {labels.map((label, i) => i % every === Math.floor(every / 2) && (
            <text key={i} x={x(i)} y={height - 4} textAnchor="middle" fontSize="12" fill="#5d6353">{label}</text>
          ))}
        </svg>
      </div>
      <details className="mt-3 text-sm">
        <summary className="link w-fit cursor-pointer">Show the numbers</summary>
        <div className="mt-2 max-h-72 overflow-auto rounded-lg border border-line">
          <table className="w-full">
            <thead className="sticky top-0 bg-white"><tr><th className="th">Date</th>{bands.map((b) => <th key={b.name} className="th">{b.name}</th>)}</tr></thead>
            <tbody className="divide-y divide-line">
              {labels.map((label, i) => ({ label, i })).reverse().map(({ label, i }) => (
                <tr key={i}><th scope="row" className="td text-left font-normal whitespace-nowrap">{label}</th>
                  {bands.map((b) => <td key={b.name} className="td">{b.values[i] === null ? '–' : b.text(b.values[i]!)}</td>)}</tr>
              ))}
            </tbody>
          </table>
        </div>
      </details>
    </div>
  );
}
