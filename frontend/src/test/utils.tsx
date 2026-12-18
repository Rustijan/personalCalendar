import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import type { ReactElement } from 'react';
import { vi } from 'vitest';

/** Renders with a fresh query cache, so tests never share data. */
export function renderWithClient(ui: ReactElement) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return { client, ...render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>) };
}

export function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

type Handler = (init: RequestInit | undefined) => Response;

/**
 * A fake backend: routes like "GET /api/profile" map to a response.
 * Unknown routes fail the test loudly. Returns the mock to inspect calls.
 */
export function mockBackend(routes: Record<string, Response | Handler>) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const key = `${init?.method ?? 'GET'} ${String(input)}`;
    const route = routes[key] ?? (key === 'GET /api/auth/csrf' ? jsonResponse({ token: 'test-token' }) : undefined);
    if (!route) {
      throw new Error(`Unexpected request in test: ${key}`);
    }
    return typeof route === 'function' ? route(init) : route.clone();
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

export const topics = [
  { code: 'TECH', name: 'Технологии и медиа' },
  { code: 'SPORT', name: 'Спорт' },
  { code: 'CULTURE', name: 'Культура' },
];

export const annaProfile = {
  name: 'Анна',
  birthDate: '1990-07-23',
  age: 21,
  zodiac: { code: 'LEO', name: 'Лев', symbol: '♌', from: '07-23', to: '08-22' },
  timeZone: 'Europe/Moscow',
  interests: ['SPORT'],
};
