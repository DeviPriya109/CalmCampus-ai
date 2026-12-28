import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Check } from 'lucide-react';
import { useHistory, useHour, usePlan, useSignals } from '../api/queries';
import { CheckInForm } from '../components/CheckInForm';
import { Alert, Button, PageHeader, QueryState } from '../components/ui';
import { addDays, clock, count, longDate } from '../lib/days';
import { ENERGY, STRESS } from '../lib/words';
import type { CheckIn, History, Plan, Signals } from '../types';

export default function TodayPage() {
  const plan = usePlan();
  const signals = useSignals();
  return (
    <QueryState query={useHistory()}>
      {(history) => (
        <>
          <PageHeader title={longDate(history.today)} />
          <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_23rem]">
            <div className="space-y-6"><CheckInCard history={history} /><QueryState query={plan}>{(data) => <TodayPlan plan={data} />}</QueryState></div>
            <QueryState query={signals}>{(report) => <SignalCard report={report} />}</QueryState>
          </div>
        </>
      )}
    </QueryState>
  );
}

function CheckInCard({ history: { today, workedToday, days } }: { history: History }) {
  const yesterday = addDays(today, -1);
  const [editing, setEditing] = useState<string | null>(null);
  const find = (day: string) => days.find((d) => d.day === day);
  const open = editing ?? (find(today) ? null : today);
  return (
    <section className="panel p-5 sm:p-6">
      <div className="mb-5 flex flex-wrap items-baseline justify-between gap-x-4">
        <h2 className="text-xl font-semibold">{open === yesterday ? 'How was yesterday?' : open ? 'How are you today?' : 'You checked in today'}</h2>
        {open !== yesterday && !find(yesterday) && <button type="button" className="link min-h-8 text-sm" onClick={() => setEditing(yesterday)}>Check in for yesterday</button>}
        {open === yesterday && <button type="button" className="link min-h-8 text-sm" onClick={() => setEditing(null)}>Back to today</button>}
      </div>
      {open
        ? <CheckInForm key={open} day={open} saved={find(open)} workedHours={open === today ? workedToday : 0} onDone={() => setEditing(null)} />
        : <Summary checkIn={find(today)!} onEdit={() => setEditing(today)} />}
    </section>
  );
}

function Summary({ checkIn: c, onEdit }: { checkIn: CheckIn; onEdit: () => void }) {
  const items = [['Stress', STRESS[c.stress - 1]], ['Energy', ENERGY[c.energy - 1]], ['Sleep', `${c.sleep} h`], ['Studied', `${c.study} h`], ['Breaks', c.breaks]];
  return (
    <>
      <dl className="flex flex-wrap gap-x-10 gap-y-3">
        {items.map(([name, value]) => <div key={name}><dt className="text-sm text-muted">{name}</dt><dd className="text-lg font-semibold">{value}</dd></div>)}
      </dl>
      <button type="button" className="link mt-3 min-h-8 text-sm" onClick={onEdit}>Change</button>
    </>
  );
}

function TodayPlan({ plan }: { plan: Plan }) {
  const hour = useHour();
  const { blocks } = plan.days[0];
  return (
    <section className="panel p-5 sm:p-6">
      <div className="mb-4 flex items-baseline justify-between gap-4">
        <h2 className="text-xl font-semibold">Study plan for today</h2>
        <Link to="/plan" className="link text-sm">All tasks</Link>
      </div>
      {plan.lighter && <p className="mb-4 rounded-lg bg-accent-50 px-3 py-2 text-sm">You were stressed and low on energy, so today and tomorrow are lighter. Everything still fits before its deadline.</p>}
      <Alert error={hour.error} />
      {blocks.length === 0 ? <p className="text-muted">No study work is planned for the rest of today.</p> : (
        <ol>
          {blocks.map((block, i) => {
            const rest = i > 0 && i % 2 === 0;
            return (
              <li key={i}>
                {rest && <p className="ml-17 border-l-3 border-line py-2 pl-4 text-sm text-muted">30 minutes of rest</p>}
                <div className="flex items-center gap-4 py-1.5">
                  <span className="w-13 shrink-0 text-sm text-muted tabular-nums">{clock(block.start)}</span>
                  <div className="min-w-0 flex-1 border-l-3 border-work py-1 pl-4">
                    <p className="font-semibold break-words">{block.title}</p>
                    <p className="text-sm text-muted">{block.course && `${block.course}, `}until {clock(block.end)}</p>
                  </div>
                  <Button variant="secondary" disabled={hour.isPending} aria-label={`Done: 1 hour of ${block.title}`} onClick={() => hour.mutate({ id: block.taskId, add: true })}>
                    <Check className="size-4" aria-hidden />Done
                  </Button>
                </div>
              </li>
            );
          })}
        </ol>
      )}
    </section>
  );
}

const LEVELS: Record<Signals['level'], [title: string, text: string]> = {
  NOT_ENOUGH_DAYS: ['Not enough days yet', ''],
  STEADY: ['Looking steady', 'Nothing in your last 7 days stands out.'],
  WATCH: ['One thing to watch', ''],
  CARE: ['Take care of yourself', 'Several signs came together in the last 7 days. Patterns like this can come before a burnout. This is not a diagnosis.'],
};

function SignalCard({ report }: { report: Signals }) {
  const [title, text] = LEVELS[report.level];
  const care = report.level === 'CARE';
  return (
    <section className={`rounded-2xl p-5 ${care ? 'bg-care' : 'border border-line bg-white'}`}>
      <h2 className="text-xl font-semibold">{title}</h2>
      <p className="mt-1 text-sm empty:hidden">
        {report.level === 'NOT_ENOUGH_DAYS' ? `You have ${count(report.days, 'check-in')} in the last 7 days. From 4 check-ins on, this card shows what stands out.` : text}
      </p>
      <ul className="mt-4 space-y-4 empty:hidden">
        {report.signals.map((signal) => (
          <li key={signal.title}>
            <h3 className="font-semibold">{signal.title}</h3>
            <p className="text-sm">{signal.reason}</p>
            <p className="mt-1 text-sm text-muted">{signal.idea}</p>
          </li>
        ))}
      </ul>
      {care && <p className="mt-5 text-sm">It can help to talk to someone. <Link to="/help" className="link">See who you can call</Link></p>}
    </section>
  );
}
