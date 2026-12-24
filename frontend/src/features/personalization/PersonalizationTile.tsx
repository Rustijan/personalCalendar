import { useState } from 'react';
import { Button, FormError } from '../../shared/ui/form';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { Tile } from '../../shared/ui/Tile';
import { usePersonalization, useResetPersonalization, type PersonalizationOverview } from './personalizationApi';
import { personalizationTexts as t, signed } from './texts';

/** What the program knows about the user's taste, and the reset button (spec, F12 and F13). */
export function PersonalizationTile() {
  const overview = usePersonalization();

  return (
    <Tile title={t.title}>
      <p className="mb-4 text-sm text-slate-500">{t.intro}</p>
      {overview.data ? (
        <OverviewContent overview={overview.data} />
      ) : overview.error ? (
        <ErrorState message={overview.error.message} onRetry={() => void overview.refetch()} />
      ) : (
        <LoadingState text={t.loading} />
      )}
    </Tile>
  );
}

function OverviewContent({ overview }: { overview: PersonalizationOverview }) {
  const [confirming, setConfirming] = useState(false);
  const reset = useResetPersonalization();
  const hasMarks = overview.topics.length > 0;

  return (
    <>
      <h3 className="mb-2 text-sm font-medium text-slate-700">{t.interests}</h3>
      <p className="text-sm text-slate-600">
        {overview.interests.length > 0 ? overview.interests.map((topic) => topic.name).join(', ') : t.noInterests}
      </p>

      <h3 className="mt-4 mb-2 text-sm font-medium text-slate-700">{t.learned}</h3>
      {hasMarks ? (
        <>
          <ul className="space-y-2">
            {overview.topics.map(({ topic, weight, likes, dislikes }) => (
              <li key={topic.code} className="text-sm">
                <span className="flex justify-between gap-3">
                  <span className="min-w-0 break-words">{topic.name}</span>
                  <span className={`font-semibold tabular-nums ${weight < 0 ? 'text-red-700' : weight > 0 ? 'text-emerald-700' : ''}`}>
                    {signed(weight)}
                  </span>
                </span>
                <span className="block text-xs text-slate-500">{t.topicMarks(likes, dislikes)}</span>
              </li>
            ))}
          </ul>
          <p className="mt-3 text-sm text-slate-600">{t.totalMarks(overview.likes, overview.dislikes)}</p>
        </>
      ) : (
        <p className="text-sm text-slate-500">{t.noMarks}</p>
      )}
      <p className="mt-2 text-xs text-slate-500">{t.rule}</p>

      {hasMarks && !confirming && (
        <Button
          variant="secondary"
          className="mt-4"
          onClick={() => {
            reset.reset();
            setConfirming(true);
          }}
        >
          {t.reset}
        </Button>
      )}
      {confirming && (
        <div className="mt-4 space-y-3 rounded-lg border border-slate-200 bg-slate-50 p-3">
          <p className="text-sm">{t.confirmReset}</p>
          <FormError message={reset.error?.message} />
          <div className="flex flex-wrap gap-2">
            <Button
              busy={reset.isPending}
              busyText={t.resetting}
              onClick={() => reset.mutate(undefined, { onSuccess: () => setConfirming(false) })}
            >
              {t.confirm}
            </Button>
            <Button variant="secondary" autoFocus disabled={reset.isPending} onClick={() => setConfirming(false)}>
              {t.cancel}
            </Button>
          </div>
        </div>
      )}
      {reset.isSuccess && !hasMarks && (
        <p role="status" className="mt-4 text-sm text-emerald-700">
          {t.resetDone}
        </p>
      )}
    </>
  );
}
