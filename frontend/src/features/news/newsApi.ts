import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getJson, sendJson } from '../../shared/api/http';
import {
  NEWS_KEY,
  newsOrderChanged,
  type FeedbackResult,
  type FeedbackValue,
} from '../personalization/personalizationApi';

/** Same fields as NewsResponse.java. Times are UTC, e.g. "2026-12-24T09:00:00Z". */
export interface NewsArticle {
  id: number;
  title: string;
  description: string;
  url: string;
  sourceName: string;
  topic: { code: string; name: string };
  publishedAt: string;
  feedback: FeedbackValue | null;
  /** Sum of the signals; the list is sorted by it. */
  score: number;
  signals: { interest: number; topicWeight: number; freshness: number; feedback: number; ageRule: number };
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
    queryKey: NEWS_KEY,
    queryFn: () => getJson<NewsResponse>('/api/news'),
    refetchInterval: FIFTEEN_MINUTES,
  });
}

export interface FeedbackInput {
  article: NewsArticle;
  /** null removes the mark. */
  value: FeedbackValue | null;
}

export function useFeedback() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ article, value }: FeedbackInput) => {
      const path = `/api/news/${article.id}/feedback`;
      return value ? sendJson<FeedbackResult>('PUT', path, { value }) : sendJson<FeedbackResult>('DELETE', path);
    },
    onSuccess: (_, { article, value }) => {
      // The button changes at once. The order and points are the backend's
      // job, so the list is then loaded again.
      queryClient.setQueryData<NewsResponse>(NEWS_KEY, (news) =>
        news && {
          ...news,
          articles: news.articles.map((one) => (one.id === article.id ? { ...one, feedback: value } : one)),
        },
      );
      newsOrderChanged(queryClient);
    },
  });
}
