import { useState } from 'react';
import { formatDateTime } from '../../shared/lib/dates';
import { Button } from '../../shared/ui/form';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { Tile } from '../../shared/ui/Tile';
import { useNews, type NewsArticle, type NewsResponse } from './newsApi';
import { newsTexts as t } from './texts';

const PAGE = 10;

/** Current news from all sources, with the state of each source (spec, section 9.3). */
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
          {!news.demo && t.alwaysCurrent} {!allFailed && news.updatedAt && t.updated(time(news.updatedAt))}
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

      {news.articles.length === 0 ? (
        !allFailed && <p className="text-sm text-slate-500">{t.empty}</p>
      ) : (
        <ul className="divide-y divide-slate-100">
          {news.articles.slice(0, shown).map((article) => (
            <ArticleRow key={article.id} article={article} time={time(article.publishedAt)} />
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

function ArticleRow({ article, time }: { article: NewsArticle; time: string }) {
  return (
    <li className="py-3 first:pt-0">
      <h3 className="font-medium break-words">
        {/* noreferrer: the publisher does not learn the address of our page. */}
        <a
          href={article.url}
          target="_blank"
          rel="noopener noreferrer"
          className="text-slate-900 hover:text-indigo-700 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
        >
          {article.title} <span className="sr-only">{t.newTab}</span>
        </a>
      </h3>
      {article.description && <p className="mt-1 text-sm break-words text-slate-600">{article.description}</p>}
      <p className="mt-1.5 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-slate-500">
        <span className="font-medium text-slate-700">{article.sourceName}</span>
        <span aria-hidden="true">·</span>
        <time dateTime={article.publishedAt}>{time}</time>
        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-slate-600">{article.topic.name}</span>
      </p>
    </li>
  );
}
