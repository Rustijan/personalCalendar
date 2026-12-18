import type { ReactNode } from 'react';

interface TileProps {
  title: string;
  /** Short label in the corner, e.g. «Развлечение». */
  badge?: string;
  className?: string;
  children: ReactNode;
}

/** The card every dashboard block is built from. */
export function Tile({ title, badge, className = '', children }: TileProps) {
  return (
    <section
      aria-label={title}
      className={`rounded-2xl border border-slate-200 bg-white p-5 shadow-sm ${className}`}
    >
      <header className="mb-4 flex items-center justify-between gap-3">
        <h2 className="text-lg font-semibold text-slate-900">{title}</h2>
        {badge && (
          <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600">
            {badge}
          </span>
        )}
      </header>
      {children}
    </section>
  );
}
