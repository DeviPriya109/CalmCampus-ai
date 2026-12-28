import { useState, type FormEvent } from 'react';
import { Pencil, Plus, Trash2, Undo2 } from 'lucide-react';
import { useDeleteTask, useHistory, useHour, usePlan, useSaveTask, useTasks } from '../api/queries';
import { Alert, Button, Field, PageHeader, QueryState } from '../components/ui';
import { addDays, clock, count, relativeDay, shortDate, weekday } from '../lib/days';
import type { Plan, Task, TaskInput } from '../types';

export default function PlanPage() {
  const history = useHistory();
  const tasks = useTasks();
  const plan = usePlan();
  return (
    <>
      <PageHeader title="Plan" description="Add what you have to do. The plan spreads the work, keeps your rest day free and changes when something changes." />
      <QueryState query={history}>
        {({ today }) => (
          <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
            <QueryState query={tasks}>{(data) => <Tasks tasks={data} today={today} />}</QueryState>
            <QueryState query={plan}>{(data) => <Schedule plan={data} />}</QueryState>
          </div>
        )}
      </QueryState>
    </>
  );
}

function Tasks({ tasks, today }: { tasks: Task[]; today: string }) {
  const [editing, setEditing] = useState<number | 'new' | null>(tasks.length ? null : 'new');
  const open = tasks.filter((t) => t.hoursDone < t.hours);
  const done = tasks.filter((t) => t.hoursDone >= t.hours).reverse();
  const row = (task: Task) => (
    <li key={task.id} className="py-4">
      {editing === task.id ? <TaskForm task={task} today={today} onClose={() => setEditing(null)} /> : <TaskRow task={task} today={today} onEdit={() => setEditing(task.id)} />}
    </li>
  );
  return (
    <section className="panel px-5 py-5 sm:px-6">
      <div className="flex items-center justify-between gap-4">
        <h2 className="text-xl font-semibold">Tasks</h2>
        {editing !== 'new' && <Button onClick={() => setEditing('new')}><Plus className="size-4" aria-hidden />Add a task</Button>}
      </div>
      {editing === 'new' && <div className="mt-4 rounded-xl bg-canvas p-4"><TaskForm today={today} onClose={() => setEditing(null)} /></div>}
      {open.length === 0 && editing !== 'new' && <p className="py-6 text-muted">Nothing left to do.</p>}
      <ul className="divide-y divide-line">{open.map(row)}</ul>
      {done.length > 0 && (
        <details className="border-t border-line pt-4">
          <summary className="link w-fit cursor-pointer text-sm">{count(done.length, 'finished task')}</summary>
          <ul className="divide-y divide-line">{done.map(row)}</ul>
        </details>
      )}
    </section>
  );
}

function TaskRow({ task, today, onEdit }: { task: Task; today: string; onEdit: () => void }) {
  const hour = useHour();
  const remove = useDeleteTask();
  const finished = task.hoursDone >= task.hours;
  const late = !finished && task.due < today;
  const icon = 'grid size-9 place-items-center rounded-lg text-muted hover:bg-canvas hover:text-ink';
  return (
    <>
      <div className="flex items-start gap-2">
        <div className="min-w-0 flex-1">
          <h3 className="font-semibold break-words">{task.title}</h3>
          <p className="text-sm text-muted">
            {task.course && `${task.course}, `}<span className={late ? 'font-semibold text-critical' : ''}>due {relativeDay(task.due, today)}, {shortDate(task.due)}</span>
          </p>
        </div>
        <button type="button" className={icon} aria-label={`Edit ${task.title}`} onClick={onEdit}><Pencil className="size-4" aria-hidden /></button>
        <button type="button" className={icon} aria-label={`Delete ${task.title}`} disabled={remove.isPending}
          onClick={() => confirm(`Delete "${task.title}"?`) && remove.mutate(task.id)}><Trash2 className="size-4" aria-hidden /></button>
      </div>
      <div className="mt-2 flex items-center gap-3 text-sm">
        <progress className="h-2 min-w-0 flex-1 overflow-hidden rounded-full bg-canvas [&::-moz-progress-bar]:bg-work [&::-webkit-progress-bar]:bg-canvas [&::-webkit-progress-value]:bg-work"
          max={task.hours} value={task.hoursDone} aria-label={`Progress of ${task.title}`} />
        <span className="tabular-nums">{task.hoursDone} of {task.hours} h</span>
        {!finished && <button type="button" className="link min-h-9" disabled={hour.isPending} onClick={() => hour.mutate({ id: task.id, add: true })}>1 hour done</button>}
        {task.hoursDone > 0 && <button type="button" className={icon} disabled={hour.isPending} aria-label={`Take back 1 hour of ${task.title}`} onClick={() => hour.mutate({ id: task.id, add: false })}><Undo2 className="size-4" aria-hidden /></button>}
      </div>
      {hour.error && <p role="alert" className="mt-1 text-sm text-critical">Only hours from today can be taken back.</p>}
    </>
  );
}

