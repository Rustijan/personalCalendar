import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { SystemStatusTile } from './SystemStatusTile';

function renderTile() {
  // retry: false, so an error is shown at once instead of after a retry.
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <SystemStatusTile />
    </QueryClientProvider>,
  );
}

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('SystemStatusTile', () => {
  it('shows a loading message, then the database details', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({
          database: 'PostgreSQL 18.1',
          schemaVersion: '1',
          topicCount: 10,
          serverTime: '2026-12-18T10:00:00Z',
        }),
      ),
    );

    renderTile();

    expect(screen.getByRole('status')).toHaveTextContent('Проверяем сервер');
    expect(await screen.findByText('PostgreSQL 18.1')).toBeInTheDocument();
    expect(screen.getByText('10')).toBeInTheDocument();
  });

  it('shows the server message when the database is unavailable', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(jsonResponse({ status: 503, detail: 'База данных недоступна. Попробуйте позже.' }, 503)),
    );

    renderTile();

    expect(await screen.findByRole('alert')).toHaveTextContent('База данных недоступна');
    expect(screen.getByRole('button', { name: 'Повторить' })).toBeInTheDocument();
  });

  it('explains that the backend is not running when no answer arrives', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));

    renderTile();

    expect(await screen.findByRole('alert')).toHaveTextContent('Сервер недоступен');
  });
});
