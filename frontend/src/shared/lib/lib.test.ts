import { describe, expect, it } from 'vitest';
import { formatDayMonth, formatLongDate, parseLocalDate, shiftYears, toIso } from './dates';
import { plural, YEARS } from './plural';

describe('plural', () => {
  it.each([
    [1, '1 год'],
    [2, '2 года'],
    [4, '4 года'],
    [5, '5 лет'],
    [11, '11 лет'],
    [14, '14 лет'],
    [21, '21 год'],
    [22, '22 года'],
    [25, '25 лет'],
    [101, '101 год'],
    [111, '111 лет'],
    [0, '0 лет'],
  ])('%i → %s', (count, expected) => {
    expect(plural(count, YEARS)).toBe(expected);
  });
});

describe('dates', () => {
  it('reads a calendar day without shifting it by time zone', () => {
    const date = parseLocalDate('1990-07-23');
    expect([date.getFullYear(), date.getMonth(), date.getDate()]).toEqual([1990, 6, 23]);
    expect(toIso(date)).toBe('1990-07-23');
  });

  it('formats dates in Russian', () => {
    expect(formatLongDate('1990-07-23')).toBe('23 июля 1990 г.');
    expect(formatDayMonth('12-22')).toBe('22 декабря');
  });

  it('shifts years, keeping the day', () => {
    expect(shiftYears('2026-06-15', -120)).toBe('1906-06-15');
  });
});
