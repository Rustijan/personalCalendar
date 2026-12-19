import { useState, type FormEvent } from 'react';
import { ApiError } from '../../shared/api/http';
import { formatLongDate } from '../../shared/lib/dates';
import { Button, FormError, TextField } from '../../shared/ui/form';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { Tile } from '../../shared/ui/Tile';
import {
  useCreateHabit,
  useDeleteHabit,
  useHabits,
  useMarkHabit,
  useRenameHabit,
  type HabitOnDay,
} from './habitsApi';
import { habitTexts as t } from './texts';

/** Habits of the selected day. Marks always belong to that day. */
export function HabitsTile({ day, today }: { day: string; today: string }) {
  const habits = useHabits(day);
  const [adding, setAdding] = useState(false);
  const isFuture = day > today;

  return (
    <Tile title={t.title}>
      <p className="mb-3 text-sm text-slate-500">
        {formatLongDate(day)}
        {habits.data && habits.data.length > 0 && !isFuture && (
          <>
            {' · '}
            <span role="status">
              {t.progress(habits.data.filter((habit) => habit.completed).length, habits.data.length)}
            </span>
          </>
        )}
      </p>
      {isFuture && <p className="mb-3 rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900">{t.future}</p>}

      {habits.isPending ? (
        <LoadingState text={t.loading} />
      ) : habits.error ? (
        <ErrorState message={habits.error.message} onRetry={() => void habits.refetch()} />
      ) : habits.data.length === 0 ? (
        <p className="text-sm text-slate-500">{t.empty}</p>
      ) : (
        <ul className="divide-y divide-slate-100">
          {habits.data.map((habit) => (
            // The day is in the key: an open edit form closes when the day changes.
            <HabitRow key={`${day}-${habit.id}`} habit={habit} day={day} canMark={!isFuture} />
          ))}
        </ul>
      )}

      <div className="mt-4 border-t border-slate-100 pt-4">
        {adding ? (
          <AddHabitForm defaultStart={isFuture ? today : day} today={today} onClose={() => setAdding(false)} />
        ) : (
          <Button variant="secondary" onClick={() => setAdding(true)}>
            {t.add}
          </Button>
        )}
      </div>
    </Tile>
  );
}

const iconStyle =
  'rounded-md px-2 py-1 text-slate-500 hover:bg-slate-100 hover:text-slate-800 focus-visible:outline-2 focus-visible:outline-indigo-600';

function HabitRow({ habit, day, canMark }: { habit: HabitOnDay; day: string; canMark: boolean }) {
  const [mode, setMode] = useState<'view' | 'rename' | 'delete'>('view');
  const [title, setTitle] = useState(habit.title);
  const [titleError, setTitleError] = useState<string>();
  const mark = useMarkHabit();
  const rename = useRenameHabit();
  const remove = useDeleteHabit();

  function openRename() {
    setTitle(habit.title);
    setTitleError(undefined);
    rename.reset();
    setMode('rename');
  }

  function onRename(event: FormEvent) {
    event.preventDefault();
    if (!title.trim()) {
      setTitleError(t.titleRequired);
      return;
    }
    setTitleError(undefined);
    rename.mutate({ id: habit.id, title: title.trim() }, { onSuccess: () => setMode('view') });
  }

  if (mode === 'rename') {
    return (
      <li className="py-3">
        <form onSubmit={onRename} noValidate className="space-y-3">
          <TextField
            label={t.name}
            autoFocus
            maxLength={100}
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            error={titleError ?? rename.error?.message}
          />
          <div className="flex gap-2">
            <Button type="submit" busy={rename.isPending} busyText={t.saving}>
              {t.save}
            </Button>
            <Button variant="secondary" onClick={() => setMode('view')}>
              {t.cancel}
            </Button>
          </div>
        </form>
      </li>
    );
  }

  if (mode === 'delete') {
    return (
      <li className="space-y-3 py-3">
        <p className="text-sm">{t.confirmRemove(habit.title)}</p>
        <FormError message={remove.error?.message} />
        <div className="flex gap-2">
          <Button
            autoFocus
            busy={remove.isPending}
            busyText={t.removing}
            onClick={() => remove.mutate(habit.id, { onSuccess: () => setMode('view') })}
          >
            {t.confirm}
          </Button>
          <Button variant="secondary" onClick={() => setMode('view')}>
            {t.cancel}
          </Button>
        </div>
      </li>
    );
  }

  return (
    <li className="py-2">
      <div className="flex items-center gap-2">
        <label className={`flex min-w-0 flex-1 items-center gap-3 py-1 ${canMark ? 'cursor-pointer' : ''}`}>
          <input
            type="checkbox"
            checked={habit.completed}
            disabled={!canMark || mark.isPending}
            onChange={(event) => mark.mutate({ id: habit.id, day, completed: event.target.checked })}
            className="size-5 shrink-0 accent-emerald-600"
          />
          <span className={`min-w-0 break-words ${habit.completed ? 'text-slate-500 line-through' : ''}`}>
            {habit.title}
          </span>
        </label>
        {habit.archived ? (
          <span className="text-xs text-slate-500">{t.archived}</span>
        ) : (
          <span className="flex shrink-0">
            <button type="button" aria-label={t.rename(habit.title)} onClick={openRename} className={iconStyle}>
              ✎
            </button>
            <button
              type="button"
              aria-label={t.remove(habit.title)}
              onClick={() => setMode('delete')}
              className={iconStyle}
            >
              ✕
            </button>
          </span>
        )}
      </div>
      <FormError message={mark.error?.message} />
    </li>
  );
}

interface AddHabitFormProps {
  defaultStart: string;
  today: string;
  onClose: () => void;
}

function AddHabitForm({ defaultStart, today, onClose }: AddHabitFormProps) {
  const [title, setTitle] = useState('');
  // Until the user picks a date, the start follows the day selected in the calendar.
  const [chosenStart, setChosenStart] = useState<string>();
  const startDate = chosenStart ?? defaultStart;
  const [clientErrors, setClientErrors] = useState<{ title?: string; startDate?: string }>({});
  const create = useCreateHabit();

  const serverError = create.error instanceof ApiError ? create.error : undefined;
  const errors: { title?: string; startDate?: string } = { ...serverError?.fieldErrors, ...clientErrors };
  const formError =
    serverError && Object.keys(serverError.fieldErrors).length === 0 ? serverError.message : undefined;

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    const found: typeof clientErrors = {};
    if (!title.trim()) {
      found.title = t.titleRequired;
    }
    if (!startDate) {
      found.startDate = t.startRequired;
    } else if (startDate > today) {
      found.startDate = t.startFuture;
    }
    setClientErrors(found);
    if (Object.keys(found).length === 0) {
      create.mutate({ title: title.trim(), startDate }, { onSuccess: onClose });
    }
  }

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-3">
      <FormError message={formError} />
      <TextField
        label={t.name}
        autoFocus
        maxLength={100}
        value={title}
        onChange={(event) => setTitle(event.target.value)}
        error={errors.title}
      />
      <TextField
        label={t.startDate}
        type="date"
        max={today}
        value={startDate}
        onChange={(event) => setChosenStart(event.target.value)}
        error={errors.startDate}
        hint={t.startHint}
      />
      <div className="flex gap-2">
        <Button type="submit" busy={create.isPending} busyText={t.creating}>
          {t.create}
        </Button>
        <Button variant="secondary" onClick={onClose}>
          {t.cancel}
        </Button>
      </div>
    </form>
  );
}
