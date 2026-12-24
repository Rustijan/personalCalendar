import { useState } from 'react';
import { formatDateTime } from '../../shared/lib/dates';
import { Button } from '../../shared/ui/form';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { Tile } from '../../shared/ui/Tile';
import { ArticleRow } from './ArticleRow';
import { useFeedback, useNews, type NewsResponse } from './newsApi';
import { newsTexts as t } from './texts';

const PAGE = 10;

/** Current news in the user's personal order, with the state of each source (spec, section 9.3). */
export function NewsTile({ timeZone, className }: { timeZone: string; className?: string }) {
  const news = useNews();

  return (
    <Tile title={t.title} className={className}>
      {news.data ? (
        <NewsContent
          news={news.data}
          timeZone={timeZone}
          refreshing={news.isFetching}
          error={news.error?.message}
          onRefresh={() => void news.refetch()}
        />
      ) : news.error ? (
        <ErrorState message={news.error.message} onRetry={() => void news.refetch()} />
      ) : (
        <LoadingState text={t.loading} />
      )}
    </Tile>
  );
}

interface NewsContentProps {
  news: NewsResponse;
  timeZone: string;
  refreshing: boolean;
  /** Our own backend failed on the latest refresh; the shown news is from before. */
  error?: string;
  onRefresh: () => void;
}

function NewsContent({ news, timeZone, refreshing, error, onRefresh }: NewsContentProps) {
  const [shown, setShown] = useState(PAGE);
  const time = (instant: string) => formatDateTime(instant, timeZone);
  const feedback = useFeedback();
  const failed = news.sources.filter((source) => source.error !== null);
  const allFailed = failed.length > 0 && failed.length === news.sources.length;

  return (
    <>
      {news.demo && (
        <p className="mb-4 rounded-lg border border-amber-300 bg-amber-50 px-3 py-2 text-sm font-medium text-amber-900">
          {t.demo}
        </p>
      )}

      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-slate-500">
          {t.personalOrder} {!news.demo && t.alwaysCurrent} {!allFailed && news.updatedAt && t.updated(time(news.updatedAt))}
        </p>
        <Button variant="secondary" busy={refreshing} busyText={t.refreshing} onClick={onRefresh}>
          {t.refresh}
        </Button>
      </div>

      {error && <Notice lines={[error]} />}
      {failed.length > 0 && (
        <Notice
          lines={[
            ...(allFailed
              ? [news.updatedAt && news.articles.length > 0 ? t.allFailedSaved(time(news.updatedAt)) : t.allFailed]
              : []),
            ...failed.map((source) =>
              [
                t.sourceFailed(source.name, source.error ?? ''),
                source.lastSuccessAt && t.sourceLastSuccess(time(source.lastSuccessAt)),
              ]
                .filter(Boolean)
                .join(' '),
            ),
          ]}
        />
      )}

      <FeedbackMessage feedback={feedback} news={news} refreshing={refreshing} failed={error !== undefined} />

      {news.articles.length === 0 ? (
        !allFailed && <p className="text-sm text-slate-500">{t.empty}</p>
      ) : (
        <ul className="divide-y divide-slate-100">
          {news.articles.slice(0, shown).map((article) => (
            <ArticleRow
              key={article.id}
              article={article}
              time={time(article.publishedAt)}
              saving={feedback.isPending && feedback.variables.article.id === article.id}
              onMark={(value) => feedback.mutate({ article, value })}
            />
          ))}
        </ul>
      )}
      {news.articles.length > shown && (
        <Button variant="secondary" className="mt-4" onClick={() => setShown(shown + PAGE)}>
          {t.more}
        </Button>
      )}
    </>
  );
}

function Notice({ lines }: { lines: string[] }) {
  return (
    <div role="alert" className="mb-4 space-y-1 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">
      {lines.map((line) => (
        <p key={line}>{line}</p>
      ))}
    </div>
  );
}

interface FeedbackMessageProps {
  feedback: ReturnType<typeof useFeedback>;
  news: NewsResponse;
  refreshing: boolean;
  /** The list could not be loaded again, so its order is still the old one. */
  failed: boolean;
}

/**
 * What the latest mark changed, with «Отменить»: a disliked article moves far
 * down, where its own button is hard to find. Sticky, because the user may be
 * in the middle of a long list.
 */
function FeedbackMessage({ feedback, news, refreshing, failed }: FeedbackMessageProps) {
  if (feedback.error) {
    return <Notice lines={[feedback.error.message]} />;
  }
  const { data: result, variables: input } = feedback;
  // After a reset the mark and the weight are gone, and a message about them
  // would be wrong. Until the new list arrives, its weights are the old ones.
  const article = news.articles.find((one) => one.id === input?.article.id);
  const stillTrue =
    article?.feedback === input?.value &&
    (refreshing || failed || article?.signals.topicWeight === result?.weightAfter);

  return (
    <div role="status" className="sticky top-2 z-10">
      {input && result && stillTrue && (
        <div className="mb-4 flex flex-wrap items-center justify-between gap-x-3 gap-y-1 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-900 shadow-sm">
          <p>
            {t.weightChanged(result.topic.name, result.weightBefore, result.weightAfter)}{' '}
            {refreshing ? t.reordering : !failed && t.reordered}
          </p>
          <button
            type="button"
            // input.article is the article as it was before the mark.
            onClick={() => feedback.mutate({ article: { ...input.article, feedback: input.value }, value: input.article.feedback })}
            className="rounded font-medium underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-emerald-700"
          >
            {t.undo}
          </button>
        </div>
      )}
    </div>
  );
}
