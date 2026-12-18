/**
 * Loading and error states shared by all tiles, so they look and behave
 * the same everywhere (assignment: show loading, empty and error states).
 */

export function LoadingState({ text = 'Загрузка…' }: { text?: string }) {
  return (
    <p role="status" className="flex items-center gap-2 text-slate-500">
      <span
        aria-hidden="true"
        className="size-4 animate-spin rounded-full border-2 border-slate-300 border-t-slate-600"
      />
      {text}
    </p>
  );
}

interface ErrorStateProps {
  message: string;
  onRetry?: () => void;
}

export function ErrorState({ message, onRetry }: ErrorStateProps) {
  return (
    <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-red-800">
      <p>{message}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="mt-3 rounded-lg bg-red-700 px-3 py-1.5 text-sm font-medium text-white hover:bg-red-800 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-700"
        >
          Повторить
        </button>
      )}
    </div>
  );
}
