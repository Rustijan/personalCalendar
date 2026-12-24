import { fireEvent, screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { formatDateTime } from '../../shared/lib/dates';
import { jsonResponse, mockBackend, renderWithClient } from '../../test/utils';
import { NewsTile } from './NewsTile';
import type { NewsResponse } from './newsApi';

const article = (id: number) => ({
  id,
  title: `Новость ${id}`,
  description: 'Коротко о событии.',
  url: `https://example.org/${id}`,
  sourceName: 'Lenta.ru',
  topic: { code: 'SPORT', name: 'Спорт' },
  publishedAt: '2026-06-15T06:30:00Z',
  feedback: null,
  score: 20,
  signals: { interest: 0, topicWeight: 0, freshness: 20, feedback: 0, ageRule: 0 },
});
const ok = (name: string) => ({ name, lastSuccessAt: '2026-06-15T09:00:00Z', lastErrorAt: null, error: null });
const failed = (name: string, lastSuccessAt: string | null = null) => ({
  name,
  lastSuccessAt,
  lastErrorAt: '2026-06-15T09:20:00Z',
  error: 'Источник не ответил вовремя.',
});

function renderNews(news: Partial<NewsResponse>) {
  const fetchMock = mockBackend({
    'GET /api/news': jsonResponse({
      demo: false,
      updatedAt: '2026-06-15T09:00:00Z',
      articles: [article(1)],
      sources: [ok('Lenta.ru'), ok('Коммерсантъ')],
      ...news,
    }),
  });
  renderWithClient(<NewsTile timeZone="Europe/Moscow" />);
  return fetchMock;
}

describe('NewsTile', () => {
  it('shows title, source, time and a link to the original', async () => {
    renderNews({});
    expect(screen.getByText('Загружаем новости…')).toBeInTheDocument();

    const link = await screen.findByRole('link', { name: /Новость 1/ });
    expect(link).toHaveAttribute('href', 'https://example.org/1');
    expect(link).toHaveAttribute('rel', 'noopener noreferrer');
    expect(screen.getByText('Lenta.ru')).toBeInTheDocument();
    expect(screen.getByText('15 июня, 09:30')).toBeInTheDocument();
    expect(screen.getByText(/Обновлено 15 июня, 12:00/)).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('names the failed source and still shows news', async () => {
    renderNews({ sources: [failed('Коммерсантъ', '2026-06-15T08:00:00Z'), ok('Lenta.ru')] });

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Коммерсантъ: новости не загрузились. Источник не ответил вовремя. Последнее обновление: 15 июня, 11:00.',
    );
    expect(screen.getByRole('link', { name: /Новость 1/ })).toBeInTheDocument();
  });

  it('says how old saved news is when every source failed', async () => {
    renderNews({ sources: [failed('Lenta.ru'), failed('Коммерсантъ')] });

    expect(await screen.findByRole('alert')).toHaveTextContent('Новости не обновлялись с 15 июня, 12:00');
    expect(screen.queryByText(/Обновлено/)).not.toBeInTheDocument();
  });

  it('offers a retry when there is nothing to show', async () => {
    const fetchMock = renderNews({
      articles: [],
      updatedAt: null,
      sources: [failed('Lenta.ru'), failed('Коммерсантъ')],
    });

    expect(await screen.findByRole('alert')).toHaveTextContent('Ни один источник новостей сейчас не отвечает');
    fireEvent.click(await screen.findByRole('button', { name: 'Обновить' }));
    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(2));
  });

  it('labels demo data', async () => {
    renderNews({ demo: true });
    expect(await screen.findByText(/Демонстрационные данные/)).toBeInTheDocument();
  });

  it('shows ten articles, then more', async () => {
    renderNews({ articles: Array.from({ length: 12 }, (_, index) => article(index + 1)) });
    await screen.findByRole('link', { name: /Новость 1 / });
    expect(screen.getAllByRole('link')).toHaveLength(10);

    fireEvent.click(screen.getByRole('button', { name: 'Показать ещё' }));
    expect(screen.getAllByRole('link')).toHaveLength(12);
    expect(screen.queryByRole('button', { name: 'Показать ещё' })).not.toBeInTheDocument();
  });
});

it('adds the year only when it is not the current one', () => {
  const now = new Date('2027-01-05T09:00:00Z');
  expect(formatDateTime('2026-12-24T21:30:00Z', 'Europe/Moscow', now)).toBe('25 декабря 2026 г., 00:30');
  expect(formatDateTime('2027-01-04T21:30:00Z', 'Asia/Bishkek', now)).toBe('5 января, 03:30');
});