function TaskForm({ task, today, onClose }: { task?: Task; today: string; onClose: () => void }) {
  const save = useSaveTask(task?.id);
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const { title, course, due, hours } = Object.fromEntries(new FormData(event.currentTarget)) as Record<keyof TaskInput, string>;
    save.mutate({ title, course, due, hours: Number(hours) }, { onSuccess: onClose });
  };
  return (
    <form onSubmit={submit} className="space-y-4">
      <Field label="What do you have to do?"><input name="title" className="input" defaultValue={task?.title} maxLength={120} required autoFocus /></Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Course"><input name="course" className="input" defaultValue={task?.course} maxLength={60} /></Field>
        <Field label="Due"><input name="due" type="date" className="input" defaultValue={task?.due ?? addDays(today, 7)} min={task ? undefined : today} max={addDays(today, 180)} required /></Field>
        <Field label="Hours of work"><input name="hours" type="number" className="input" defaultValue={task?.hours ?? 4} min={1} max={100} required /></Field>
      </div>
      <Alert error={save.error} />
      <div className="flex gap-3"><Button type="submit" busy={save.isPending}>Save task</Button><Button variant="secondary" onClick={onClose}>Cancel</Button></div>
    </form>
  );
}

function Schedule({ plan }: { plan: Plan }) {
  return (
    <section className="panel px-5 py-5 sm:px-6">
      <h2 className="text-xl font-semibold">Next 14 days</h2>
      {plan.unplaced.length > 0 && (
        <div role="alert" className="mt-3 rounded-xl bg-care p-4 text-sm">
          <p className="font-semibold">Some work does not fit before its deadline</p>
          <ul className="mt-1">{plan.unplaced.map((u) => <li key={u.taskId}>{u.title}: {count(u.hours, 'hour')} too much</li>)}</ul>
          <p className="mt-2">You could ask for more time, make the task smaller, or allow more study hours in the settings.</p>
        </div>
      )}
      <ol className="mt-3 divide-y divide-line">
        {plan.days.map(({ date, hours, blocks }) => {
          const groups = [...new Map(blocks.map((b) => [b.taskId, b])).values()];
          return (
            <li key={date} className="flex gap-4 py-2.5">
              <div className="w-24 shrink-0 whitespace-nowrap"><span className="font-semibold">{weekday(date)}</span> <span className="text-sm text-muted">{shortDate(date)}</span></div>
              <div className="min-w-0 flex-1 text-sm">
                {groups.map((b) => <p key={b.taskId} className="break-words">{b.title} <span className="text-muted">{blocks.filter((x) => x.taskId === b.taskId).length}{'\u00a0'}h</span></p>)}
                {blocks.length === 0 && <p className="text-muted">{hours === 0 ? 'No study time' : 'Free'}</p>}
              </div>
              {blocks.length > 0 && <span className="shrink-0 text-sm text-muted tabular-nums">{clock(blocks[0].start)}–{clock(blocks.at(-1)!.end)}</span>}
            </li>
          );
        })}
      </ol>
    </section>
  );
}
