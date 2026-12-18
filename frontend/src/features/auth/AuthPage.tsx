import { useState, type FormEvent } from 'react';
import { ApiError } from '../../shared/api/http';
import { Button, FormError, TextField } from '../../shared/ui/form';
import { useLogin, useRegister } from './authApi';
import { authTexts as t } from './texts';

type Mode = 'login' | 'register';

interface FieldErrors {
  email?: string;
  password?: string;
}

/** Same rules as the backend, checked first in the browser for a faster answer. */
function validate(email: string, password: string, mode: Mode): FieldErrors {
  const errors: FieldErrors = {};
  if (!email.trim()) {
    errors.email = t.emailRequired;
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
    errors.email = t.emailInvalid;
  }
  if (!password) {
    errors.password = t.passwordRequired;
  } else if (mode === 'register' && password.length < 8) {
    errors.password = t.passwordShort;
  }
  return errors;
}

/** Login and registration on one screen, switched by tabs. */
export function AuthPage() {
  const [mode, setMode] = useState<Mode>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [clientErrors, setClientErrors] = useState<FieldErrors>({});

  const login = useLogin();
  const register = useRegister();
  const action = mode === 'login' ? login : register;

  const serverError = action.error instanceof ApiError ? action.error : undefined;
  const fieldErrors: FieldErrors = { ...serverError?.fieldErrors, ...clientErrors };
  // Field messages are shown under the fields; anything else at the top.
  const formError = serverError && Object.keys(serverError.fieldErrors).length === 0 ? serverError.message : undefined;

  function switchMode(next: Mode) {
    setMode(next);
    setClientErrors({});
    login.reset();
    register.reset();
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    const errors = validate(email, password, mode);
    setClientErrors(errors);
    if (Object.keys(errors).length === 0) {
      action.mutate({ email: email.trim(), password });
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 py-10">
      <div className="w-full max-w-md">
        <header className="mb-6 text-center">
          <h1 className="text-3xl font-bold text-slate-900">{t.appTitle}</h1>
          <p className="mt-1 text-slate-500">{t.appSubtitle}</p>
        </header>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div role="tablist" aria-label={t.appTitle} className="mb-6 grid grid-cols-2 rounded-lg bg-slate-100 p-1">
            {(['login', 'register'] as const).map((tab) => (
              <button
                key={tab}
                type="button"
                role="tab"
                aria-selected={mode === tab}
                onClick={() => switchMode(tab)}
                className={`rounded-md py-2 text-sm font-medium focus-visible:outline-2 focus-visible:outline-indigo-600 ${
                  mode === tab ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                {tab === 'login' ? t.loginTab : t.registerTab}
              </button>
            ))}
          </div>

          <form onSubmit={onSubmit} noValidate className="space-y-4">
            <FormError message={formError} />
            <TextField
              label={t.email}
              type="email"
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              error={fieldErrors.email}
            />
            <TextField
              label={t.password}
              type="password"
              autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              error={fieldErrors.password}
              hint={mode === 'register' ? t.passwordHint : undefined}
            />
            <Button
              type="submit"
              className="w-full"
              busy={action.isPending}
              busyText={mode === 'login' ? t.loginBusy : t.registerBusy}
            >
              {mode === 'login' ? t.loginButton : t.registerButton}
            </Button>
          </form>

          <p className="mt-4 text-center text-sm text-slate-600">
            {mode === 'login' ? t.noAccount : t.haveAccount}{' '}
            <button
              type="button"
              onClick={() => switchMode(mode === 'login' ? 'register' : 'login')}
              className="font-medium text-indigo-700 underline-offset-2 hover:underline focus-visible:outline-2 focus-visible:outline-indigo-600"
            >
              {mode === 'login' ? t.toRegister : t.toLogin}
            </button>
          </p>
        </div>
      </div>
    </div>
  );
}
