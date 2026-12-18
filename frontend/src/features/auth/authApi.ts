import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query';
import { ApiError, getJson, sendForm, sendJson } from '../../shared/api/http';

export interface Account {
  email: string;
}

export interface Credentials {
  email: string;
  password: string;
}

export const ME_KEY = ['me'] as const;

/**
 * Called when the logged-in user changes (login, logout, expired session).
 * Removes every other user's data, then stores who is logged in now.
 *
 * Not queryClient.clear(): that would also remove the "me" entry the screen
 * is subscribed to, and the screen would never see the new value.
 */
export function switchUser(queryClient: QueryClient, account: Account | null) {
  queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== ME_KEY[0] });
  queryClient.setQueryData(ME_KEY, account);
}

/**
 * Who is logged in: an Account, or null when not logged in.
 * A 401 is a normal answer here, not an error.
 */
export function useMe() {
  return useQuery({
    queryKey: ME_KEY,
    queryFn: async () => {
      try {
        return await getJson<Account>('/api/auth/me');
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
          return null;
        }
        throw error;
      }
    },
    staleTime: Infinity,
  });
}

function login(credentials: Credentials) {
  return sendForm<Account>('/api/auth/login', { email: credentials.email, password: credentials.password });
}

export function useLogin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: login,
    // Data of a previous user must never be shown to the next one.
    onSuccess: (account) => switchUser(queryClient, account),
  });
}

/** Creates the account, then logs in through the normal login (one login path). */
export function useRegister() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (credentials: Credentials) => {
      await sendJson<Account>('POST', '/api/auth/register', credentials);
      return login(credentials);
    },
    onSuccess: (account) => switchUser(queryClient, account),
  });
}

export function useLogout() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => sendJson<void>('POST', '/api/auth/logout'),
    // Even if the request failed, forget everything on this page.
    onSettled: () => switchUser(queryClient, null),
  });
}
