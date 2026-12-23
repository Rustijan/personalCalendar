import { useQuery } from '@tanstack/react-query';
import { getJson } from '../../shared/api/http';

/** Same fields as NewsResponse.java. Times are UTC, e.g. "2026-12-24T09:00:00Z". */
export interface NewsArticle {
  id: number;
  title: string;
  description: string;
  url: string;
  sourceName: string;
  topic: { code: string; name: string };
  publishedAt: string;
}

export interface NewsSource {
  name: string;
  lastSuccessAt: string | null;
  lastErrorAt: string | null;
  /** Why the latest attempt failed; null if it succeeded. */
  error: string | null;
}

export interface NewsResponse {
  /** Saved sample headlines instead of live news. */
  demo: boolean;
  updatedAt: string | null;
  articles: NewsArticle[];
  sources: NewsSource[];
}

const FIFTEEN_MINUTES = 15 * 60 * 1000;

/** The backend asks the sources at most every 15 minutes, so more often is useless. */
export function useNews() {
  return useQuery({
    queryKey: ['news'],
    queryFn: () => getJson<NewsResponse>('/api/news'),
    refetchInterval: FIFTEEN_MINUTES,
  });
}
