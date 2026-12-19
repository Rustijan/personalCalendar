import { DAYS_GENITIVE, plural } from '../../shared/lib/plural';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { Tile } from '../../shared/ui/Tile';
import { daysOfMonth, formatMonth } from '../calendar/month';
import { useHabitHistory } from './habitsApi';
import { habitTexts as t } from './texts';

/** Every habit of the month shown in the calendar, with one square per day. */
export function HabitHistoryTile({ month, className }: { month: string; className?: string }) {
  const history = useHabitHistory(month);

  return (
    <Tile title={t.historyTitle} badge={formatMonth(month)} className={className}>
      {history.isPending ? (
        <LoadingState text={t.historyLoading} />
      ) : history.error ? (
        <ErrorState message={history.error.message} onRetry={() => void history.refetch()} />
      ) : history.data.habits.length === 0 ? (
        <p className="text-sm text-slate-500">{t.historyEmpty}</p>
      ) : (
        <ul className="space-y-4">
          {history.data.habits.map((habit) => (
            <li key={habit.id}>
              <div className="mb-1.5 flex items-baseline justify-between gap-3 text-sm">
                <span className="min-w-0 break-words font-medium">
                  {habit.title}
                  {habit.archived && <span className="font-normal text-slate-500"> ({t.archived})</span>}
                </span>
                <span className="shrink-0 text-slate-600">
                  {habit.activeDays === 0
                    ? t.historyNotStarted
                    : t.historyCount(habit.completedDates.length, plural(habit.activeDays, DAYS_GENITIVE))}
                </span>
              </div>
              {/* The squares repeat the numbers above, so screen readers skip them. */}
              <div aria-hidden="true" className="flex gap-0.5">
                {daysOfMonth(month).map((day) => (
                  <span
                    key={day}
                    title={String(Number(day.slice(8)))}
                    className={`h-4 flex-1 rounded-sm ${
                      habit.completedDates.includes(day) ? 'bg-emerald-600' : 'bg-slate-200'
                    }`}
                  />
                ))}
              </div>
            </li>
          ))}
        </ul>
      )}
    </Tile>
  );
}
