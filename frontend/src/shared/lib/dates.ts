/**
 * Dates without a time ("1990-07-23") are handled as calendar days.
 * new Date('1990-07-23') would mean midnight UTC, which is the previous
 * evening in America, so we always build local dates from the parts.
 */

export function parseLocalDate(isoDate: string): Date {
  const [year, month, day] = isoDate.split('-').map(Number);
  return new Date(year ?? 1970, (month ?? 1) - 1, day ?? 1);
}

/** Today in the browser's time zone as "YYYY-MM-DD". */
export function todayIso(now: Date = new Date()): string {
  return toIso(now);
}

/**
 * Today in the time zone saved in the profile. The backend uses the same zone,
 * so both agree on which day is "today" even when the user travels.
 */
export function todayInZone(timeZone: string, now: Date = new Date()): string {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(now);
  const part = (type: string) => parts.find((p) => p.type === type)?.value ?? '';
  return `${part('year')}-${part('month')}-${part('day')}`;
}

export function toIso(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

export function shiftYears(isoDate: string, years: number): string {
  const date = parseLocalDate(isoDate);
  date.setFullYear(date.getFullYear() + years);
  return toIso(date);
}

const longDate = new Intl.DateTimeFormat('ru-RU', { day: 'numeric', month: 'long', year: 'numeric' });
const dayMonth = new Intl.DateTimeFormat('ru-RU', { day: 'numeric', month: 'long' });

/** "1990-07-23" → "23 июля 1990 г." */
export function formatLongDate(isoDate: string): string {
  return longDate.format(parseLocalDate(isoDate));
}

/** "07-23" → "23 июля" (zodiac ranges have no year). */
export function formatDayMonth(monthDay: string): string {
  return dayMonth.format(parseLocalDate(`2000-${monthDay}`));
}

/** The browser's IANA time zone, e.g. "Europe/Moscow". */
export function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/** A moment in the user's time zone: "24 декабря, 14:05", with the year if it is not this year. */
export function formatDateTime(instant: string, timeZone: string, now: Date = new Date()): string {
  const moment = new Date(instant);
  const day = todayInZone(timeZone, moment);
  const sameYear = day.slice(0, 4) === todayInZone(timeZone, now).slice(0, 4);
  const time = new Intl.DateTimeFormat('ru-RU', { timeZone, hour: '2-digit', minute: '2-digit' }).format(moment);
  return `${sameYear ? formatDayMonth(day.slice(5)) : formatLongDate(day)}, ${time}`;
}
