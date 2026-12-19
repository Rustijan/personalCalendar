import { parseLocalDate, toIso } from '../../shared/lib/dates';

/** A month is written as "YYYY-MM". */
export function monthOf(day: string): string {
  return day.slice(0, 7);
}

export function shiftMonth(month: string, by: number): string {
  const date = parseLocalDate(`${month}-01`);
  date.setMonth(date.getMonth() + by);
  return monthOf(toIso(date));
}

export function daysOfMonth(month: string): string[] {
  const first = parseLocalDate(`${month}-01`);
  // Day 0 of the next month is the last day of this one.
  const count = new Date(first.getFullYear(), first.getMonth() + 1, 0).getDate();
  return Array.from({ length: count }, (_, index) => `${month}-${String(index + 1).padStart(2, '0')}`);
}

/** Empty cells before the 1st when the week starts on Monday: Monday 0 … Sunday 6. */
export function leadingBlanks(month: string): number {
  return (parseLocalDate(`${month}-01`).getDay() + 6) % 7;
}

const monthName = new Intl.DateTimeFormat('ru-RU', { month: 'long' });

/** "2026-12" → "Декабрь 2026" */
export function formatMonth(month: string): string {
  const name = monthName.format(parseLocalDate(`${month}-01`));
  return `${name.charAt(0).toUpperCase()}${name.slice(1)} ${month.slice(0, 4)}`;
}
