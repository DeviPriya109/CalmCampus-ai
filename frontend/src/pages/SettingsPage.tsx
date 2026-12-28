import { useState, type FormEvent } from 'react';
import { api } from '../api/client';
import { useDeleteAccount, useMe, useSaveSettings, useSettings } from '../api/queries';
import { Alert, Button, Field, PageHeader, QueryState } from '../components/ui';
import type { Settings } from '../types';

const DAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];
const HOURS = Array.from({ length: 11 }, (_, i) => i);

export default function SettingsPage() {
  const settings = useSettings();
  return (
    <div className="max-w-2xl">
      <PageHeader title="Settings" />
      <QueryState query={settings}>{(data) => <SettingsForm saved={data} />}</QueryState>
      <YourData />
    </div>
  );
}

function SettingsForm({ saved }: { saved: Settings }) {
  const [form, setForm] = useState(saved);
  const save = useSaveSettings();
  const { data: user } = useMe();
  const change = (changes: Partial<Settings>) => { save.reset(); setForm((f) => ({ ...f, ...changes })); };
  const submit = (event: FormEvent) => { event.preventDefault(); save.mutate(form); };
  const hours = (value: number, set: (n: number) => void) => (
    <select className="input" value={value} onChange={(e) => set(Number(e.target.value))}>{HOURS.map((h) => <option key={h} value={h}>{h} h</option>)}</select>
  );
  return (
    <form onSubmit={submit} className="space-y-6">
      <section className="panel space-y-4 p-5 sm:p-6">
        <h2 className="text-xl font-semibold">Study time</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Start studying at"><input type="time" className="input" value={form.dayStart.slice(0, 5)} onChange={(e) => change({ dayStart: e.target.value })} required /></Field>
          <Field label="Day without study">
            <select className="input" value={form.restDay ?? ''} onChange={(e) => change({ restDay: e.target.value ? Number(e.target.value) : null })}>
              <option value="">None</option>{DAYS.map((d, i) => <option key={d} value={i + 1}>{d}</option>)}
            </select>
          </Field>
          <Field label="Most hours, Monday to Friday">{hours(form.weekdayHours, (weekdayHours) => change({ weekdayHours }))}</Field>
          <Field label="Most hours, Saturday and Sunday">{hours(form.weekendHours, (weekendHours) => change({ weekendHours }))}</Field>
        </div>
        <p className="text-sm text-muted">Hours on your own, besides classes. The plan never goes past 23:00.</p>
      </section>
      <section className="panel space-y-4 p-5 sm:p-6">
        <h2 className="text-xl font-semibold">Campus averages</h2>
        {user?.demo ? <p className="text-sm text-muted">The demo belongs to an invented campus.</p> : (
          <>
            <Field label="Your campus" hint="Spell it the same way as your friends do."><input className="input" maxLength={100} value={form.campus ?? ''} onChange={(e) => change({ campus: e.target.value })} /></Field>
            <label className="flex items-start gap-3">
              <input type="checkbox" className="mt-1 size-4 accent-accent-600" checked={form.shares} onChange={(e) => change({ shares: e.target.checked })} />
              <span><span className="font-semibold">Count my check-ins in the averages</span><span className="block text-sm text-muted">Stress, energy, sleep and study hours only, and only in groups of 10 or more. You can stop at any time. Weeks that are already finished stay as they are.</span></span>
            </label>
          </>
        )}
      </section>
      <Alert error={save.error} />
      <div className="flex items-center gap-4"><Button type="submit" busy={save.isPending}>Save settings</Button><span role="status" className="text-sm text-muted">{save.isSuccess && 'Saved.'}</span></div>
    </form>
  );
}

function YourData() {
  const { data: user } = useMe();
  const remove = useDeleteAccount();
  const [error, setError] = useState<Error | null>(null);
  const [asking, setAsking] = useState(false);
  const download = async () => {
    try {
      const data = await api<unknown>('/account/export');
      const link = document.createElement('a');
      link.href = URL.createObjectURL(new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }));
      link.download = 'calmcampus-data.json';
      link.click();
      URL.revokeObjectURL(link.href);
    } catch (e) {
      setError(e as Error);
    }
  };
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    remove.mutate(String(new FormData(event.currentTarget).get('password') ?? ''));
  };
  return (
    <section className="panel mt-6 p-5 sm:p-6">
      <h2 className="text-xl font-semibold">Your data</h2>
      <p className="mt-1 mb-4 text-sm text-muted">Only you can see your check-ins and tasks in this app.</p>
      <Alert error={error} />
      <div className="flex flex-wrap gap-3">
        <Button variant="secondary" onClick={download}>Download my data</Button>
        {!asking && <Button variant="danger" onClick={() => setAsking(true)}>Delete my account</Button>}
      </div>
      {asking && (
        <form onSubmit={submit} className="mt-4 space-y-3 rounded-xl bg-canvas p-4">
          <p className="text-sm">This deletes your account, tasks and check-ins at once. It cannot be undone.</p>
          {!user?.demo && <Field label="Your password"><input name="password" type="password" className="input" autoComplete="current-password" required /></Field>}
          <Alert error={remove.error} />
          <div className="flex gap-3"><Button type="submit" variant="danger" busy={remove.isPending}>Delete for good</Button><Button variant="secondary" onClick={() => setAsking(false)}>Keep my account</Button></div>
        </form>
      )}
    </section>
  );
}
