import { fireEvent, screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { annaProfile, jsonResponse, mockBackend, renderWithClient, topics } from '../../test/utils';
import { ProfileForm, validateProfile } from './ProfileForm';

describe('validateProfile', () => {
  const today = '2026-06-15';
  const valid = { name: 'Анна', birthDate: '1990-07-23', timeZone: 'Europe/Moscow', interests: [] };

  it('accepts a normal profile and today as a birth date', () => {
    expect(validateProfile(valid, today)).toEqual({});
    expect(validateProfile({ ...valid, birthDate: today }, today)).toEqual({});
  });

  it('rejects a future date, a date over 120 years ago and an empty name', () => {
    expect(validateProfile({ ...valid, birthDate: '2026-06-16' }, today).birthDate).toBe(
      'Дата рождения не может быть в будущем.',
    );
    expect(validateProfile({ ...valid, birthDate: '1906-06-14' }, today).birthDate).toContain('120 лет');
    expect(validateProfile({ ...valid, birthDate: '1906-06-15' }, today)).toEqual({});
    expect(validateProfile({ ...valid, name: '   ' }, today).name).toBe('Введите имя.');
  });
});

describe('ProfileForm', () => {
  it('sends name, date, browser time zone and chosen interests', async () => {
    const fetchMock = mockBackend({
      'GET /api/topics': jsonResponse(topics),
      'PUT /api/profile': jsonResponse(annaProfile),
    });
    renderWithClient(<ProfileForm submitLabel="Продолжить" />);

    fireEvent.change(screen.getByLabelText('Имя'), { target: { value: ' Анна ' } });
    fireEvent.change(screen.getByLabelText('Дата рождения'), { target: { value: '1990-07-23' } });
    fireEvent.click(await screen.findByLabelText('Спорт'));
    fireEvent.click(screen.getByRole('button', { name: 'Продолжить' }));

    await waitFor(() => expect(fetchMock.mock.calls.some(([url]) => url === '/api/profile')).toBe(true));
    const [, init] = fetchMock.mock.calls.find(([url]) => url === '/api/profile')!;
    expect(JSON.parse(String(init?.body))).toEqual({
      name: 'Анна',
      birthDate: '1990-07-23',
      timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone,
      interests: ['SPORT'],
    });
  });

  it('shows the server message under the birth date field', async () => {
    mockBackend({
      'GET /api/topics': jsonResponse(topics),
      'PUT /api/profile': jsonResponse(
        { detail: 'Проверьте поля формы.', errors: { birthDate: 'Сообщение сервера о дате.' } },
        400,
      ),
    });
    renderWithClient(<ProfileForm submitLabel="Продолжить" />);

    fireEvent.change(screen.getByLabelText('Имя'), { target: { value: 'Анна' } });
    fireEvent.change(screen.getByLabelText('Дата рождения'), { target: { value: '1990-07-23' } });
    fireEvent.click(screen.getByRole('button', { name: 'Продолжить' }));

    expect(await screen.findByText('Сообщение сервера о дате.')).toBeInTheDocument();
    expect(screen.getByLabelText('Дата рождения')).toHaveAttribute('aria-invalid', 'true');
  });
});
