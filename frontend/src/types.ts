export interface User { id: number; fullName: string; email: string; demo: boolean }

/** restDay: 1 is Monday, null is none. */
export interface Settings { dayStart: string; weekdayHours: number; weekendHours: number; restDay: number | null; campus: string | null; shares: boolean }

export interface TaskInput { title: string; course: string; due: string; hours: number }
export interface Task extends TaskInput { id: number; hoursDone: number }

export interface Block { start: string; end: string; taskId: number; title: string; course: string }
export interface PlanDay { date: string; hours: number; blocks: Block[] }
export interface Plan { days: PlanDay[]; unplaced: { taskId: number; title: string; due: string; hours: number }[]; lighter: boolean }

export interface CheckInInput { stress: number; energy: number; sleep: number; study: number; breaks: number }
export interface CheckIn extends CheckInInput { day: string; dueSoon: number }
export interface History { today: string; workedToday: number; days: CheckIn[] }

export interface Signals {
  level: 'NOT_ENOUGH_DAYS' | 'STEADY' | 'WATCH' | 'CARE';
  days: number;
  signals: { title: string; reason: string; idea: string }[];
}

export type Measure = 'stress' | 'energy' | 'sleep' | 'study' | 'breaks' | 'due_soon' | 'weekend';
export interface Trend { measure: Measure; direction: 'RISING' | 'FALLING' | 'STEADY'; change: number }
export interface HabitLink { measure: Measure; middle: number; stressLow: number; stressHigh: number; clear: boolean }
export interface Forecast {
  day: string; stress: number; usualError: number; simpleError: number; testedDays: number; helps: boolean;
  reasons: { measure: Measure; effect: number }[];
}
/** null: not enough check-ins yet. */
export interface Insights { trends: Trend[] | null; links: HabitLink[] | null; forecast: Forecast | null }

export interface CampusWeek { week: string; students: number | null; stress: number | null; energy: number | null; sleep: number | null; study: number | null }
export interface Campus { name: string | null; shares: boolean; minStudents: number; weeks: CampusWeek[] }
