import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { annaProfile, jsonResponse, renderWithClient, topics } from '../test/utils';
import { Dashboard } from './Dashboard';

const TODAY = '2026-06-15';

/** A small fake backend that remembers habits and marks, like the real one. */
function habitBackend() {
  const habits = [
    { id: 1, title: 'Зарядка', startDate: '2026-06-01' },
    { id: 2, title: 'Чтение', startDate: '2026-06-01' },
  ];
  const marks = new Set<string>(['1@2026-06-14']);

  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = new URL(String(input), 'http://localhost');
    const method = init?.method ?? 'GET';
    const body = init?.body ? JSON.parse(String(init.body)) : undefined;
    const noContent = () => new Response(null, { status: 204 });

    if (url.pathname === '/api/auth/csrf') return jsonResponse({ token: 'test-token' });
    if (url.pathname === '/api/news') return jsonResponse({ demo: false, updatedAt: null, articles: [], sources: [] });
    if (url.pathname === '/api/personalization') {
      return jsonResponse({ interests: [], topics: [], likes: 0, dislikes: 0 });
    }
    if (url.pathname === '/api/topics') return jsonResponse(topics);
    if (url.pathname === '/api/system/status') return jsonResponse({ detail: 'нет' }, 503);
    if (url.pathname === '/api/habits/history') {
      return jsonResponse({
        days: [{ date: '2026-06-14', completed: 1, total: 2 }],
        habits: habits.map((habit) => ({
          ...habit,
          archived: false,
          activeDays: 15,
          completedDates: [...marks].filter((m) => m.startsWith(`${habit.id}@`)).map((m) => m.split('@')[1]),
        })),
      });
    }
    if (url.pathname === '/api/habits' && method === 'GET') {
      const date = url.searchParams.get('date')!;
      return jsonResponse(
        habits.map((habit) => ({ ...habit, archived: false, completed: marks.has(`${habit.id}@${date}`) })),
      );
    }
    if (url.pathname === '/api/habits' && method === 'POST') {
      habits.push({ id: 3, title: body.title, startDate: body.startDate });
      return jsonResponse({ ...habits.at(-1), archived: false, completed: false }, 201);
    }
    const mark = url.pathname.match(/^\/api\/habits\/(\d+)\/completions\/(.+)$/);
    if (mark) {
      const key = `${mark[1]}@${mark[2]}`;
      if (method === 'PUT') marks.add(key);
      else marks.delete(key);
      return noContent();
    }
    const one = url.pathname.match(/^\/api\/habits\/(\d+)$/);
    if (one) {
      const index = habits.findIndex((habit) => habit.id === Number(one[1]));
      if (method === 'PATCH') habits[index]!.title = body.title;
      else habits.splice(index, 1);
      return noContent();
    }
    throw new Error(`Unexpected request in test: ${method} ${url.pathname}`);
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderDashboard() {
  return renderWithClient(<Dashboard email="anna@example.ru" profile={annaProfile} />);
}

const habitsTile = () => within(screen.getByRole('region', { name: 'Привычки' }));
const calendar = () => within(screen.getByRole('region', { name: 'Календарь' }));

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(`${TODAY}T09:00:00Z`) });
  window.history.replaceState(null, '', '/');
});
afterEach(() => {
  vi.useRealTimers();
});

