import { useLogout } from '../features/auth/authApi';
import { authTexts } from '../features/auth/texts';
import { ProfileTile } from '../features/profile/ProfileTile';
import type { Profile } from '../features/profile/profileApi';
import { SystemStatusTile } from '../features/system/SystemStatusTile';
import { Button } from '../shared/ui/form';
import { Tile } from '../shared/ui/Tile';

/** Tiles that later phases will replace with real features. */
const upcoming = [
  { title: 'Календарь и привычки', phase: 3, wide: false },
  { title: 'Установка и гороскоп', phase: 6, wide: false },
  { title: 'Новости', phase: 4, wide: true },
  { title: 'Таро и кубик', phase: 6, wide: false },
];

/**
 * The personal dashboard. Grid: one column on phones, two on tablets,
 * three on wide screens. News will take two columns.
 */
export function Dashboard({ email, profile }: { email: string; profile: Profile }) {
  const logout = useLogout();

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-4 sm:px-6">
          <div className="min-w-0">
            <h1 className="text-2xl font-bold">Личный календарь</h1>
            <p className="truncate text-sm text-slate-500">
              Здравствуйте, {profile.name} · {email}
            </p>
          </div>
          <Button
            variant="secondary"
            onClick={() => logout.mutate()}
            busy={logout.isPending}
            busyText={authTexts.logoutBusy}
          >
            {authTexts.logout}
          </Button>
        </div>
      </header>

      <main className="mx-auto grid max-w-6xl gap-4 px-4 py-6 sm:grid-cols-2 sm:px-6 lg:grid-cols-3">
        <ProfileTile profile={profile} />
        {upcoming.map(({ title, phase, wide }) => (
          <Tile
            key={title}
            title={title}
            badge={`Этап ${phase}`}
            className={`border-dashed bg-slate-50 shadow-none ${wide ? 'sm:col-span-2' : ''}`}
          >
            <p className="text-sm text-slate-500">Этот блок появится на этапе {phase}.</p>
          </Tile>
        ))}
        <SystemStatusTile />
      </main>
    </div>
  );
}
