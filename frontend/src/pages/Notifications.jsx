import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, ArrowLeft } from 'lucide-react';
import { useNotificationStore } from '../store/notificationStore';

function formatDate(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  const months = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
  return `${months[d.getMonth()]} ${d.getDate()}, ${d.getFullYear()} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;
}

const NOTIFICATION_ICONS = {
  ALGORITHM_APPROVED: '✅',
  ALGORITHM_REJECTED: '❌',
  ALGORITHM_CHANGES_REQUESTED: '📝',
  NEW_ALGORITHM_SUBMITTED: '🆕',
};

export default function Notifications() {
  const navigate = useNavigate();
  const { notifications, loading, fetchNotifications, markAsRead, markAllAsRead } = useNotificationStore();

  useEffect(() => {
    fetchNotifications();
  }, [fetchNotifications]);

  const [activeTab, setActiveTab] = useState('all');
  const filtered = notifications.filter((n) => {
    if (activeTab === 'approved') return n.type === 'ALGORITHM_APPROVED';
    if (activeTab === 'unread') return !n.read;
    return true;
  });

  const handleClick = (notification) => {
    markAsRead(notification.id);
    if (notification.relatedId) {
      if (notification.type.startsWith('ALGORITHM_')) {
        navigate(`/contributor/algorithms/${notification.relatedId}/edit`);
      }
    }
  };

  return (
    <div className="min-h-screen bg-gray-50 p-8">
      <div className="max-w-3xl mx-auto">
        <div className="flex items-center gap-4 mb-6">
          <button
            onClick={() => navigate(-1)}
            className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="flex-1 flex items-center justify-between">
            <h1 className="text-2xl font-bold text-gray-900">Notifications</h1>
            <button
              onClick={markAllAsRead}
              className="flex items-center gap-2 text-sm text-gray-600 hover:text-gray-900"
            >
              <CheckCheck className="w-4 h-4" />
              Mark all as read
            </button>
          </div>
        </div>

        <div className="flex gap-2 mb-6">
          {[
            { key: 'all', label: 'Tất cả' },
            { key: 'approved', label: 'Algorithm đã approve' },
            { key: 'unread', label: 'Chưa đọc' },
          ].map((tab) => (
            <button
              key={tab.key}
              onClick={() => setActiveTab(tab.key)}
              className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                activeTab === tab.key
                  ? 'bg-primary-600 text-white'
                  : 'bg-gray-100 text-gray-600'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {loading ? (
          <p className="text-gray-500">Loading...</p>
        ) : filtered.length === 0 ? (
          <div className="text-center py-12">
            <Bell className="w-12 h-12 mx-auto text-gray-300 mb-4" />
            <p className="text-gray-500">No notifications yet</p>
          </div>
        ) : (
          <div className="space-y-2">
            {filtered.map((n) => (
              <div
                key={n.id}
                onClick={() => handleClick(n)}
                className={`p-4 rounded-lg border cursor-pointer transition-colors ${
                  n.read
                    ? 'bg-white border-gray-200'
                    : 'bg-blue-50 border-blue-200'
                }`}
              >
                <div className="flex items-start gap-3">
                  <span className="text-2xl">{NOTIFICATION_ICONS[n.type] || '📢'}</span>
                  <div className="flex-1 min-w-0">
                    <h3 className={`font-medium ${n.read ? 'text-gray-700' : 'text-gray-900'}`}>
                      {n.title}
                    </h3>
                    <p className="text-sm text-gray-500 mt-1">{n.message}</p>
                    <p className="text-xs text-gray-400 mt-2">
                      {formatDate(n.createdAt)}
                    </p>
                  </div>
                  {!n.read && (
                    <div className="w-2 h-2 bg-blue-500 rounded-full mt-2 flex-shrink-0" />
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
