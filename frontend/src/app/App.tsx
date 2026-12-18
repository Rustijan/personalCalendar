import type { ReactNode } from 'react';
import { AuthPage } from '../features/auth/AuthPage';
import { useMe } from '../features/auth/authApi';
import { ProfileSetupPage } from '../features/profile/ProfileSetupPage';
import { useProfile } from '../features/profile/profileApi';
import { ErrorState, LoadingState } from '../shared/ui/states';
import { Dashboard } from './Dashboard';

/**
 * Chooses the screen from the server's answers, not from anything stored in
 * the browser, so a reload always shows the right one:
 * not logged in → login; no profile yet → setup; otherwise the dashboard.
 */
export function App() {
  const me = useMe();

  if (me.isPending) {
    return <FullPage><LoadingState /></FullPage>;
  }
  if (me.error) {
    return <FullPage><ErrorState message={me.error.message} onRetry={() => void me.refetch()} /></FullPage>;
  }
  if (!me.data) {
    return <AuthPage />;
  }
  return <LoggedIn email={me.data.email} />;
}

function LoggedIn({ email }: { email: string }) {
  const profile = useProfile();

  if (profile.isPending) {
    return <FullPage><LoadingState text="Загружаем профиль…" /></FullPage>;
  }
  if (profile.error) {
    return <FullPage><ErrorState message={profile.error.message} onRetry={() => void profile.refetch()} /></FullPage>;
  }
  if (!profile.data) {
    return <ProfileSetupPage email={email} />;
  }
  return <Dashboard email={email} profile={profile.data} />;
}

function FullPage({ children }: { children: ReactNode }) {
  return <div className="flex min-h-screen items-center justify-center bg-slate-50 p-6">{children}</div>;
}
