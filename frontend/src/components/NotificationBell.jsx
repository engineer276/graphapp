import React, { useEffect, useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck } from 'lucide-react';
import { useNotificationStore } from '../store/notificationStore';

const NOTIFICATION_ICONS = {
  ALGORITHM_APPROVED: '✅',
  ALGORITHM_REJECTED: '❌',
  ALGORITHM_CHANGES_REQUESTED: '📝',
  NEW_ALGORITHM_SUBMITTED: '🆕',
};

function formatTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

export default function NotificationBell() {
  const navigate = useNavigate();
  const { notifications, unreadCount, fetchNotifications, fetchUnreadCount, markAsRead } = useNotificationStore();
  const [showDropdown, setShowDropdown] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    fetchUnreadCount();
    const interval = setInterval(fetchUnreadCount, 30000);
    return () => clearInterval(interval);
  }, [fetchUnreadCount]);

  useEffect(() => {
    function onClick(e) {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target)) {
        setShowDropdown(false);
      }
    }
    document.addEventListener('mousedown', onClick);
    return () => document.removeEventListener('mousedown', onClick);
  }, []);

  const toggleDropdown = () => {
    const next = !showDropdown;
    setShowDropdown(next);
    if (next) {
      fetchNotifications();
      fetchUnreadCount();
    }
  };

  const handleClick = (notification) => {
    markAsRead(notification.id);
    if (notification.relatedId && notification.type.startsWith('ALGORITHM_')) {
      navigate(`/contributor/algorithms/${notification.relatedId}/edit`);
      setShowDropdown(false);
    }
  };

  const recent = notifications.slice(0, 8);

  return (
    <div className="relative" ref={dropdownRef}>
      <button
        onClick={toggleDropdown}
        className="relative p-2 text-gray-600 hover:text-gray-900 hover:bg-gray-100 rounded-lg transition-colors"
        aria-label="Notifications"
      >
        <Bell className="w-5 h-5" />
        {unreadCount > 0 && (
          <span className="absolute -top-1 -right-1 w-5 h-5 bg-red-500 text-white text-xs rounded-full flex items-center justify-center">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>

      {showDropdown && (
        <div
          className="absolute right-0 mt-2 w-80 bg-white rounded-lg border border-gray-200 shadow-lg overflow-hidden"
          style={{ zIndex: 100 }}
        >
          <div className="flex items-center justify-between px-4 py-3 border-b border-gray-100">
            <p className="text-sm font-semibold text-gray-900">Notifications</p>
            {unreadCount > 0 && (
              <button
                onClick={() => useNotificationStore.getState().markAllAsRead()}
                className="text-xs text-primary-600 hover:text-primary-700 flex items-center gap-1"
              >
                <CheckCheck className="w-3.5 h-3.5" />
                Mark all read
              </button>
            )}
          </div>

          <div className="max-h-80 overflow-y-auto">
            {recent.length === 0 ? (
              <p className="py-8 text-center text-sm text-gray-500">No notifications yet</p>
            ) : (
              recent.map((n) => (
                <button
                  key={n.id}
                  onClick={() => handleClick(n)}
                  className={`w-full flex items-start gap-2.5 px-4 py-3 text-left transition-colors hover:bg-gray-50 border-b border-gray-50 ${
                    n.read ? '' : 'bg-blue-50/50'
                  }`}
                >
                  <span className="text-base leading-none mt-0.5">{NOTIFICATION_ICONS[n.type] || '📢'}</span>
                  <span className="flex-1 min-w-0">
                    <span className={`block text-sm truncate ${n.read ? 'text-gray-600' : 'text-gray-900 font-medium'}`}>
                      {n.title}
                    </span>
                    <span className="block text-xs text-gray-500 truncate mt-0.5">{n.message}</span>
                    <span className="block text-[10px] text-gray-400 mt-1">{formatTime(n.createdAt)}</span>
                  </span>
                  {!n.read && <span className="w-2 h-2 bg-blue-500 rounded-full mt-1 flex-shrink-0" />}
                </button>
              ))
            )}
          </div>

          <button
            onClick={() => {
              setShowDropdown(false);
              navigate('/notifications');
            }}
            className="w-full px-4 py-2.5 text-sm text-center text-primary-600 hover:bg-gray-50 border-t border-gray-100 font-medium"
          >
            View All Notifications
          </button>
        </div>
      )}
    </div>
  );
}