describe('calendar and habits', () => {
  it('shows the marks of the selected day only', async () => {
    habitBackend();
    renderDashboard();
    expect(await habitsTile().findByLabelText('Зарядка')).not.toBeChecked();

    fireEvent.click(calendar().getByRole('button', { name: /^14 июня/ }));

    await waitFor(() => expect(habitsTile().getByLabelText('Зарядка')).toBeChecked());
    expect(habitsTile().getByText('Выполнено 1 из 2')).toBeInTheDocument();
    expect(window.location.search).toBe('?date=2026-06-14');
  });

  it('opens the day from the address after a reload', async () => {
    habitBackend();
    window.history.replaceState(null, '', '/?date=2026-05-20');
    renderDashboard();

    expect(calendar().getByText('Май 2026')).toBeInTheDocument();
    expect(calendar().getByRole('button', { name: '20 мая' })).toHaveAttribute('aria-pressed', 'true');

    fireEvent.click(calendar().getByRole('button', { name: 'Сегодня' }));
    expect(calendar().getByText('Июнь 2026')).toBeInTheDocument();
    expect(window.location.search).toBe('');
  });

  it('saves a mark for the selected day', async () => {
    const fetchMock = habitBackend();
    renderDashboard();

    fireEvent.click(await habitsTile().findByLabelText('Чтение'));

    await waitFor(() => expect(habitsTile().getByLabelText('Чтение')).toBeChecked());
    expect(fetchMock).toHaveBeenCalledWith(
      `/api/habits/2/completions/${TODAY}`,
      expect.objectContaining({ method: 'PUT' }),
    );
  });

  it('does not allow marks on a future day and says why', async () => {
    habitBackend();
    renderDashboard();

    fireEvent.click(calendar().getByRole('button', { name: /^16 июня/ }));

    expect(await habitsTile().findByLabelText('Зарядка')).toBeDisabled();
    expect(habitsTile().getByText(/ещё не наступил/)).toBeInTheDocument();
  });

  it('browsing months keeps the selected day', async () => {
    habitBackend();
    renderDashboard();
    await habitsTile().findByLabelText('Зарядка');

    fireEvent.click(calendar().getByRole('button', { name: 'Предыдущий месяц' }));

    expect(calendar().getByText('Май 2026')).toBeInTheDocument();
    expect(calendar().getByText('15 июня 2026 г.')).toBeInTheDocument();
  });

  it('Back returns to the previous day and to its own month', async () => {
    habitBackend();
    renderDashboard();
    fireEvent.click(calendar().getByRole('button', { name: 'Предыдущий месяц' }));
    fireEvent.click(calendar().getByRole('button', { name: '20 мая' }));
    expect(calendar().getByText('20 мая 2026 г.')).toBeInTheDocument();

    window.history.back();

    expect(await calendar().findByText('15 июня 2026 г.')).toBeInTheDocument();
    expect(calendar().getByText('Июнь 2026')).toBeInTheDocument();
  });

  it('adds a habit that starts on the selected day', async () => {
    const fetchMock = habitBackend();
    renderDashboard();
    fireEvent.click(calendar().getByRole('button', { name: /^10 июня/ }));
    fireEvent.click(habitsTile().getByRole('button', { name: 'Добавить привычку' }));

    fireEvent.click(habitsTile().getByRole('button', { name: 'Добавить' }));
    expect(habitsTile().getByText('Введите название привычки.')).toBeInTheDocument();

    fireEvent.change(habitsTile().getByLabelText('Название'), { target: { value: ' Бег ' } });
    fireEvent.click(habitsTile().getByRole('button', { name: 'Добавить' }));

    expect(await habitsTile().findByLabelText('Бег')).toBeInTheDocument();
    const [, init] = fetchMock.mock.calls.find(([, options]) => options?.method === 'POST')!;
    expect(JSON.parse(String(init?.body))).toEqual({ title: 'Бег', startDate: '2026-06-10' });
  });

  it('renames a habit, and deletes it only after confirmation', async () => {
    habitBackend();
    renderDashboard();

    fireEvent.click(await habitsTile().findByRole('button', { name: 'Переименовать «Чтение»' }));
    fireEvent.change(habitsTile().getByLabelText('Название'), { target: { value: 'Книга' } });
    fireEvent.click(habitsTile().getByRole('button', { name: 'Сохранить' }));
    expect(await habitsTile().findByLabelText('Книга')).toBeInTheDocument();

    fireEvent.click(habitsTile().getByRole('button', { name: 'Удалить «Книга»' }));
    expect(habitsTile().getByText(/отметки за прошлые дни сохранятся/)).toBeInTheDocument();
    fireEvent.click(habitsTile().getByRole('button', { name: 'Удалить' }));
    await waitFor(() => expect(habitsTile().queryByText(/Книга/)).not.toBeInTheDocument());
  });

  it('shows the history of the month', async () => {
    habitBackend();
    renderDashboard();

    const history = within(screen.getByRole('region', { name: 'История привычек' }));
    expect(await history.findByText('1 из 15 дней')).toBeInTheDocument();
    expect(await calendar().findByRole('button', { name: '14 июня, выполнено 1 из 2' })).toBeInTheDocument();
  });
});
