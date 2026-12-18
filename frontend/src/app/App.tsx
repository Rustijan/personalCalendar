import { SystemStatusTile } from '../features/system/SystemStatusTile';
import { Tile } from '../shared/ui/Tile';

/** Tiles that later phases will replace with real features. */
const upcoming = [
  { title: 'Профиль', phase: 2 },
  { title: 'Календарь и привычки', phase: 3 },
  { title: 'Новости', phase: 4 },
  { title: 'Установка и гороскоп', phase: 6 },
  { title: 'Таро и кубик', phase: 6 },
];

export function App() {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto max-w-6xl px-4 py-5 sm:px-6">
          <h1 className="text-2xl font-bold">Личный календарь</h1>
          <p className="text-sm text-slate-500">Привычки, новости и развлечения на одной странице</p>
        </div>
      </header>

      <main className="mx-auto grid max-w-6xl gap-4 px-4 py-6 sm:grid-cols-2 sm:px-6 lg:grid-cols-3">
        <SystemStatusTile />
        {upcoming.map(({ title, phase }) => (
          <Tile key={title} title={title} badge={`Этап ${phase}`} className="border-dashed bg-slate-50 shadow-none">
            <p className="text-sm text-slate-500">Этот блок появится на этапе {phase}.</p>
          </Tile>
        ))}
      </main>
    </div>
  );
}
