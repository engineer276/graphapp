import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { User, Mail, Shield, Circle, ArrowUpCircle, Code, Save, Loader2, CheckCircle, XCircle, Clock } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuthStore } from '../store/authStore';
import { profileAPI } from '../services/api';
import NotificationBell from '../components/NotificationBell';

const ROLE_STYLES = {
  admin: 'bg-purple-900/40 text-purple-300 border-purple-700/50',
  contributor: 'bg-blue-900/40 text-blue-300 border-blue-700/50',
  user: 'bg-emerald-900/40 text-emerald-300 border-emerald-700/50',
};

const STATUS_ICONS = {
  active: <CheckCircle className="h-3.5 w-3.5 text-green-400" />,
  inactive: <XCircle className="h-3.5 w-3.5 text-red-400" />,
  suspended: <Clock className="h-3.5 w-3.5 text-yellow-400" />,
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
    <div className="min-h-screen bg-[#0B0E14]">
      <header className="border-b border-[#1E2330] bg-[#0B0E14]/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-2xl items-center justify-between px-4">
          <h1 className="text-lg font-semibold text-[#E8EDF5]">Profile</h1>
          <div className="[&_button]:text-gray-400 [&_button]:hover:text-gray-100 [&_button]:hover:bg-white/10">
            <NotificationBell />
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-2xl px-4 py-8">
        {/* User info card */}
        <div className="rounded-xl border border-[#1E2330] bg-[#11161E] p-6">
          <div className="flex items-center gap-4">
            <span className="flex h-16 w-16 items-center justify-center rounded-full bg-[#6366F1]/20 text-2xl font-bold text-[#818CF8]">
              {(user?.name || '?').charAt(0).toUpperCase()}
            </span>
            <div>
              <h2 className="text-xl font-semibold text-[#E8EDF5]">{user?.name || 'User'}</h2>
              <p className="text-sm text-[#6B7280]">{user?.email}</p>
            </div>
          </div>
        </div>

        {/* Profile form */}
        <div className="mt-6 rounded-xl border border-[#1E2330] bg-[#11161E] p-6">
          <h3 className="mb-4 text-sm font-semibold uppercase tracking-wider text-[#6B7280]">Account Details</h3>

          <div className="space-y-4">
            {/* Display name */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-[#9CA3AF]">
                <User className="h-4 w-4" />
                Display Name
              </label>
              <input
                type="text"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                className="w-full rounded-lg border border-[#1E2330] bg-[#0B0E14] px-3 py-2.5 text-sm text-[#E8EDF5] placeholder-[#6B7280] outline-none transition-colors focus:border-[#6366F1] focus:ring-1 focus:ring-[#6366F1]/50"
                placeholder="Your display name"
              />
            </div>

            {/* Email (read-only) */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-[#9CA3AF]">
                <Mail className="h-4 w-4" />
                Email
              </label>
              <input
                type="email"
                value={user?.email || ''}
                readOnly
                className="w-full rounded-lg border border-[#1E2330] bg-[#0B0E14]/50 px-3 py-2.5 text-sm text-[#6B7280] outline-none"
              />
            </div>

            {/* Role */}
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-[#9CA3AF]">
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
              <label className="mb-1.5 flex items-center gap-1.5 text-sm font-medium text-[#9CA3AF]">
                <Circle className="h-4 w-4" />
                Status
              </label>
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[#0B0E14] px-3 py-1 text-xs font-medium text-[#9CA3AF]">
                {STATUS_ICONS[user?.status] || <CheckCircle className="h-3.5 w-3.5 text-green-400" />}
                {user?.status || 'active'}
              </span>
            </div>
          </div>

          {/* Save button */}
          <button
            type="button"
            onClick={handleSave}
            disabled={saving}
            className="mt-6 flex w-full items-center justify-center gap-2 rounded-lg bg-[#6366F1] px-4 py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#4F46E5] disabled:cursor-not-allowed disabled:opacity-50"
          >
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            {saving ? 'Saving...' : 'Save Changes'}
          </button>
        </div>

        {/* Role-specific actions */}
        <div className="mt-6 rounded-xl border border-[#1E2330] bg-[#11161E] p-6">
          <h3 className="mb-4 text-sm font-semibold uppercase tracking-wider text-[#6B7280]">Actions</h3>

          {user?.role === 'user' && (
            <button
              type="button"
              onClick={() => navigate('/user/change-role')}
              className="flex w-full items-center gap-3 rounded-lg border border-[#1E2330] bg-[#0B0E14] px-4 py-3 text-left text-sm text-[#E8EDF5] transition-colors hover:border-[#6366F1]/50"
            >
              <ArrowUpCircle className="h-5 w-5 text-[#6366F1]" />
              <div>
                <p className="font-medium">Become Contributor</p>
                <p className="text-xs text-[#6B7280]">Submit and manage your own algorithms</p>
              </div>
            </button>
          )}

          {user?.role === 'contributor' && (
            <button
              type="button"
              onClick={() => navigate('/contributor/algorithms')}
              className="flex w-full items-center gap-3 rounded-lg border border-[#1E2330] bg-[#0B0E14] px-4 py-3 text-left text-sm text-[#E8EDF5] transition-colors hover:border-[#6366F1]/50"
            >
              <Code className="h-5 w-5 text-[#6366F1]" />
              <div>
                <p className="font-medium">My Submitted Algorithms</p>
                <p className="text-xs text-[#6B7280]">View and manage your algorithm submissions</p>
              </div>
            </button>
          )}
        </div>
      </main>
    </div>
  );
}
