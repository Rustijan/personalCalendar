import { useCallback, useSyncExternalStore } from 'react';
import { parseLocalDate, toIso } from '../../shared/lib/dates';

/** The backend accepts the same limits (CalendarDates.java). */
export const MIN_DAY = '1900-01-01';
export const MAX_DAY = '2100-12-31';

const PARAM = 'date';
const CHANGED = 'selected-day-changed';

/** A real calendar day inside the limits? Rejects "2026-02-31" and "abc". */
export function isValidDay(value: string | null): value is string {
  return (
    value !== null &&
    /^\d{4}-\d{2}-\d{2}$/.test(value) &&
    value >= MIN_DAY &&
    value <= MAX_DAY &&
    toIso(parseLocalDate(value)) === value
  );
}

function subscribe(onChange: () => void) {
  window.addEventListener('popstate', onChange);
  window.addEventListener(CHANGED, onChange);
  return () => {
    window.removeEventListener('popstate', onChange);
    window.removeEventListener(CHANGED, onChange);
  };
}

function readParam() {
  return new URLSearchParams(window.location.search).get(PARAM);
}

/**
 * The selected day lives in the page address (?date=2026-12-18), so a reload
 * keeps it and the browser's Back button returns to the previous day.
 * Today has no parameter: the page opened tomorrow then shows tomorrow.
 */
export function useSelectedDay(today: string): [string, (day: string) => void] {
  const param = useSyncExternalStore(subscribe, readParam);
  const day = isValidDay(param) ? param : today;

  const select = useCallback(
    (next: string) => {
      const url = new URL(window.location.href);
      if (next === today) {
        url.searchParams.delete(PARAM);
      } else {
        url.searchParams.set(PARAM, next);
      }
      if (url.href !== window.location.href) {
        window.history.pushState(null, '', url);
        window.dispatchEvent(new Event(CHANGED));
      }
    },
    [today],
  );

  return [day, select];
}
