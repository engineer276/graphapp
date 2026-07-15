import React from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import { LayoutDashboard, Users, CheckCircle, Shield, CircleUser } from 'lucide-react';

const NAV = [
  { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/admin/users', label: 'User Management', icon: Users },
  { to: '/admin/approvals', label: 'Algorithm Approvals', icon: CheckCircle },
];

const AdminLayout = () => {
  return (
    <div className="min-h-screen bg-gray-50 flex">
      {/* Sidebar */}
      <aside className="w-60 fixed left-0 top-0 h-screen bg-surface-container border-r border-surface-variant flex flex-col py-6 px-4 z-20">
        <div className="flex items-center gap-2 px-2 mb-8">
          <Shield className="w-7 h-7 text-primary-600" />
          <span className="text-lg font-bold text-gray-900">GraphGen Admin</span>
        </div>

        <nav className="space-y-1">
          {NAV.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2 rounded-lg font-semibold transition-colors ${
                  isActive
                    ? 'bg-primary-100 text-primary-700'
                    : 'text-gray-600 hover:bg-surface-container-high'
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
        <header className="h-16 bg-white border-b flex items-center justify-between px-8 sticky top-0 z-10">
          <span className="text-sm text-gray-500">Admin Console</span>
          <div className="flex items-center gap-3">
            <span className="text-sm font-medium text-gray-700">Admin User</span>
            <div className="w-8 h-8 rounded-full bg-surface-container border border-surface-variant flex items-center justify-center">
              <CircleUser className="w-5 h-5 text-gray-500" />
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
