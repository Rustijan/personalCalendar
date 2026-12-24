import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query';
import { getJson, sendJson } from '../../shared/api/http';

export type FeedbackValue = 'LIKE' | 'DISLIKE';

interface Topic {
  code: string;
  name: string;
}

/** Same fields as the records in PersonalizationDtos.java. */
export interface FeedbackResult {
  topic: Topic;
  weightBefore: number;
  weightAfter: number;
}

export interface PersonalizationOverview {
  interests: Topic[];
  /** Topics with at least one mark. */
  topics: { topic: Topic; weight: number; likes: number; dislikes: number }[];
  likes: number;
  dislikes: number;
}

export const NEWS_KEY = ['news'] as const;
const OVERVIEW_KEY = ['personalization'] as const;

/** Call after anything that changes the news order: interests, marks, reset. */
export function newsOrderChanged(queryClient: QueryClient) {
  void queryClient.invalidateQueries({ queryKey: NEWS_KEY });
  void queryClient.invalidateQueries({ queryKey: OVERVIEW_KEY });
}

export function usePersonalization() {
  return useQuery({
    queryKey: OVERVIEW_KEY,
    queryFn: () => getJson<PersonalizationOverview>('/api/personalization'),
  });
}

export function useResetPersonalization() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => sendJson<void>('DELETE', '/api/personalization'),
    onSuccess: () => newsOrderChanged(queryClient),
  });
}
