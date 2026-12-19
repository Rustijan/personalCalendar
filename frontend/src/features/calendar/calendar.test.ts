import { describe, expect, it } from 'vitest';
import { todayInZone } from '../../shared/lib/dates';
import { DAYS_GENITIVE, plural } from '../../shared/lib/plural';
import { daysOfMonth, formatMonth, leadingBlanks, shiftMonth } from './month';
import { isValidDay } from './selectedDay';

describe('month', () => {
  it('knows the length of every kind of month', () => {
    expect(daysOfMonth('2026-02')).toHaveLength(28);
    expect(daysOfMonth('2028-02')).toHaveLength(29);
    expect(daysOfMonth('2026-12').at(-1)).toBe('2026-12-31');
  });

  it('starts the week on Monday', () => {
    expect(leadingBlanks('2026-06')).toBe(0); // 1 June 2026 is a Monday
    expect(leadingBlanks('2026-11')).toBe(6); // 1 November 2026 is a Sunday
  });

  it('moves across the year boundary', () => {
    expect(shiftMonth('2026-12', 1)).toBe('2027-01');
    expect(shiftMonth('2026-01', -1)).toBe('2025-12');
  });

  it('is named in Russian', () => {
    expect(formatMonth('2026-06')).toBe('Июнь 2026');
  });
});

describe('selected day', () => {
  it.each([
    ['2026-06-15', true],
    ['2028-02-29', true],
    ['2026-02-29', false],
    ['2026-13-01', false],
    ['1899-12-31', false],
    ['2101-01-01', false],
    ['abc', false],
    [null, false],
  ])('%s → %s', (value, expected) => {
    expect(isValidDay(value)).toBe(expected);
  });
});

it('today depends on the time zone of the profile', () => {
  const now = new Date('2026-06-15T22:00:00Z');
  expect(todayInZone('Europe/Moscow', now)).toBe('2026-06-16');
  expect(todayInZone('America/New_York', now)).toBe('2026-06-15');
});

it('uses the genitive after «из»', () => {
  expect([1, 2, 5, 21].map((n) => plural(n, DAYS_GENITIVE))).toEqual(['1 дня', '2 дней', '5 дней', '21 дня']);
});
