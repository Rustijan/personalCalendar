import { authTexts } from '../auth/texts';
import { useLogout } from '../auth/authApi';
import { Button } from '../../shared/ui/form';
import { ProfileForm } from './ProfileForm';
import { profileTexts as t } from './texts';

/** Shown once, right after registration, until the profile is saved. */
export function ProfileSetupPage({ email }: { email: string }) {
  const logout = useLogout();

  return (
    <div className="min-h-screen bg-slate-50 px-4 py-10">
      <div className="mx-auto w-full max-w-xl">
        <div className="mb-4 flex items-center justify-between gap-3 text-sm text-slate-500">
          <span className="truncate">{email}</span>
          <Button variant="secondary" onClick={() => logout.mutate()} busy={logout.isPending} busyText={authTexts.logoutBusy}>
            {authTexts.logout}
          </Button>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h1 className="text-2xl font-bold text-slate-900">{t.setupTitle}</h1>
          <p className="mt-2 mb-6 text-slate-600">{t.setupIntro}</p>
          <ProfileForm submitLabel={t.create} />
        </div>
      </div>
    </div>
  );
}
