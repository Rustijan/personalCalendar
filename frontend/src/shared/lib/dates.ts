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
