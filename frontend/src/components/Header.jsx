import { useState, useRef, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Network, LogOut, User as UserIcon, ChevronDown, ArrowUpCircle } from 'lucide-react';
import { useAuthStore } from '../store/authStore';
import { profileAPI } from '../services/api';
import toast from 'react-hot-toast';
import NotificationBell from './NotificationBell';
import ThemeToggle from './ThemeToggle';

const ROLE_NAV = {
  admin: [
    { to: '/admin/dashboard', label: 'Dashboard' },
    { to: '/admin/users', label: 'Users' },
    { to: '/admin/approvals', label: 'Approvals' },
  ],
  user: [
    { to: '/user/graphs', label: 'My Graphs' },
    { to: '/user/graphs/new', label: 'Create' },
    { to: '/user/history', label: 'History' },
  ],
  contributor: [
    { to: '/user/algorithms', label: 'My Algorithms' },
    { to: '/user/algorithms/new', label: 'Submit New' },
  ],
};

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
}

export default function Header() {
  const { user, logout } = useAuthStore();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const menuRef = useRef(null);

  useEffect(() => {
    function onClick(e) {
      if (menuRef.current && !menuRef.current.contains(e.target)) setOpen(false);
    }
    document.addEventListener('mousedown', onClick);
    return () => document.removeEventListener('mousedown', onClick);
  }, []);

  const links = user ? ROLE_NAV[user.role] || [] : [];

  function handleLogout() {
    logout();
    navigate('/login', { replace: true });
  }

  return (
    <header className="sticky top-0 z-30 border-b border-edge bg-night-surface/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <div className="flex items-center gap-8">
          <Link to="/" className="flex items-center gap-2">
            <Network className="h-7 w-7 text-accent" />
            <span className="text-lg font-bold text-ink">GraphGen Studio</span>
          </Link>

          {links.length > 0 && (
            <nav className="hidden gap-1 md:flex">
              {links.map((l) => (
                <Link
                  key={l.to}
                  to={l.to}
                  className="rounded-lg px-3 py-2 text-sm text-ink-soft transition-colors hover:bg-night-elevated hover:text-ink"
                >
                  {l.label}
                </Link>
              ))}
            </nav>
          )}
        </div>

        {user ? (
          <div className="flex items-center gap-2">
            <NotificationBell />
            <ThemeToggle />
            <div className="relative" ref={menuRef}>
            <button
              type="button"
              onClick={() => setOpen((v) => !v)}
              className="flex items-center gap-2 rounded-full border border-edge bg-night-elevated py-1 pl-1 pr-2 transition-colors hover:border-accent"
              aria-haspopup="menu"
              aria-expanded={open}
            >
              <span className="relative flex h-8 w-8 items-center justify-center rounded-full bg-accent text-sm font-semibold text-white">
                {initials(user.name)}
                <span className="absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-night-surface bg-success" />
              </span>
              <ChevronDown className="h-4 w-4 text-ink-soft" />
            </button>

            {open && (
              <div
                role="menu"
                className="absolute right-0 mt-2 w-56 overflow-hidden rounded-card border border-edge bg-night-surface shadow-2xl"
              >
                <div className="border-b border-edge px-4 py-3">
                  <p className="truncate text-sm font-medium text-ink">{user.name}</p>
                  <p className="truncate text-xs text-ink-soft">{user.email}</p>
                  <p className="mt-1 inline-block rounded-full bg-night-elevated px-2 py-0.5 text-xs capitalize text-accent">
                    {user.role}
                  </p>
                </div>
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => navigate('/user/profile')}
                  className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-ink-soft transition-colors hover:bg-night-elevated hover:text-ink"
                >
                  <UserIcon className="h-4 w-4" />
                  Profile
                </button>
                {user.role === 'user' && (
                  <button
                    type="button"
                    role="menuitem"
                    onClick={async () => {
                      setOpen(false);
                      const reason = window.prompt('Why do you want to become a contributor?');
                      if (!reason) return;
                      try {
                        await profileAPI.requestUpgrade({ reason });
                        toast.success('Upgrade request sent to admin');
                      } catch (err) {
                        toast.error(err?.response?.data?.message || 'Request failed');
                      }
                    }}
                    className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-ink-soft transition-colors hover:bg-night-elevated hover:text-ink"
                  >
                    <ArrowUpCircle className="h-4 w-4" />
                    Become Contributor
                  </button>
                )}
                <button
                  type="button"
                  role="menuitem"
                  onClick={handleLogout}
                  className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-danger transition-colors hover:bg-night-elevated"
                >
                  <LogOut className="h-4 w-4" />
                  Log out
                </button>
              </div>
            )}
          </div>
          </div>
        ) : (
          <div className="flex items-center gap-2">
            <ThemeToggle />
            <Link
              to="/login"
              className="rounded-btn bg-accent px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-accent/90"
            >
              Login
            </Link>
          </div>
        )}
      </div>
    </header>
  );
}
