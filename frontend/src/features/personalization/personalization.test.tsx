import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { annaProfile, jsonResponse, renderWithClient, topics } from '../../test/utils';
import { NewsTile } from '../news/NewsTile';
import { ProfileTile } from '../profile/ProfileTile';
import type { FeedbackValue } from './personalizationApi';
import { PersonalizationTile } from './PersonalizationTile';
import { signed } from './texts';

const SPORT = { code: 'SPORT', name: 'Спорт' };
const TECH = { code: 'TECH', name: 'Технологии и медиа' };

/** Remembers marks and interests, and sorts with a simplified formula, like the real backend. */
function fakeBackend(options: { minor?: boolean; failMarks?: boolean } = {}) {
  let interests = ['SPORT'];
  const marks = new Map<number, FeedbackValue>();
  const articles = [
    { id: 1, title: 'Матч', topic: SPORT },
    { id: 2, title: 'Турнир', topic: SPORT },
    { id: 3, title: 'Робот', topic: TECH },
  ];
  const weight = (code: string) =>
    articles
      .filter((one) => one.topic.code === code && marks.has(one.id))
      .reduce((sum, one) => sum + (marks.get(one.id) === 'LIKE' ? 10 : -15), 0);

  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const path = String(input);
    const method = init?.method ?? 'GET';
    if (path === '/api/auth/csrf') return jsonResponse({ token: 'test-token' });
    if (path === '/api/topics') return jsonResponse(topics);
    if (path === '/api/profile') {
      interests = JSON.parse(String(init?.body)).interests;
      return jsonResponse({ ...annaProfile, interests });
    }
    if (path === '/api/news') {
      const ranked = articles
        .map((one) => {
          const signals = {
            interest: interests.includes(one.topic.code) ? 40 : 0,
            topicWeight: weight(one.topic.code),
            freshness: 20,
            feedback: marks.get(one.id) === 'DISLIKE' ? -50 : 0,
            ageRule: options.minor ? -30 : 0,
          };
          return {
            ...one,
            description: '',
            url: `https://example.org/${one.id}`,
            sourceName: 'Lenta.ru',
            publishedAt: '2026-06-15T06:30:00Z',
            feedback: marks.get(one.id) ?? null,
            signals,
            score: Object.values(signals).reduce((a, b) => a + b),
          };
        })
        .sort((a, b) => b.score - a.score || a.id - b.id);
      return jsonResponse({ demo: false, updatedAt: '2026-06-15T09:00:00Z', articles: ranked, sources: [] });
    }
    if (path === '/api/personalization') {
      if (method === 'DELETE') {
        marks.clear();
        return new Response(null, { status: 204 });
      }
      const values = [...marks.values()];
      return jsonResponse({
        interests: topics.filter((topic) => interests.includes(topic.code)),
        topics: [SPORT, TECH]
          .map((topic) => {
            const own = articles.filter((one) => one.topic === topic).map((one) => marks.get(one.id));
            return {
              topic,
              weight: weight(topic.code),
              likes: own.filter((value) => value === 'LIKE').length,
              dislikes: own.filter((value) => value === 'DISLIKE').length,
            };
          })
          .filter((one) => one.likes + one.dislikes > 0),
        likes: values.filter((value) => value === 'LIKE').length,
        dislikes: values.filter((value) => value === 'DISLIKE').length,
      });
    }
    const id = Number(path.match(/^\/api\/news\/(\d+)\/feedback$/)?.[1]);
    if (id) {
      if (options.failMarks) return jsonResponse({ detail: 'База данных недоступна. Попробуйте позже.' }, 503);
      const { topic } = articles.find((one) => one.id === id)!;
      const weightBefore = weight(topic.code);
      if (method === 'PUT') marks.set(id, JSON.parse(String(init?.body)).value);
      else marks.delete(id);
      return jsonResponse({ topic, weightBefore, weightAfter: weight(topic.code) });
    }
    throw new Error(`Unexpected request in test: ${method} ${path}`);
  });
  vi.stubGlobal('fetch', fetchMock);
}

function renderTiles() {
  renderWithClient(
    <>
      <NewsTile timeZone="Europe/Moscow" />
      <PersonalizationTile />
      <ProfileTile profile={annaProfile} />
    </>,
  );
}

const news = () => within(screen.getByRole('region', { name: 'Новости' }));
const panel = () => within(screen.getByRole('region', { name: 'Подстройка новостей' }));
const order = () => news().getAllByRole('link').map((link) => link.textContent?.split(' ')[0]);
const button = (name: string) => news().getByRole('button', { name });

