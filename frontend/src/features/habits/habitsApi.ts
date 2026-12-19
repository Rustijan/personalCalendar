import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getJson, sendJson } from '../../shared/api/http';
import { daysOfMonth } from '../calendar/month';

/** Same fields as the records in HabitDtos.java. */
export interface HabitOnDay {
  id: number;
  title: string;
  startDate: string;
  /** Deleted later; shown on this past day as history. */
  archived: boolean;
  completed: boolean;
}

export interface HabitHistory {
  id: number;
  title: string;
  archived: boolean;
  activeDays: number;
  completedDates: string[];
}

export interface HistoryResponse {
  days: { date: string; completed: number; total: number }[];
  habits: HabitHistory[];
}

const HABITS_KEY = ['habits'] as const;

/** The day is part of the key, so marks of one day are never shown on another. */
export function useHabits(day: string) {
  return useQuery({
    queryKey: [...HABITS_KEY, 'day', day],
    queryFn: () => getJson<HabitOnDay[]>(`/api/habits?date=${day}`),
  });
}

/** History of one month. The calendar and the history tile share this request. */
export function useHabitHistory(month: string) {
  const days = daysOfMonth(month);
  return useQuery({
    queryKey: [...HABITS_KEY, 'history', month],
    queryFn: () => getJson<HistoryResponse>(`/api/habits/history?from=${days[0]}&to=${days.at(-1)}`),
  });
}

/**
 * After any change every habit query is outdated: the day list, the calendar
 * dots and the history. Returning the promise keeps the mutation "pending"
 * until fresh data has arrived, so the screen never shows the old state.
 */
function useHabitMutation<Input>(mutationFn: (input: Input) => Promise<unknown>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => queryClient.invalidateQueries({ queryKey: HABITS_KEY }),
  });
}

export function useCreateHabit() {
  return useHabitMutation((input: { title: string; startDate: string }) => sendJson('POST', '/api/habits', input));
}

export function useRenameHabit() {
  return useHabitMutation(({ id, title }: { id: number; title: string }) =>
    sendJson('PATCH', `/api/habits/${id}`, { title }),
  );
}

export function useDeleteHabit() {
  return useHabitMutation((id: number) => sendJson('DELETE', `/api/habits/${id}`));
}

export function useMarkHabit() {
  return useHabitMutation(({ id, day, completed }: { id: number; day: string; completed: boolean }) =>
    sendJson(completed ? 'PUT' : 'DELETE', `/api/habits/${id}/completions/${day}`),
  );
}
