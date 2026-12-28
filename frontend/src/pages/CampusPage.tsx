import { Link } from 'react-router-dom';
import { useCampus } from '../api/queries';
import { Timeline, type Band } from '../components/Timeline';
import { buttonClass, EmptyState, PageHeader, QueryState } from '../components/ui';
import { shortDate } from '../lib/days';
import type { Campus, CampusWeek } from '../types';

export default function CampusPage() {
  const campus = useCampus();
  return (
    <>
      <PageHeader title="Campus" description="How students at your campus are doing on average, week by week." />
      <QueryState query={campus}>{(data) => <Content campus={data} />}</QueryState>
    </>
  );
}

function Content({ campus: { name, shares, minStudents, weeks } }: { campus: Campus }) {
  if (!name) {
    return <div className="panel"><EmptyState title="No campus yet" text="Enter your campus in the settings to see its averages. You decide separately whether your check-ins count."
      action={<Link to="/settings" className={buttonClass()}>Open settings</Link>} /></div>;
  }
  const latest = weeks.findLast((w) => w.students !== null);
  const band = (key: keyof Omit<CampusWeek, 'week' | 'students'>, title: string, color: string, min: number, max: number, unit: string): Band => {
    const values = weeks.map((w) => w[key]);
    return { name: title, color, min, max, values, line: values, text: (v) => `${v.toFixed(1)}${unit}` };
  };
  return (
    <div className="grid items-start gap-6 max-lg:grid-cols-[minmax(0,1fr)] lg:grid-cols-[minmax(0,1fr)_21rem]">
      <section className="panel p-5 sm:p-6">
        <h2 className="text-xl font-semibold">{name}</h2>
        {!latest ? (
          <p className="mt-2 text-muted">No averages yet. A week needs at least {minStudents} students who share their check-ins, and it is added on the Tuesday after.</p>
        ) : (
          <>
            <p className="mt-1 mb-4 text-sm text-muted">Each point is one week. {latest.students} or more students took part in the latest one.</p>
            <Timeline title="Weekly averages of the campus" labels={weeks.map((w) => shortDate(w.week))} bands={[
              band('study', 'Study hours a day', 'var(--color-work)', 0, 8, ' h'),
              band('stress', 'Stress', 'var(--color-stress)', 1, 5, ' of 5'),
              band('sleep', 'Sleep', 'var(--color-sleep)', 4, 10, ' h'),
            ]} />
          </>
        )}
      </section>
      <section className="panel p-5">
        <h2 className="text-lg font-semibold">How answers stay private</h2>
        <ul className="mt-2 list-disc space-y-2 pl-5 text-sm">
          <li>Only students who agree are counted. {shares ? 'You take part.' : 'You do not take part.'}</li>
          <li>Averages appear only for {minStudents} students or more.</li>
          <li>Each student counts once a week, with their own average.</li>
          <li>A finished week never changes. So nobody can see what changed when one person joined.</li>
        </ul>
        <Link to="/settings" className="link mt-4 inline-block text-sm">Change this in the settings</Link>
      </section>
    </div>
  );
}