describe('personal news', () => {
  it('explains every article with points', async () => {
    fakeBackend();
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });
    expect(order()).toEqual(['Матч', 'Турнир', 'Робот']);

    const [first, , last] = news().getAllByRole('listitem');
    expect(within(first!).getByText('Почему эта новость?')).toBeInTheDocument();
    expect(within(first!).getByText('Тема «Спорт» есть в ваших интересах').nextSibling).toHaveTextContent('+40');
    expect(within(first!).getByText('Всего баллов').nextSibling).toHaveTextContent('+60');
    expect(within(first!).queryByText(/меньше 18/)).not.toBeInTheDocument();
    expect(within(last!).getByText('Темы «Технологии и медиа» нет в ваших интересах').nextSibling).toHaveTextContent('0');
  });

  it('a dislike changes the order, the panel and says what happened; undo returns it', async () => {
    fakeBackend();
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });

    fireEvent.click(button('Не интересно: Матч'));

    expect(await news().findByText('Спорт: 0 → −15. Порядок новостей обновлён.')).toBeInTheDocument();
    expect(order()).toEqual(['Турнир', 'Робот', 'Матч']);
    expect(button('Не интересно: Матч')).toHaveAttribute('aria-pressed', 'true');
    expect(news().getByText('Вы отметили эту новость «Не интересно»').nextSibling).toHaveTextContent('−50');
    expect(await panel().findByText('Интересно: 0, не интересно: 1')).toBeInTheDocument();
    expect(panel().getByText('−15')).toBeInTheDocument();

    fireEvent.click(button('Отменить'));

    await waitFor(() => expect(order()).toEqual(['Матч', 'Турнир', 'Робот']));
    expect(button('Не интересно: Матч')).toHaveAttribute('aria-pressed', 'false');
    expect(news().getByText(/Спорт: −15 → 0/)).toBeInTheDocument();
  });

  it('undo after replacing a mark returns the previous mark; a second click removes it', async () => {
    fakeBackend();
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });
    fireEvent.click(button('Интересно: Матч'));
    await news().findByText(/Спорт: 0 → \+10/);
    fireEvent.click(button('Не интересно: Матч'));
    await news().findByText(/Спорт: \+10 → −15/);

    fireEvent.click(button('Отменить'));
    await news().findByText(/Спорт: −15 → \+10/);
    expect(button('Интересно: Матч')).toHaveAttribute('aria-pressed', 'true');

    fireEvent.click(button('Интересно: Матч'));
    await news().findByText(/Спорт: \+10 → 0/);
    expect(button('Интересно: Матч')).toHaveAttribute('aria-pressed', 'false');
  });

  it('reset asks first, then forgets the marks but not the interests', async () => {
    fakeBackend();
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });
    expect(await panel().findByText(/Отметок пока нет/)).toBeInTheDocument();
    expect(panel().queryByRole('button', { name: 'Сбросить подстройку' })).not.toBeInTheDocument();
    fireEvent.click(button('Не интересно: Матч'));

    fireEvent.click(await panel().findByRole('button', { name: 'Сбросить подстройку' }));
    fireEvent.click(panel().getByRole('button', { name: 'Отмена' }));
    expect(panel().getByText('−15')).toBeInTheDocument();

    fireEvent.click(panel().getByRole('button', { name: 'Сбросить подстройку' }));
    fireEvent.click(panel().getByRole('button', { name: 'Сбросить' }));

    expect(await panel().findByText(/Отметки и веса удалены/)).toBeInTheDocument();
    await waitFor(() => expect(order()).toEqual(['Матч', 'Турнир', 'Робот']));
    expect(panel().getByText('Спорт')).toBeInTheDocument();
    // The old message about the deleted mark is gone.
    expect(news().queryByText(/→/)).not.toBeInTheDocument();
  });

  // Regression: an undone mark is "no mark", which looks the same after a reset.
  it('reset also removes the message about an undone mark', async () => {
    fakeBackend();
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });
    fireEvent.click(button('Интересно: Турнир'));
    await news().findByText(/Спорт: 0 → \+10/);
    fireEvent.click(button('Не интересно: Матч'));
    await news().findByText(/Спорт: \+10 → −5/);
    fireEvent.click(button('Отменить'));
    await news().findByText(/Спорт: −5 → \+10/);

    fireEvent.click(panel().getByRole('button', { name: 'Сбросить подстройку' }));
    fireEvent.click(panel().getByRole('button', { name: 'Сбросить' }));

    await waitFor(() => expect(news().queryByText(/→/)).not.toBeInTheDocument());
  });

  it('changing interests in the profile reorders the news', async () => {
    fakeBackend();
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });

    fireEvent.click(screen.getByRole('button', { name: 'Изменить' }));
    fireEvent.click(await screen.findByLabelText('Спорт'));
    fireEvent.click(screen.getByLabelText('Технологии и медиа'));
    fireEvent.click(screen.getByRole('button', { name: 'Сохранить' }));

    await waitFor(() => expect(order()).toEqual(['Робот', 'Матч', 'Турнир']));
    expect(await panel().findByText('Технологии и медиа')).toBeInTheDocument();
  });

  it('shows an error when the mark was not saved', async () => {
    fakeBackend({ failMarks: true });
    renderTiles();
    await news().findByRole('link', { name: /Матч/ });

    fireEvent.click(button('Интересно: Матч'));

    expect(await news().findByRole('alert')).toHaveTextContent('База данных недоступна');
    expect(button('Интересно: Матч')).toHaveAttribute('aria-pressed', 'false');
  });

  it('explains the age rule to a minor', async () => {
    fakeBackend({ minor: true });
    renderTiles();

    const [rule] = await news().findAllByText(/Вам меньше 18 лет/);
    expect(rule!.nextSibling).toHaveTextContent('−30');
  });
});

it('writes points with a sign', () => {
  expect([signed(10), signed(0), signed(-15)]).toEqual(['+10', '0', '−15']);
});
