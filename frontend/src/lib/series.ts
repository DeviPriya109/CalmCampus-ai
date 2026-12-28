import { addDays, daysBetween } from './days';

/** One place for every day, with null where there was no check-in, so gaps stay visible in the chart. */
export function fillDays<T extends { day: string }>(entries: T[], last: string, length: number): { days: string[]; entries: (T | null)[] } {
  const first = addDays(last, 1 - length);
  const filled: (T | null)[] = Array(length).fill(null);
  for (const entry of entries) {
    const i = daysBetween(first, entry.day);
    if (i >= 0 && i < length) filled[i] = entry;
  }
  return { days: filled.map((_, i) => addDays(first, i)), entries: filled };
}

/** Average of the last 7 days up to each day. Needs 3 values, so a single day cannot pass as a week. */
export const weekAverage = (values: (number | null)[]) =>
  values.map((_, i) => {
    const week = values.slice(Math.max(0, i - 6), i + 1).filter((v) => v !== null);
    return week.length < 3 ? null : week.reduce((a, b) => a + b, 0) / week.length;
  });

/** SVG path that is interrupted at missing values. */
export function linePath(values: (number | null)[], x: (i: number) => number, y: (v: number) => number): string {
  let pen = 'M';
  return values.map((v, i) => {
    if (v === null) { pen = 'M'; return ''; }
    const part = `${pen}${x(i).toFixed(1)} ${y(v).toFixed(1)}`;
    pen = 'L';
    return part;
  }).join('');
}
