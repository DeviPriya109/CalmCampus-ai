import type { HabitLink, Measure, Trend } from '../types';

export const STRESS = ['Calm', 'Light', 'Noticeable', 'High', 'Too much'];
export const ENERGY = ['Empty', 'Low', 'Okay', 'Good', 'Full'];

const NAMES: Record<Measure, string> = {
  stress: 'Stress', energy: 'Energy', sleep: 'Sleep', study: 'Study time', breaks: 'Breaks', due_soon: 'Work due soon', weekend: 'Weekend',
};

export const trendTitle = ({ measure, direction }: Trend) =>
  `${NAMES[measure]} is ${{ RISING: 'rising', FALLING: 'falling', STEADY: 'about the same' }[direction]}`;

export function trendDetail({ measure, direction, change }: Trend): string {
  if (direction === 'STEADY') return 'No clear change.';
  const unit = measure === 'sleep' || measure === 'study' ? 'hours a day' : 'points';
  return `${Math.abs(change).toFixed(1)} ${unit} ${direction === 'RISING' ? 'more' : 'less'} than in the 2 weeks before.`;
}

/** The two groups of days that a link compares. */
export function groups({ measure, middle }: HabitLink): [string, string] {
  switch (measure) {
    case 'sleep': return [`Nights under ${middle} h`, `${middle} h or more`];
    case 'study': return [`Under ${middle} h of study`, `${middle} h or more`];
    case 'breaks': return [`Fewer than ${middle} breaks`, `${middle} or more`];
    default: return [`Under ${middle} h of work due soon`, `${middle} h or more`];
  }
}
export const habitName = (measure: Measure) => NAMES[measure];

export function reasonText({ measure, effect }: { measure: Measure; effect: number }): string {
  const what: Record<Measure, string> = {
    stress: 'your stress on the day before', energy: 'your energy', sleep: 'your last night of sleep', study: 'your study time',
    breaks: 'your number of breaks', due_soon: 'the work due soon', weekend: 'the day of the week',
  };
  return `${what[measure]} (${effect > 0 ? '+' : '−'}${Math.abs(effect).toFixed(1)})`;
}
