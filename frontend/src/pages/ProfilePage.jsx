import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { User, Mail, Shield, Circle, ArrowUpCircle, Code, Save, Loader2, CheckCircle, XCircle, Clock } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuthStore } from '../store/authStore';
import { profileAPI } from '../services/api';
import NotificationBell from '../components/NotificationBell';

const ROLE_STYLES = {
  admin: 'bg-admin/15 text-admin border-admin/50',
  contributor: 'bg-accent-teal/15 text-accent-teal border-accent-teal/50',
  user: 'bg-success/15 text-success border-success/50',
};

const STATUS_ICONS = {
  active: <CheckCircle className="h-3.5 w-3.5 text-success" />,
  inactive: <XCircle className="h-3.5 w-3.5 text-danger" />,
  suspended: <Clock className="h-3.5 w-3.5 text-warning" />,
};

export default function ProfilePage() {
  const { user } = useAuthStore();
  const navigate = useNavigate();
  const [displayName, setDisplayName] = useState(user?.name || '');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (user?.name) setDisplayName(user.name);
  }, [user?.name]);

  async function handleSave() {
    if (!displayName.trim()) {
      toast.error('Display name cannot be empty');
      return;
    }
    setSaving(true);
    try {
      await profileAPI.update({ displayName: displayName.trim() });
      const updated = { ...user, name: displayName.trim() };
      useAuthStore.setState({ user: updated });
      localStorage.setItem('graphgen_user', JSON.stringify(updated));
      toast.success('Profile updated');
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Failed to update profile');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="min-h-screen bg-night">
      <header className="border-b border-edge bg-night/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-2xl items-center justify-between px-4">
          <h1 className="text-lg font-semibold text-ink">Profile</h1>
          <div className="[&_button]:text-ink-soft [&_button]:hover:text-ink [&_button]:hover:bg-night-elevated">
            <NotificationBell />
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-2xl px-4 py-8">
        {/* User info card */}
        <div className="rounded-xl border border-edge bg-night-surface p-6">
          <div className="flex items-center gap-4">
            <span className="flex h-16 w-16 items-center justify-center rounded-full bg-accent/15 text-2xl font-bold text-accent">
              {(user?.name || '?').charAt(0).toUpperCase()}
            </span>
            <div>
              <h2 className="text-xl font-semibold text-ink">{user?.name || 'User'}</h2>
              <p className="text-sm text-ink-muted">{user?.email}</p>
            </div>
          </div>
        </div>

        {/* Profile form */}
        <div className="mt-6 rounded-xl border border-edge bg-night-surface p-6">
          <h3 className="mb-4 text-sm font-semibold uppercase tracking-wider text-ink-muted">Account Details</h3>

          <div className="space-y-4">
            {/* Display name */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-ink-soft">
                <User className="h-4 w-4" />
                Display Name
              </label>
              <input
                type="text"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                className="input-field text-sm"
                placeholder="Your display name"
              />
            </div>

            {/* Email (read-only) */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-ink-soft">
                <Mail className="h-4 w-4" />
                Email
              </label>
              <input
                type="email"
                value={user?.email || ''}
                readOnly
                className="w-full rounded-lg border border-edge bg-night/50 px-3 py-2.5 text-sm text-ink-muted outline-none"
              />
            </div>

            {/* Role */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-ink-soft">
                <Shield className="h-4 w-4" />
                Role
              </label>
              <span
                className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-medium ${
                  ROLE_STYLES[user?.role] || ROLE_STYLES.user
                }`}
              >
                {user?.role || 'user'}
              </span>
            </div>

            {/* Status */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-ink-soft">
                <Circle className="h-4 w-4" />
                Status
              </label>
              <span className="inline-flex items-center gap-1.5 rounded-full bg-night px-3 py-1 text-xs font-medium text-ink-soft">
                {STATUS_ICONS[(user?.status || '').toLowerCase()] || <CheckCircle className="h-3.5 w-3.5 text-green-400" />}
                {user?.status || 'active'}
              </span>
            </div>
          </div>

          {/* Save button */}
          <button
            type="button"
            onClick={handleSave}
            disabled={saving}
            className="mt-6 flex w-full items-center justify-center gap-2 rounded-lg bg-accent px-4 py-2.5 text-sm font-medium text-white transition-colors hover:bg-accent/90 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            {saving ? 'Saving...' : 'Save Changes'}
          </button>
        </div>

        {/* Role-specific actions */}
        <div className="mt-6 rounded-xl border border-edge bg-night-surface p-6">
          <h3 className="mb-4 text-sm font-semibold uppercase tracking-wider text-ink-muted">Actions</h3>

          {user?.role === 'user' && (
            <button
              type="button"
              onClick={() => navigate('/user/change-role')}
              className="flex w-full items-center gap-3 rounded-lg border border-edge bg-night px-4 py-3 text-left text-sm text-ink transition-colors hover:border-accent/50"
            >
              <ArrowUpCircle className="h-5 w-5 text-accent" />
              <div>
                <p className="font-medium">Become Contributor</p>
              <p className="text-xs text-ink-muted">Submit and manage your own algorithms</p>
              </div>
            </button>
          )}

          {user?.role === 'contributor' && (
            <button
              type="button"
              onClick={() => navigate('/user/algorithms')}
              className="flex w-full items-center gap-3 rounded-lg border border-edge bg-night px-4 py-3 text-left text-sm text-ink transition-colors hover:border-accent/50"
            >
              <Code className="h-5 w-5 text-accent" />
              <div>
                <p className="font-medium">My Submitted Algorithms</p>
              <p className="text-xs text-ink-muted">View and manage your algorithm submissions</p>
              </div>
            </button>
          )}
        </div>
      </main>
    </div>
  );
}
