import { useState, type FormEvent } from 'react';
import { Minus, Plus } from 'lucide-react';
import { useSaveCheckIn } from '../api/queries';
import { ENERGY, STRESS } from '../lib/words';
import type { CheckIn, CheckInInput } from '../types';
import { Alert, Button } from './ui';

/** Five choices with words, because "3 of 5" means something different to everyone. */
function Scale({ legend, words, value, onChange, name }: { legend: string; words: string[]; value: number; onChange: (v: number) => void; name: string }) {
  return (
    <fieldset>
      <legend className="mb-2 font-semibold">{legend}</legend>
      <div className="grid grid-cols-5 gap-1.5">
        {words.map((word, i) => (
          <label key={word} className="flex min-h-16 cursor-pointer flex-col items-center justify-center rounded-xl border border-line px-0.5 text-center transition-colors
            hover:border-accent-600 has-checked:border-accent-600 has-checked:bg-accent-600 has-checked:text-white has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-accent-600">
            <input type="radio" name={name} className="sr-only" checked={value === i + 1} onChange={() => onChange(i + 1)} required aria-label={`${legend} ${word}`} />
            <span className="text-lg font-semibold">{i + 1}</span>
            <span className="text-[0.6875rem] leading-tight sm:text-xs">{word}</span>
          </label>
        ))}
      </div>
    </fieldset>
  );
}

function Stepper({ label, value, onChange, step, max, unit }: { label: string; value: number; onChange: (v: number) => void; step: number; max: number; unit: string }) {
  const button = 'grid size-11 place-items-center rounded-lg border border-line hover:bg-canvas disabled:opacity-40';
  return (
    <div role="group" aria-label={label}>
      <p className="mb-2 font-semibold">{label}</p>
      <div className="flex items-center gap-2">
        <button type="button" className={button} disabled={value <= 0} onClick={() => onChange(value - step)} aria-label={`Less: ${label}`}><Minus className="size-4" aria-hidden /></button>
        <output className="min-w-14 text-center text-lg font-semibold tabular-nums">{value}{unit}</output>
        <button type="button" className={button} disabled={value >= max} onClick={() => onChange(value + step)} aria-label={`More: ${label}`}><Plus className="size-4" aria-hidden /></button>
      </div>
    </div>
  );
}

export function CheckInForm({ day, saved, workedHours, onDone }: { day: string; saved?: CheckIn; workedHours: number; onDone: () => void }) {
  const [values, setValues] = useState<CheckInInput>(saved ?? { stress: 0, energy: 0, sleep: 7, study: workedHours, breaks: 2 });
  const save = useSaveCheckIn();
  const set = (key: keyof CheckInInput) => (value: number) => setValues((v) => ({ ...v, [key]: value }));
  const submit = (event: FormEvent) => {
    event.preventDefault();
    const { stress, energy, sleep, study, breaks } = values;
    save.mutate({ day, values: { stress, energy, sleep, study, breaks } }, { onSuccess: onDone });
  };
  return (
    <form onSubmit={submit} className="space-y-6">
      <Scale legend="Stress" name="stress" words={STRESS} value={values.stress} onChange={set('stress')} />
      <Scale legend="Energy" name="energy" words={ENERGY} value={values.energy} onChange={set('energy')} />
      <div className="flex flex-wrap gap-x-8 gap-y-5">
        <Stepper label="Sleep last night" value={values.sleep} onChange={set('sleep')} step={0.5} max={16} unit=" h" />
        <Stepper label="Studied" value={values.study} onChange={set('study')} step={0.5} max={16} unit=" h" />
        <Stepper label="Breaks" value={values.breaks} onChange={set('breaks')} step={1} max={20} unit="" />
      </div>
      <Alert error={save.error} />
      <Button type="submit" busy={save.isPending}>Save check-in</Button>
    </form>
  );
}
