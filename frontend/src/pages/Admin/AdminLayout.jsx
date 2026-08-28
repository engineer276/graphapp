import React, { useState, useRef, useEffect } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { LayoutDashboard, Users, CheckCircle, Shield, LogOut, User as UserIcon, ArrowUpCircle } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import NotificationBell from '../../components/NotificationBell';
import ThemeToggle from '../../components/ThemeToggle';

const NAV = [
  { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/admin/users', label: 'User Management', icon: Users },
  { to: '/admin/approvals', label: 'Algorithm Approvals', icon: CheckCircle },
  { to: '/admin/role-requests', label: 'Role Requests', icon: ArrowUpCircle },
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

const AdminLayout = () => {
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
    <div className="min-h-screen bg-night flex">
      {/* Sidebar */}
      <aside className="w-60 fixed left-0 top-0 h-screen bg-night-surface border-r border-edge flex flex-col py-6 px-4 z-20">
        <div className="flex items-center gap-2 px-2 mb-8">
          <Shield className="w-7 h-7 text-accent" />
          <span className="text-lg font-bold text-ink">GraphGen Admin</span>
        </div>

        <nav className="space-y-1">
          {NAV.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2 rounded-lg font-semibold transition-colors ${
                  isActive
                    ? 'bg-night-elevated text-accent'
                    : 'text-ink-soft hover:bg-night-elevated'
                }`
              }
            >
              <item.icon className="w-5 h-5" />
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>

      {/* Main */}
      <div className="flex-1 ml-60 flex flex-col min-h-screen">
        {/* Topbar */}
        <header className="h-16 bg-night-surface border-b border-edge flex items-center justify-between px-8 sticky top-0 z-10">
          <span className="text-sm text-ink-muted">Admin Console</span>
          <div className="flex items-center gap-3">
            <NotificationBell />
            <ThemeToggle />
            <div className="relative" ref={menuRef}>
            <button
              type="button"
              onClick={() => setOpen((v) => !v)}
              className="flex items-center gap-2 rounded-full border border-edge py-1 pl-1 pr-2 transition-colors hover:border-accent"
              aria-haspopup="menu"
              aria-expanded={open}
            >
              <span className="relative flex h-8 w-8 items-center justify-center rounded-full bg-accent text-sm font-semibold text-white">
                {initials(user?.name)}
                <span className="absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-white bg-green-500" />
              </span>
              <span className="text-sm font-medium text-ink">{user?.name || 'Admin'}</span>
            </button>

            {open && (
              <div
                role="menu"
                className="absolute right-0 mt-2 w-52 overflow-hidden rounded-xl border border-edge bg-night-surface shadow-xl"
              >
                <div className="border-b border-edge px-4 py-3">
                  <p className="truncate text-sm font-medium text-ink">{user?.name}</p>
                  <p className="truncate text-xs text-ink-muted">{user?.email}</p>
                  <p className="mt-1 inline-block rounded-full bg-night-elevated px-2 py-0.5 text-xs capitalize text-accent">
                    {user?.role}
                  </p>
                </div>
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => navigate('/profile')}
                className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-ink-soft transition-colors hover:bg-night-elevated"
                >
                  <UserIcon className="h-4 w-4" />
                  Profile
                </button>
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
        </header>

        <main className="flex-1 p-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
};

export default AdminLayout;
