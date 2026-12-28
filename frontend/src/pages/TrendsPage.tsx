import { useState } from 'react';
import { Link } from 'react-router-dom';
import { TrendingDown, TrendingUp, Minus } from 'lucide-react';
import { useHistory, useInsights } from '../api/queries';
import { Timeline } from '../components/Timeline';
import { buttonClass, EmptyState, PageHeader, QueryState } from '../components/ui';
import { relativeDay, shortDate } from '../lib/days';
import { fillDays, weekAverage } from '../lib/series';
import { groups, habitName, reasonText, STRESS, trendDetail, trendTitle } from '../lib/words';
import type { CheckIn, Forecast, HabitLink, History, Insights } from '../types';

export default function TrendsPage() {
  const history = useHistory();
  const insights = useInsights();
  return (
    <>
      <PageHeader title="Trends" description="Your own check-ins, and what can be learned from them." />
      <QueryState query={history}>
        {(data) => data.days.length === 0 ? (
          <div className="panel"><EmptyState title="No check-ins yet" text="After your first check-in, this page shows how your workload, stress and sleep move together."
            action={<Link to="/today" className={buttonClass()}>Check in</Link>} /></div>
        ) : (
          <div className="space-y-6">
            <Chart history={data} />
            <QueryState query={insights}>{(result) => <Findings insights={result} count={data.days.length} today={data.today} />}</QueryState>
          </div>
        )}
      </QueryState>
    </>
  );
}

function Chart({ history }: { history: History }) {
  const [length, setLength] = useState(30);
  const { days, entries } = fillDays(history.days, history.today, 90);
  const values = (key: keyof Omit<CheckIn, 'day'>) => entries.map((e) => e?.[key] ?? null);
  // The average is worked out on all days first, so the line does not start again at the edge of the chart.
  const part = <T,>(list: T[]) => list.slice(-length);
  const [work, stress, sleep, energy] = [values('dueSoon'), values('stress'), values('sleep'), values('energy')];
  const hours = (v: number) => `${v} h`;
  return (
    <section className="panel p-5 sm:p-6">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-semibold">Workload and stress</h2>
        <div role="group" aria-label="Period" className="flex rounded-lg border border-line p-0.5">
          {[30, 90].map((n) => (
            <button key={n} type="button" aria-pressed={length === n} onClick={() => setLength(n)}
              className="min-h-9 rounded-md px-3 text-sm font-semibold text-muted aria-pressed:bg-accent-50 aria-pressed:text-accent-700">{n} days</button>
          ))}
        </div>
      </div>
      <p className="mb-4 text-sm text-muted">Dots are single days. Lines are the average of the last 7 days.</p>
      <Timeline title="Workload, stress, energy and sleep by day" labels={part(days).map(shortDate)} bands={[
        { name: 'Work due within 7 days', color: 'var(--color-work)', min: 0, max: Math.max(10, ...work.map((v) => v ?? 0)), bars: true, values: part(work), text: hours },
        { name: 'Stress', color: 'var(--color-stress)', min: 0.7, max: 5.3, values: part(stress), line: part(weekAverage(stress)), text: (v) => `${v} of 5` },
        { name: 'Sleep', color: 'var(--color-sleep)', min: 3, max: 11, values: part(sleep), line: part(weekAverage(sleep)), text: hours },
        { name: 'Energy', color: 'var(--color-energy)', min: 0.7, max: 5.3, values: part(energy), line: part(weekAverage(energy)), text: (v) => `${v} of 5` },
      ]} />
    </section>
  );
}

const ICONS = { RISING: TrendingUp, FALLING: TrendingDown, STEADY: Minus };

function Findings({ insights: { trends, links, forecast }, count, today }: { insights: Insights; count: number; today: string }) {
  return (
    <div className="grid items-start gap-6 lg:grid-cols-3">
      <section className="panel p-5">
        <h2 className="text-xl font-semibold">Last 2 weeks</h2>
        {!trends ? <Waiting need={12} have={count} what="Trends" /> : (
          <ul className="mt-3 space-y-3">
            {trends.map((t) => {
              const Icon = ICONS[t.direction];
              return <li key={t.measure} className="flex gap-3"><Icon className="mt-0.5 size-5 shrink-0 text-muted" aria-hidden /><div><h3 className="font-semibold">{trendTitle(t)}</h3><p className="text-sm text-muted">{trendDetail(t)}</p></div></li>;
            })}
          </ul>
        )}
      </section>
      <section className="panel p-5">
        <h2 className="text-xl font-semibold">Habits and stress</h2>
        {!links ? <Waiting need={28} have={count} what="Comparisons" /> : <Links links={links} />}
      </section>
      <section className="panel p-5">
        <h2 className="text-xl font-semibold">Next day</h2>
        {!forecast ? <Waiting need={29} have={count} what="Forecasts" /> : <Outlook forecast={forecast} today={today} />}
      </section>
    </div>
  );
}

const Waiting = ({ need, have, what }: { need: number; have: number; what: string }) => (
  <p className="mt-2 text-sm text-muted">{what} need at least {need} recent check-ins. You have {have}. Gaps between days can make it take longer.</p>
);

function Links({ links }: { links: HabitLink[] }) {
  const clear = links.filter((l) => l.clear);
  const other = links.filter((l) => !l.clear).map((l) => habitName(l.measure).toLowerCase());
  return (
    <>
      <p className="mt-1 text-sm text-muted">Your average stress on two kinds of days.</p>
      <ul className="mt-3 space-y-4">
        {clear.map((link) => (
          <li key={link.measure}>
            {groups(link).map((name, i) => {
              const stress = i ? link.stressHigh : link.stressLow;
              return (
                <div key={name} className="mt-1.5 text-sm">
                  <div className="flex justify-between"><span>{name}</span><span className="font-semibold tabular-nums">{stress.toFixed(1)}</span></div>
                  <div className="mt-0.5 h-2 rounded-full bg-canvas"><div className="h-2 rounded-full bg-stress" style={{ width: `${((stress - 1) / 4) * 100}%` }} /></div>
                </div>
              );
            })}
          </li>
        ))}
      </ul>
      {clear.length === 0 && <p className="text-sm">No habit stands out clearly yet.</p>}
      {clear.length > 0 && other.length > 0 && <p className="mt-3 text-sm text-muted">No clear difference for: {other.join(', ')}.</p>}
      <p className="mt-3 text-sm text-muted">This shows what happens together, not what causes what.</p>
    </>
  );
}

function Outlook({ forecast: f, today }: { forecast: Forecast; today: string }) {
  if (f.day < today) return <p className="mt-2 text-sm text-muted">Check in today to get a forecast.</p>;
  const tested = `Tested on ${f.testedDays} of your past days, the model was off by ${f.usualError.toFixed(1)} points on average. A simple guess was off by ${f.simpleError.toFixed(1)}.`;
  if (!f.helps) return <p className="mt-2 text-sm text-muted">{tested} That is not better, so no forecast is shown.</p>;
  return (
    <>
      <p className="mt-3 text-sm text-muted">Expected stress {relativeDay(f.day, today)}</p>
      <p className="text-3xl font-bold">{f.stress.toFixed(1)} <span className="text-base font-normal text-muted">of 5, {STRESS[Math.round(f.stress) - 1].toLowerCase()}</span></p>
      {f.reasons.length > 0 && <><p className="mt-3 text-sm font-semibold">What moves it most</p><ul className="text-sm">{f.reasons.map((r) => <li key={r.measure}>{reasonText(r)}</li>)}</ul></>}
      <p className="mt-3 text-sm text-muted">{tested}</p>
    </>
  );
}
