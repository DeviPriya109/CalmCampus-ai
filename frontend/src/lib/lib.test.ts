import { describe, expect, it } from 'vitest';
import { addDays, daysBetween, relativeDay } from './days';
import { fillDays, linePath, weekAverage } from './series';
import { groups, trendDetail, trendTitle } from './words';

describe('days', () => {
  it('counts across months and leap years', () => {
    expect(addDays('2028-02-28', 2)).toBe('2028-03-01');
    expect(daysBetween('2026-12-30', '2027-01-02')).toBe(3);
  });
  it('names near days', () => {
    expect(relativeDay('2026-03-04', '2026-03-04')).toBe('today');
    expect(relativeDay('2026-03-05', '2026-03-04')).toBe('tomorrow');
    expect(relativeDay('2026-03-01', '2026-03-04')).toBe('3 days ago');
  });
});

describe('series', () => {
  it('keeps gaps and drops days outside the range', () => {
    const { days, entries } = fillDays([{ day: '2026-02-20' }, { day: '2026-03-02' }, { day: '2026-03-04' }], '2026-03-04', 3);
    expect(days).toEqual(['2026-03-02', '2026-03-03', '2026-03-04']);
    expect(entries.map((e) => e?.day ?? null)).toEqual(['2026-03-02', null, '2026-03-04']);
  });
  it('needs three values for a weekly average', () => {
    expect(weekAverage([1, null, 2, 3, null])).toEqual([null, null, null, 2, 2]);
    expect(weekAverage([9, 1, 1, 1, 1, 1, 1, 1])[7]).toBe(1);
  });
  it('interrupts the line at a gap', () => {
    expect(linePath([1, 2, null, 3], (i) => i, (v) => v)).toBe('M0.0 1.0L1.0 2.0M3.0 3.0');
  });
});

it('describes trends and groups in plain words', () => {
  expect(trendTitle({ measure: 'sleep', direction: 'FALLING', change: -0.6 })).toBe('Sleep is falling');
  expect(trendDetail({ measure: 'sleep', direction: 'FALLING', change: -0.6 })).toBe('0.6 hours a day less than in the 2 weeks before.');
  expect(groups({ measure: 'sleep', middle: 7, stressLow: 4, stressHigh: 2, clear: true })).toEqual(['Nights under 7 h', '7 h or more']);
});
