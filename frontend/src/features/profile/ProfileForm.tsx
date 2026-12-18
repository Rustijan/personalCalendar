import { useState, type FormEvent } from 'react';
import { ApiError } from '../../shared/api/http';
import { browserTimeZone, shiftYears, todayIso } from '../../shared/lib/dates';
import { Button, FormError, TextField } from '../../shared/ui/form';
import { ErrorState, LoadingState } from '../../shared/ui/states';
import { useSaveProfile, useTopics, type Profile, type ProfileInput } from './profileApi';
import { profileTexts as t } from './texts';

interface FieldErrors {
  name?: string;
  birthDate?: string;
  interests?: string;
}

/**
 * Same rules as BirthDateRules.java and ProfileRequest.java, checked in the
 * browser first. The backend checks again: it never trusts the browser.
 */
export function validateProfile(input: ProfileInput, today: string = todayIso()): FieldErrors {
  const errors: FieldErrors = {};
  const name = input.name.trim();
  if (!name) {
    errors.name = t.nameRequired;
  } else if (name.length > 50) {
    errors.name = t.nameTooLong;
  }
  // ISO dates "YYYY-MM-DD" compare correctly as strings.
  if (!input.birthDate) {
    errors.birthDate = t.birthDateRequired;
  } else if (input.birthDate > today) {
    errors.birthDate = t.birthDateFuture;
  } else if (input.birthDate < shiftYears(today, -120)) {
    errors.birthDate = t.birthDateTooOld;
  }
  return errors;
}

interface ProfileFormProps {
  /** Existing profile when editing; undefined for the first setup. */
  initial?: Profile;
  submitLabel: string;
  onSaved?: (profile: Profile) => void;
  onCancel?: () => void;
}

export function ProfileForm({ initial, submitLabel, onSaved, onCancel }: ProfileFormProps) {
  const [name, setName] = useState(initial?.name ?? '');
  const [birthDate, setBirthDate] = useState(initial?.birthDate ?? '');
  const [interests, setInterests] = useState<string[]>(initial?.interests ?? []);
  const [clientErrors, setClientErrors] = useState<FieldErrors>({});

  const topics = useTopics();
  const save = useSaveProfile();

  const serverError = save.error instanceof ApiError ? save.error : undefined;
  const fieldErrors: FieldErrors = { ...serverError?.fieldErrors, ...clientErrors };
  const formError =
    serverError && Object.keys(serverError.fieldErrors).length === 0
      ? serverError.message
      : serverError?.fieldErrors.timeZone;

  const today = todayIso();

  function toggleInterest(code: string) {
    setInterests((current) => (current.includes(code) ? current.filter((c) => c !== code) : [...current, code]));
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    const input: ProfileInput = { name: name.trim(), birthDate, timeZone: browserTimeZone(), interests };
    const errors = validateProfile(input, today);
    setClientErrors(errors);
    if (Object.keys(errors).length === 0) {
      save.mutate(input, { onSuccess: onSaved });
    }
  }

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-5">
      <FormError message={formError} />
      <TextField
        label={t.name}
        autoComplete="given-name"
        maxLength={50}
        value={name}
        onChange={(event) => setName(event.target.value)}
        error={fieldErrors.name}
      />
      <TextField
        label={t.birthDate}
        type="date"
        autoComplete="bday"
        min={shiftYears(today, -120)}
        max={today}
        value={birthDate}
        onChange={(event) => setBirthDate(event.target.value)}
        error={fieldErrors.birthDate}
      />

      <fieldset aria-describedby="interests-hint">
        <legend className="mb-1 text-sm font-medium text-slate-700">{t.interests}</legend>
        <p id="interests-hint" className="mb-3 text-sm text-slate-500">
          {t.interestsHint}
        </p>
        {topics.isPending ? (
          <LoadingState />
        ) : topics.error ? (
          <ErrorState message={t.topicsError} onRetry={() => void topics.refetch()} />
        ) : (
          <div className="flex flex-wrap gap-2">
            {topics.data.map((topic) => {
              const checked = interests.includes(topic.code);
              return (
                <label
                  key={topic.code}
                  className={`cursor-pointer rounded-full border px-3 py-1.5 text-sm select-none has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-indigo-600 ${
                    checked
                      ? 'border-indigo-600 bg-indigo-600 text-white'
                      : 'border-slate-300 bg-white text-slate-700 hover:border-slate-400'
                  }`}
                >
                  <input
                    type="checkbox"
                    className="sr-only"
                    checked={checked}
                    onChange={() => toggleInterest(topic.code)}
                  />
                  {topic.name}
                </label>
              );
            })}
          </div>
        )}
        {fieldErrors.interests && <p className="mt-2 text-sm text-red-700">{fieldErrors.interests}</p>}
      </fieldset>

      <div className="flex flex-wrap gap-3">
        <Button type="submit" busy={save.isPending} busyText={t.saving}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button variant="secondary" onClick={onCancel} disabled={save.isPending}>
            {t.cancel}
          </Button>
        )}
      </div>
    </form>
  );
}
