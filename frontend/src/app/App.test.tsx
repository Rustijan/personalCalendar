import { fireEvent, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { annaProfile, jsonResponse, mockBackend, renderWithClient, topics } from '../test/utils';
import { App } from './App';

const statusOk = jsonResponse({ database: 'PostgreSQL 18.7', schemaVersion: '2', topicCount: 10, serverTime: '2026-06-15T09:00:00Z' });

describe('App chooses the screen from the server', () => {
  it('not logged in → login screen', async () => {
    mockBackend({ 'GET /api/auth/me': jsonResponse({ detail: 'Войдите в аккаунт.' }, 401) });
    renderWithClient(<App />);

    expect(await screen.findByRole('button', { name: 'Войти' })).toBeInTheDocument();
  });

  // Regression: the screen once stayed on the login form after a successful login.
  it('a successful login switches to the dashboard', async () => {
    mockBackend({
      'GET /api/auth/me': jsonResponse({ detail: 'Войдите в аккаунт.' }, 401),
      'POST /api/auth/login': jsonResponse({ email: 'anna@example.ru' }),
      'GET /api/profile': jsonResponse(annaProfile),
      'GET /api/topics': jsonResponse(topics),
      'GET /api/system/status': statusOk,
    });
    renderWithClient(<App />);

    fireEvent.change(await screen.findByLabelText('Email'), { target: { value: 'anna@example.ru' } });
    fireEvent.change(screen.getByLabelText('Пароль'), { target: { value: 'secret-password-1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Войти' }));

    expect(await screen.findByText('Здравствуйте, Анна · anna@example.ru')).toBeInTheDocument();
  });

  it('logging out returns to the login screen', async () => {
    mockBackend({
      'GET /api/auth/me': jsonResponse({ email: 'anna@example.ru' }),
      'GET /api/profile': jsonResponse(annaProfile),
      'GET /api/topics': jsonResponse(topics),
      'GET /api/system/status': statusOk,
      'POST /api/auth/logout': new Response(null, { status: 204 }),
    });
    renderWithClient(<App />);

    fireEvent.click(await screen.findByRole('button', { name: 'Выйти' }));

    expect(await screen.findByRole('button', { name: 'Войти' })).toBeInTheDocument();
  });

  it('logged in without a profile → profile setup', async () => {
    mockBackend({
      'GET /api/auth/me': jsonResponse({ email: 'anna@example.ru' }),
      'GET /api/profile': jsonResponse({ detail: 'Профиль ещё не заполнен.' }, 404),
      'GET /api/topics': jsonResponse(topics),
    });
    renderWithClient(<App />);

    expect(await screen.findByRole('heading', { name: 'Расскажите о себе' })).toBeInTheDocument();
  });

  it('logged in with a profile → dashboard with age and zodiac', async () => {
    mockBackend({
      'GET /api/auth/me': jsonResponse({ email: 'anna@example.ru' }),
      'GET /api/profile': jsonResponse(annaProfile),
      'GET /api/topics': jsonResponse(topics),
      'GET /api/system/status': statusOk,
    });
    renderWithClient(<App />);

    expect(await screen.findByText('Здравствуйте, Анна · anna@example.ru')).toBeInTheDocument();
    expect(screen.getByText('21 год')).toBeInTheDocument();
    expect(screen.getByText(/Лев/)).toHaveTextContent('Лев (23 июля – 22 августа)');
    expect(await screen.findByText('Спорт')).toBeInTheDocument();
  });
});
