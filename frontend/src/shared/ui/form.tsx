import { useId, type ButtonHTMLAttributes, type InputHTMLAttributes } from 'react';

interface TextFieldProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'id'> {
  label: string;
  error?: string;
  hint?: string;
}

/**
 * Label, input and error message, connected for screen readers:
 * aria-invalid marks the field, aria-describedby reads the message aloud.
 */
export function TextField({ label, error, hint, className = '', ...input }: TextFieldProps) {
  const id = useId();
  const messageId = `${id}-message`;
  const message = error ?? hint;

  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1 block text-sm font-medium text-slate-700">
        {label}
      </label>
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={message ? messageId : undefined}
        className={`w-full rounded-lg border px-3 py-2 text-slate-900 focus-visible:outline-2 focus-visible:outline-offset-1 ${
          error
            ? 'border-red-400 focus-visible:outline-red-600'
            : 'border-slate-300 focus-visible:outline-indigo-600'
        }`}
        {...input}
      />
      {message && (
        <p id={messageId} className={`mt-1 text-sm ${error ? 'text-red-700' : 'text-slate-500'}`}>
          {message}
        </p>
      )}
    </div>
  );
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary';
  busy?: boolean;
  busyText?: string;
}

export function Button({ variant = 'primary', busy = false, busyText, children, className = '', disabled, ...rest }: ButtonProps) {
  const style =
    variant === 'primary'
      ? 'bg-indigo-600 text-white hover:bg-indigo-700 focus-visible:outline-indigo-600'
      : 'border border-slate-300 bg-white text-slate-700 hover:bg-slate-50 focus-visible:outline-slate-600';
  return (
    <button
      type="button"
      disabled={disabled || busy}
      aria-busy={busy || undefined}
      className={`rounded-lg px-4 py-2 text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-2 disabled:cursor-not-allowed disabled:opacity-60 ${style} ${className}`}
      {...rest}
    >
      {busy && busyText ? busyText : children}
    </button>
  );
}

/** A message for the whole form, e.g. "Неверный email или пароль." */
export function FormError({ message }: { message?: string }) {
  if (!message) {
    return null;
  }
  return (
    <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">
      {message}
    </p>
  );
}
