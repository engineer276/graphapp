import React, { useState, useRef, useEffect } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { ListChecks, PlusCircle, Code2, LogOut, User as UserIcon } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import NotificationBell from '../../components/NotificationBell';

const NAV = [
  { to: '/contributor/algorithms', label: 'My Algorithms', icon: ListChecks, end: false },
  { to: '/contributor/algorithms/new', label: 'Submit New', icon: PlusCircle, end: true },
];

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
}

const ContributorLayout = () => {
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
            <Code2 className="w-7 h-7 text-primary-600" />
            <span className="text-lg font-bold text-gray-900">GraphGen Contributor</span>
          </div>
          <nav className="flex items-center gap-1">
            {NAV.map((item) => (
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
          <span className="inline-flex items-center gap-1.5 rounded-full bg-green-100 px-3 py-1 text-xs font-medium text-green-700">
            <span className="h-2 w-2 rounded-full bg-green-500" />
            Contributor
          </span>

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
              <span className="text-sm font-medium text-gray-700">{user?.name || 'Contributor'}</span>
            </button>

            {open && (
              <div
                role="menu"
                className="absolute right-0 mt-2 w-52 overflow-hidden rounded-xl border border-surface-variant bg-white shadow-xl"
              >
                <div className="border-b border-surface-variant px-4 py-3">
                  <p className="truncate text-sm font-medium text-gray-900">{user?.name}</p>
                  <p className="truncate text-xs text-gray-400">{user?.email}</p>
                  <p className="mt-1 inline-block rounded-full bg-surface-container px-2 py-0.5 text-xs capitalize text-primary-700">
                    {user?.role}
                  </p>
                </div>
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => navigate('/profile')}
                  className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-gray-600 transition-colors hover:bg-surface-container-high"
                >
                  <UserIcon className="h-4 h-4" />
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

export default ContributorLayout;
