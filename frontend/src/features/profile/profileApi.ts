import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { newsOrderChanged } from '../personalization/personalizationApi';
import { ApiError, getJson, sendJson } from '../../shared/api/http';

/** Same fields as ProfileResponse.java. */
export interface Profile {
  name: string;
  birthDate: string;
  age: number;
  zodiac: {
    code: string;
    name: string;
    symbol: string;
    /** "MM-dd" */
    from: string;
    to: string;
  };
  timeZone: string;
  interests: string[];
}

export interface ProfileInput {
  name: string;
  birthDate: string;
  timeZone: string;
  interests: string[];
}

export interface Topic {
  code: string;
  name: string;
}

export const PROFILE_KEY = ['profile'] as const;

/** The profile, or null if the user has not filled it in yet (backend answers 404). */
export function useProfile() {
  return useQuery({
    queryKey: PROFILE_KEY,
    queryFn: async () => {
      try {
        return await getJson<Profile>('/api/profile');
      } catch (error) {
        if (error instanceof ApiError && error.status === 404) {
          return null;
        }
        throw error;
      }
    },
  });
}

export function useSaveProfile() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (input: ProfileInput) => sendJson<Profile>('PUT', '/api/profile', input),
    // The answer is the saved profile: put it straight into the cache.
    onSuccess: (profile) => {
      queryClient.setQueryData(PROFILE_KEY, profile);
      // Interests and age are part of the news order.
      newsOrderChanged(queryClient);
    },
  });
}

export function useTopics() {
  return useQuery({
    queryKey: ['topics'],
    queryFn: () => getJson<Topic[]>('/api/topics'),
    staleTime: Infinity,
  });
}
