import { signed } from '../personalization/texts';
import type { FeedbackValue } from '../personalization/personalizationApi';
import type { NewsArticle } from './newsApi';
import { newsTexts as t } from './texts';

interface ArticleRowProps {
  article: NewsArticle;
  time: string;
  /** A mark of this article is being saved. */
  saving: boolean;
  /** null removes the mark. */
  onMark: (value: FeedbackValue | null) => void;
}

export function ArticleRow({ article, time, saving, onMark }: ArticleRowProps) {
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
      <div className="mt-2 flex flex-wrap items-start gap-2">
        {(['LIKE', 'DISLIKE'] as const).map((value) => {
          const pressed = article.feedback === value;
          return (
            <button
              key={value}
              type="button"
              aria-pressed={pressed}
              aria-label={`${t.marks[value]}: ${article.title}`}
              disabled={saving}
              onClick={() => onMark(pressed ? null : value)}
              className={`rounded-full border px-3 py-1 text-xs font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600 disabled:opacity-60 ${
                pressed
                  ? 'border-indigo-600 bg-indigo-600 text-white'
                  : 'border-slate-300 bg-white text-slate-700 hover:border-slate-400'
              }`}
            >
              {t.marks[value]}
            </button>
          );
        })}
        <Explanation article={article} />
      </div>
    </li>
  );
}

/** Every signal with its points. The last two are shown only when they apply. */
function Explanation({ article }: { article: NewsArticle }) {
  const { signals, topic } = article;
  const rows: [string, number][] = [
    [signals.interest > 0 ? t.why.interest(topic.name) : t.why.noInterest(topic.name), signals.interest],
    [t.why.topicWeight(topic.name), signals.topicWeight],
    [t.why.freshness, signals.freshness],
  ];
  if (signals.feedback !== 0) rows.push([t.why.feedback, signals.feedback]);
  if (signals.ageRule !== 0) rows.push([t.why.ageRule, signals.ageRule]);

  return (
    <details className="min-w-0 text-xs text-slate-600 open:basis-full">
      <summary className="cursor-pointer rounded py-1 text-indigo-700 hover:underline focus-visible:outline-2 focus-visible:outline-indigo-600">
        {t.why.question}
      </summary>
      <dl className="mt-1 grid max-w-md grid-cols-[1fr_auto] gap-x-4 gap-y-1 rounded-lg bg-slate-50 p-3">
        {rows.map(([label, points]) => (
          <div key={label} className="contents">
            <dt>{label}</dt>
            <dd className="text-right tabular-nums">{signed(points)}</dd>
          </div>
        ))}
        <div className="contents font-semibold text-slate-900">
          <dt>{t.why.total}</dt>
          <dd className="text-right tabular-nums">{signed(article.score)}</dd>
        </div>
      </dl>
    </details>
  );
}
