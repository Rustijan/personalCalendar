import { useState } from 'react';
import { formatDayMonth, formatLongDate } from '../../shared/lib/dates';
import { plural, YEARS } from '../../shared/lib/plural';
import { Button } from '../../shared/ui/form';
import { Tile } from '../../shared/ui/Tile';
import { ProfileForm } from './ProfileForm';
import { useTopics, type Profile } from './profileApi';
import { profileTexts as t } from './texts';

/** Profile summary on the dashboard; «Изменить» opens the same form in place. */
export function ProfileTile({ profile }: { profile: Profile }) {
  const [editing, setEditing] = useState(false);
  const [savedNotice, setSavedNotice] = useState(false);
  const topics = useTopics();
  const topicName = (code: string) => topics.data?.find((topic) => topic.code === code)?.name ?? code;

  if (editing) {
    return (
      <Tile title={t.tileTitle}>
        <ProfileForm
          initial={profile}
          submitLabel={t.save}
          onCancel={() => setEditing(false)}
          onSaved={() => {
            setEditing(false);
            setSavedNotice(true);
          }}
        />
      </Tile>
    );
  }

  const { zodiac } = profile;
  return (
    <Tile title={t.tileTitle}>
      <p className="text-xl font-semibold text-slate-900">{profile.name}</p>
      <dl className="mt-3 grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
        <dt className="text-slate-500">{t.birthDate}</dt>
        <dd>{formatLongDate(profile.birthDate)}</dd>
        <dt className="text-slate-500">{t.age}</dt>
        <dd>{plural(profile.age, YEARS)}</dd>
        <dt className="text-slate-500">{t.zodiac}</dt>
        <dd>
          <span aria-hidden="true">{zodiac.symbol} </span>
          {zodiac.name}{' '}
          <span className="text-slate-500">
            ({formatDayMonth(zodiac.from)} – {formatDayMonth(zodiac.to)})
          </span>
        </dd>
      </dl>

      <h3 className="mt-4 mb-2 text-sm font-medium text-slate-700">{t.interests}</h3>
      {profile.interests.length === 0 ? (
        <p className="text-sm text-slate-500">{t.noInterests}</p>
      ) : (
        <ul className="flex flex-wrap gap-2">
          {profile.interests.map((code) => (
            <li key={code} className="rounded-full bg-indigo-50 px-3 py-1 text-sm text-indigo-800">
              {topicName(code)}
            </li>
          ))}
        </ul>
      )}

      <div className="mt-5 flex items-center gap-3">
        <Button
          variant="secondary"
          onClick={() => {
            setSavedNotice(false);
            setEditing(true);
          }}
        >
          {t.edit}
        </Button>
        {savedNotice && (
          <p role="status" className="text-sm text-emerald-700">
            {t.saved}
          </p>
        )}
      </div>
    </Tile>
  );
}
