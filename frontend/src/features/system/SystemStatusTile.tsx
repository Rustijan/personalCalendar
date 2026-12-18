import { Tile } from '../../shared/ui/Tile';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { useSystemStatus } from './systemApi';

const timeFormat = new Intl.DateTimeFormat('ru-RU', {
  dateStyle: 'long',
  timeStyle: 'medium',
});

/** Phase 1 check: browser → Spring Boot → PostgreSQL. */
export function SystemStatusTile() {
  const { data, error, isPending, refetch, isFetching } = useSystemStatus();

  return (
    <Tile title="Проверка связи" badge="Служебное">
      {isPending ? (
        <LoadingState text="Проверяем сервер и базу данных…" />
      ) : error ? (
        <ErrorState message={error.message} onRetry={() => void refetch()} />
      ) : (
        <>
          <p className="mb-4 font-medium text-emerald-700">Всё работает: сервер и база данных отвечают.</p>
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
            <dt className="text-slate-500">База данных</dt>
            <dd>{data.database}</dd>
            <dt className="text-slate-500">Версия схемы</dt>
            <dd>{data.schemaVersion}</dd>
            <dt className="text-slate-500">Тем новостей</dt>
            <dd>{data.topicCount}</dd>
            <dt className="text-slate-500">Время сервера</dt>
            <dd>{timeFormat.format(new Date(data.serverTime))}</dd>
          </dl>
          <button
            type="button"
            onClick={() => void refetch()}
            disabled={isFetching}
            className="mt-4 rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-slate-600 disabled:opacity-50"
          >
            {isFetching ? 'Проверяем…' : 'Проверить ещё раз'}
          </button>
        </>
      )}
    </Tile>
  );
}
