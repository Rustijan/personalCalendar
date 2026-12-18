import { fireEvent, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { jsonResponse, mockBackend, renderWithClient } from '../../test/utils';
import { AuthPage } from './AuthPage';

function fill(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

describe('AuthPage', () => {
  it('checks the fields in the browser before sending anything', () => {
    const fetchMock = mockBackend({});
    renderWithClient(<AuthPage />);

    fill('Email', 'not-an-email');
    fireEvent.click(screen.getByRole('button', { name: 'Войти' }));

    expect(screen.getByText('Введите email в формате name@example.ru.')).toBeInTheDocument();
    expect(screen.getByText('Введите пароль.')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('shows the server message when the password is wrong', async () => {
    const fetchMock = mockBackend({
      'POST /api/auth/login': jsonResponse({ detail: 'Неверный email или пароль.' }, 401),
    });
    renderWithClient(<AuthPage />);

    fill('Email', 'anna@example.ru');
    fill('Пароль', 'wrong-password');
    fireEvent.click(screen.getByRole('button', { name: 'Войти' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Неверный email или пароль.');
    // Login is sent as a form, with the CSRF token in a header.
    const [, init] = fetchMock.mock.calls.find(([url]) => url === '/api/auth/login')!;
    expect(init?.body).toBe('email=anna%40example.ru&password=wrong-password');
    expect((init?.headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('test-token');
  });

  it('registration shows a taken email under the email field', async () => {
    mockBackend({
      'POST /api/auth/register': jsonResponse(
        {
          detail: 'Этот email уже зарегистрирован. Войдите или используйте другой.',
          errors: { email: 'Этот email уже зарегистрирован. Войдите или используйте другой.' },
        },
        409,
      ),
    });
    renderWithClient(<AuthPage />);

    fireEvent.click(screen.getByRole('tab', { name: 'Регистрация' }));
    fill('Email', 'anna@example.ru');
    fill('Пароль', 'secret-password-1');
    fireEvent.click(screen.getByRole('button', { name: 'Создать аккаунт' }));

    const emailInput = screen.getByLabelText('Email');
    expect(await screen.findByText(/уже зарегистрирован/)).toBeInTheDocument();
    expect(emailInput).toHaveAttribute('aria-invalid', 'true');
  });

  it('registration requires at least 8 characters', () => {
    mockBackend({});
    renderWithClient(<AuthPage />);

    fireEvent.click(screen.getByRole('tab', { name: 'Регистрация' }));
    fill('Email', 'anna@example.ru');
    fill('Пароль', 'short');
    fireEvent.click(screen.getByRole('button', { name: 'Создать аккаунт' }));

    expect(screen.getByText('Пароль должен быть не короче 8 символов.')).toBeInTheDocument();
  });
});
