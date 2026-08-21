import React, { useState, useRef, useEffect } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { LayoutDashboard, PlusCircle, History, GitCompareArrows, Network, LogOut, User as UserIcon, ListChecks, ArrowUpCircle } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import NotificationBell from '../../components/NotificationBell';

const BASE_NAV = [
  { to: '/user/graphs', label: 'My Graphs', icon: LayoutDashboard, end: false },
  { to: '/user/graphs/new', label: 'Create New', icon: PlusCircle, end: true },
  { to: '/user/history', label: 'History', icon: History, end: true },
  { to: '/user/compare', label: 'Compare', icon: GitCompareArrows, end: true },
];

const CONTRIBUTOR_NAV = [
  { to: '/user/algorithms', label: 'My Algorithms', icon: ListChecks, end: false },
  { to: '/user/algorithms/new', label: 'Submit Algorithm', icon: PlusCircle, end: true },
];

function navFor(role) {
  if (role === 'contributor' || role === 'admin') {
    return [...BASE_NAV, ...CONTRIBUTOR_NAV];
  }
  return [...BASE_NAV, { to: '/user/change-role', label: 'Become Contributor', icon: ArrowUpCircle, end: true }];
}

const ROLE_BADGE = {
  user: 'bg-blue-100 text-blue-700',
  contributor: 'bg-teal-100 text-teal-700',
  admin: 'bg-purple-100 text-purple-700',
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

const UserLayout = () => {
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

  function handleLogout() {
    logout();
    navigate('/login', { replace: true });
  }

  return (
    <div className="min-h-screen bg-gray-50">
      <header className="h-16 bg-white border-b flex items-center justify-between px-8 sticky top-0 z-30">
        <div className="flex items-center gap-8">
          <div className="flex items-center gap-2">
            <Network className="w-7 h-7 text-primary-600" />
            <span className="text-lg font-bold text-gray-900">GraphGen</span>
          </div>
          <nav className="flex items-center gap-1">
            {navFor(user?.role).map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) =>
                  `flex items-center gap-2 px-3 py-2 rounded-lg font-medium transition-colors ${
                    isActive
                      ? 'bg-primary-100 text-primary-700'
                      : 'text-gray-600 hover:bg-surface-container-high'
                  }`
                }
              >
                <item.icon className="w-4 h-4" />
                {item.label}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="flex items-center gap-3">
          <NotificationBell />
          <div className="relative" ref={menuRef}>
          <button
            type="button"
            onClick={() => setOpen((v) => !v)}
            className="flex items-center gap-2 rounded-full border border-surface-variant py-1 pl-1 pr-2 transition-colors hover:border-primary-400"
            aria-haspopup="menu"
            aria-expanded={open}
          >
            <span className="relative flex h-8 w-8 items-center justify-center rounded-full bg-primary-600 text-sm font-semibold text-white">
              {initials(user?.name)}
              <span className="absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-white bg-green-500" />
            </span>
            <span className="text-sm font-medium text-gray-700">{user?.name || 'User'}</span>
          </button>

          {open && (
            <div
              role="menu"
              className="absolute right-0 mt-2 w-52 overflow-hidden rounded-xl border border-surface-variant bg-white shadow-xl"
            >
              <div className="border-b border-surface-variant px-4 py-3">
                <p className="truncate text-sm font-medium text-gray-900">{user?.name}</p>
                <p className="truncate text-xs text-gray-400">{user?.email}</p>
                <p className={`mt-1 inline-block rounded-full px-2 py-0.5 text-xs capitalize ${ROLE_BADGE[user?.role] || ROLE_BADGE.user}`}>
                  {user?.role}
                </p>
              </div>
              <button
                type="button"
                role="menuitem"
                onClick={() => navigate('/user/profile')}
                className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-gray-600 transition-colors hover:bg-surface-container-high"
              >
                <UserIcon className="h-4 w-4" />
                Profile
              </button>
              <button
                type="button"
                role="menuitem"
                onClick={handleLogout}
                className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-red-600 transition-colors hover:bg-surface-container-high"
              >
                <LogOut className="h-4 w-4" />
                Log out
              </button>
            </div>
          )}
          </div>
        </div>
      </header>

      <main className="p-8">
        <Outlet />
      </main>
    </div>
  );
};

export default UserLayout;
