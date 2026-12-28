// Dates travel as "2026-03-04". They are read as UTC so that no time zone can move them to another day.
const DAY = 24 * 60 * 60 * 1000;
const parse = (day: string) => new Date(`${day}T00:00:00Z`);

export const addDays = (day: string, n: number) => new Date(parse(day).getTime() + n * DAY).toISOString().slice(0, 10);
export const daysBetween = (from: string, to: string) => Math.round((parse(to).getTime() - parse(from).getTime()) / DAY);

const format = (day: string, options: Intl.DateTimeFormatOptions) => parse(day).toLocaleDateString('en-GB', { timeZone: 'UTC', ...options });
export const shortDate = (day: string) => format(day, { day: 'numeric', month: 'short' });
export const longDate = (day: string) => format(day, { weekday: 'long', day: 'numeric', month: 'long' });
export const weekday = (day: string) => format(day, { weekday: 'short' });

export function relativeDay(day: string, today: string): string {
  const n = daysBetween(today, day);
  if (n === 0) return 'today';
  if (n === 1) return 'tomorrow';
  if (n === -1) return 'yesterday';
  return n < 0 ? `${-n} days ago` : `in ${n} days`;
}

/** "17:00:00" becomes "17:00". */
export const clock = (time: string) => time.slice(0, 5);
export const count = (n: number, one: string) => `${n} ${one}${n === 1 ? '' : 's'}`;
