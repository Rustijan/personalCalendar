import { formatDayMonth, formatLongDate } from '../../shared/lib/dates';
import { Button } from '../../shared/ui/form';
import { Tile } from '../../shared/ui/Tile';
import { useHabitHistory } from '../habits/habitsApi';
import { daysOfMonth, formatMonth, leadingBlanks, monthOf, shiftMonth } from './month';
import { MAX_DAY, MIN_DAY } from './selectedDay';
import { calendarTexts as t } from './texts';

interface CalendarTileProps {
  today: string;
  selectedDay: string;
  month: string;
  onSelectDay: (day: string) => void;
  onMonthChange: (month: string) => void;
}

const arrowStyle =
  'rounded-lg border border-slate-300 px-3 py-1.5 text-slate-700 hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600 disabled:opacity-40';

/** Month view. The dot under a day shows how many habits were done on it. */
export function CalendarTile({ today, selectedDay, month, onSelectDay, onMonthChange }: CalendarTileProps) {
  const history = useHabitHistory(month);
  const summaries = new Map(history.data?.days.map((day) => [day.date, day]));

  return (
    <Tile title={t.title}>
      <div className="mb-3 flex items-center justify-between gap-2">
        <button
          type="button"
          aria-label={t.previousMonth}
          disabled={month <= monthOf(MIN_DAY)}
          onClick={() => onMonthChange(shiftMonth(month, -1))}
          className={arrowStyle}
        >
          ‹
        </button>
        <p aria-live="polite" className="font-medium">
          {formatMonth(month)}
        </p>
        <button
          type="button"
          aria-label={t.nextMonth}
          disabled={month >= monthOf(MAX_DAY)}
          onClick={() => onMonthChange(shiftMonth(month, 1))}
          className={arrowStyle}
        >
          ›
        </button>
      </div>

      <div aria-hidden="true" className="grid grid-cols-7 text-center text-xs text-slate-500">
        {t.weekdays.map((weekday) => (
          <span key={weekday} className="py-1">
            {weekday}
          </span>
        ))}
      </div>
      <div className="grid grid-cols-7 gap-1">
        {daysOfMonth(month).map((day, index) => {
          const summary = summaries.get(day);
          // Future days have habits, but nothing to report yet.
          const progress = summary && summary.total > 0 && day <= today ? summary : undefined;
          const selected = day === selectedDay;
          const label = [
            formatDayMonth(day.slice(5)),
            day === today && t.todayLabel,
            progress && t.progress(progress.completed, progress.total),
          ]
            .filter(Boolean)
            .join(', ');
          const dot = !progress?.completed
            ? 'bg-transparent'
            : progress.completed === progress.total
              ? selected ? 'bg-white' : 'bg-emerald-600'
              : selected ? 'border border-white' : 'border border-emerald-600';
          return (
            <button
              key={day}
              type="button"
              aria-label={label}
              aria-pressed={selected}
              aria-current={day === today ? 'date' : undefined}
              onClick={() => onSelectDay(day)}
              style={index === 0 ? { gridColumnStart: leadingBlanks(month) + 1 } : undefined}
              className={`flex h-11 flex-col items-center justify-center rounded-lg text-sm focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-indigo-600 ${
                selected
                  ? 'bg-indigo-600 font-semibold text-white'
                  : day === today
                    ? 'bg-indigo-50 font-semibold text-indigo-800 hover:bg-indigo-100'
                    : 'text-slate-700 hover:bg-slate-100'
              }`}
            >
              {Number(day.slice(8))}
              <span className={`mt-0.5 size-1.5 rounded-full ${dot}`} />
            </button>
          );
        })}
      </div>

      {history.error && (
        <p role="alert" className="mt-3 text-sm text-red-700">
          {t.loadError}{' '}
          <button type="button" onClick={() => void history.refetch()} className="font-medium underline">
            {t.retry}
          </button>
        </p>
      )}

      <p className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-500">
        <span>
          <span aria-hidden="true" className="mr-1.5 inline-block size-1.5 rounded-full bg-emerald-600 align-middle" />
          {t.legendAll}
        </span>
        <span>
          <span aria-hidden="true" className="mr-1.5 inline-block size-1.5 rounded-full border border-emerald-600 align-middle" />
          {t.legendSome}
        </span>
      </p>
      <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-4">
        <p className="text-sm">
          <span className="text-slate-500">{t.selected}</span>{' '}
          <span className="font-medium">{formatLongDate(selectedDay)}</span>
        </p>
        <Button
          variant="secondary"
          disabled={selectedDay === today && month === monthOf(today)}
          onClick={() => onSelectDay(today)}
        >
          {t.today}
        </Button>
      </div>
    </Tile>
  );
}
