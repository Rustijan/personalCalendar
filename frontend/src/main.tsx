import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './app/App';
import { switchUser } from './features/auth/authApi';
import { ApiError } from './shared/api/http';
import './index.css';

/**
 * If any request answers 401, the session has ended (expired, or logged out
 * in another tab). Forget all data and show the login screen.
 */
function onError(error: unknown) {
  if (error instanceof ApiError && error.status === 401) {
    switchUser(queryClient, null);
  }
}

// TanStack Query keeps server data, remembers loading and error states,
// and reloads data when it is marked as outdated.
// No automatic retries: an error is shown at once, and every error state
// has its own «Повторить» button.
const queryClient: QueryClient = new QueryClient({
  queryCache: new QueryCache({ onError }),
  mutationCache: new MutationCache({ onError }),
  defaultOptions: {
    queries: { retry: false, refetchOnWindowFocus: false },
  },
});

const root = document.getElementById('root');
if (!root) {
  throw new Error('Element #root is missing from index.html');
}

createRoot(root).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <App />
    </QueryClientProvider>
  </StrictMode>,
);
