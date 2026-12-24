import { useState } from 'react';
import { useLogout } from '../features/auth/authApi';
import { authTexts } from '../features/auth/texts';
import { CalendarTile } from '../features/calendar/CalendarTile';
import { monthOf } from '../features/calendar/month';
import { useSelectedDay } from '../features/calendar/selectedDay';
import { HabitHistoryTile } from '../features/habits/HabitHistoryTile';
import { HabitsTile } from '../features/habits/HabitsTile';
import { NewsTile } from '../features/news/NewsTile';
import { PersonalizationTile } from '../features/personalization/PersonalizationTile';
import { ProfileTile } from '../features/profile/ProfileTile';
import type { Profile } from '../features/profile/profileApi';
import { SystemStatusTile } from '../features/system/SystemStatusTile';
import { todayInZone } from '../shared/lib/dates';
import { Button } from '../shared/ui/form';
import { Tile } from '../shared/ui/Tile';

/** A tile that phase 6 will replace with a real feature. */
function UpcomingTile({ title }: { title: string }) {
  return (
    <Tile title={title} badge="Этап 6" className="self-start border-dashed bg-slate-50 shadow-none">
      <p className="text-sm text-slate-500">Этот блок появится на этапе 6.</p>
    </Tile>
  );
}

/**
 * The personal dashboard. Grid: one column on phones, two on tablets,
 * three on wide screens. News takes two columns.
 */
export function Dashboard({ email, profile }: { email: string; profile: Profile }) {
  const logout = useLogout();
  const today = todayInZone(profile.timeZone);
  const [day, selectDay] = useSelectedDay(today);
  // The arrows show another month without changing the selected day. The choice
  // is valid only for that day: after a new day is selected, its month is shown.
  const [browsed, setBrowsed] = useState({ day, month: monthOf(day) });
  const month = browsed.day === day ? browsed.month : monthOf(day);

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
        <CalendarTile
          today={today}
          selectedDay={day}
          month={month}
          onSelectDay={(next) => {
            selectDay(next);
            setBrowsed({ day: next, month: monthOf(next) });
          }}
          onMonthChange={(next) => setBrowsed({ day, month: next })}
        />
        <HabitsTile day={day} today={today} />
        <ProfileTile profile={profile} />
        <HabitHistoryTile month={month} className="sm:col-span-2" />
        <UpcomingTile title="Установка и гороскоп" />
        {/* One narrow column, so the panel stays next to the long news list. */}
        <div className="space-y-4 sm:col-span-2 lg:col-span-1">
          <UpcomingTile title="Таро и кубик" />
          <PersonalizationTile />
          <SystemStatusTile />
        </div>
        <NewsTile timeZone={profile.timeZone} className="self-start sm:col-span-2" />
      </main>
    </div>
  );
}
