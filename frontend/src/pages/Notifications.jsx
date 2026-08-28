import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, ArrowLeft, Plus, X } from 'lucide-react';
import { useNotificationStore } from '../store/notificationStore';
import { graphAPI } from '../services/api';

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

function GraphSelectionDialog({ notification, graphs, loading, error, onClose, onSelect, onCreateNew }) {
  useEffect(() => {
    const onKey = (e) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  if (!notification) return null;

  // ponytail: recomputed per render instead of a resize listener; good enough for open/close
  const isMobile = window.matchMedia('(max-width: 768px)').matches;
  const shellClass = isMobile
    ? 'fixed inset-x-0 bottom-0 bg-night-surface rounded-t-2xl shadow-xl z-50 max-h-[85vh] flex flex-col'
    : 'fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 bg-night-surface rounded-lg shadow-xl z-50 w-full max-w-md mx-4 max-h-[90vh] flex flex-col';

  return (
    <>
      <div className="fixed inset-0 bg-black bg-opacity-50 z-50" onClick={onClose} />
      <div role="dialog" aria-modal="true" className={shellClass}>
        <div className="flex items-center justify-between p-5 border-b">
          <h2 className="text-xl font-bold">Select a graph</h2>
          <button onClick={onClose} className="p-2 hover:bg-night-elevated rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>
        <div className="p-5 space-y-3 overflow-y-auto flex-1">
          {loading ? (
            <div className="flex items-center justify-center py-10">
              <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-accent"></div>
            </div>
          ) : error ? (
            <p className="text-sm text-red-600 text-center py-6">{error}</p>
          ) : graphs.length === 0 ? (
            <div className="text-center py-8">
              <Bell className="w-10 h-10 mx-auto text-ink-muted mb-2" />
              <p className="text-sm text-ink-muted">No graphs yet</p>
            </div>
          ) : (
            <ul className="space-y-2">
              {graphs.map((g) => (
                <li key={g.id}>
                  <button
                    onClick={() => onSelect(g)}
                    className="w-full flex items-center justify-between gap-3 p-3 border rounded-lg text-left transition-colors hover:border-accent/50 hover:bg-accent/10"
                  >
                    <span className="font-medium truncate">{g.name}</span>
                    <span className="text-xs px-2 py-0.5 rounded-full bg-night-elevated text-ink-soft flex-shrink-0">
                      {g.type === 'DIRECTED' ? 'Directed' : 'Undirected'}
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
        <div className="p-5 border-t">
          <button
            onClick={onCreateNew}
            className="w-full btn-primary flex items-center justify-center gap-2"
          >
            <Plus className="w-4 h-4" />
            Tạo graph mới
          </button>
        </div>
      </div>
    </>
  );
}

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

  const [dialogNotification, setDialogNotification] = useState(null);
  const [dialogGraphs, setDialogGraphs] = useState([]);
  const [dialogLoading, setDialogLoading] = useState(false);
  const [dialogError, setDialogError] = useState('');

  const openGraphDialog = async (notification) => {
    markAsRead(notification.id);
    setDialogNotification(notification);
    setDialogGraphs([]);
    setDialogError('');
    setDialogLoading(true);
    try {
      const res = await graphAPI.getAll();
      setDialogGraphs(res.data || []);
    } catch (err) {
      setDialogError(err.response?.data?.message || 'Failed to load graphs');
    } finally {
      setDialogLoading(false);
    }
  };

  const handleSelectGraph = (graph) => {
    navigate(`/user/graphs/${graph.id}?algorithm=${dialogNotification.relatedId}`);
    setDialogNotification(null);
  };

  const handleCreateNew = () => {
    navigate('/user/graphs/new');
    setDialogNotification(null);
  };

  const handleClick = (notification) => {
    markAsRead(notification.id);
    if (notification.relatedId) {
      if (notification.type.startsWith('ALGORITHM_')) {
        navigate(`/user/algorithms/${notification.relatedId}/edit`);
      }
    }
  };

  return (
    <div className="min-h-screen bg-night p-8">
      <div className="max-w-3xl mx-auto">
        <div className="flex items-center gap-4 mb-6">
          <button
            onClick={() => navigate(-1)}
            className="p-2 hover:bg-night-elevated rounded-lg transition-colors"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="flex-1 flex items-center justify-between">
            <h1 className="text-2xl font-bold text-ink">Notifications</h1>
            <button
              onClick={markAllAsRead}
              className="flex items-center gap-2 text-sm text-ink-soft hover:text-ink"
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
                  ? 'bg-accent text-white'
                  : 'bg-night-elevated text-ink-soft'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {loading ? (
          <p className="text-ink-muted">Loading...</p>
        ) : filtered.length === 0 ? (
          <div className="text-center py-12">
            <Bell className="w-12 h-12 mx-auto text-ink-muted mb-4" />
            <p className="text-ink-muted">No notifications yet</p>
          </div>
        ) : (
          <div className="space-y-2">
            {filtered.map((n) => (
              <div
                key={n.id}
                onClick={() => handleClick(n)}
                className={`p-4 rounded-lg border cursor-pointer transition-colors ${
                  n.read
                    ? 'bg-night-surface border-edge'
                    : 'bg-accent/10 border-accent/30'
                }`}
              >
                <div className="flex items-start gap-3">
                  <span className="text-2xl">{NOTIFICATION_ICONS[n.type] || '📢'}</span>
                  <div className="flex-1 min-w-0">
                    <h3 className={`font-medium ${n.read ? 'text-ink-soft' : 'text-ink'}`}>
                      {n.title}
                    </h3>
                    <p className="text-sm text-ink-muted mt-1">{n.message}</p>
                    <p className="text-xs text-ink-muted mt-2">
                      {formatDate(n.createdAt)}
                    </p>
                  </div>
                  <div className="flex flex-col items-end gap-2 flex-shrink-0">
                    {n.type === 'ALGORITHM_APPROVED' && (
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          openGraphDialog(n);
                        }}
                        className="bg-accent text-white px-3 py-1 rounded text-sm"
                      >
                        Thử ngay
                      </button>
                    )}
                    {!n.read && (
                      <div className="w-2 h-2 bg-accent rounded-full mt-2" />
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}

        <GraphSelectionDialog
          notification={dialogNotification}
          graphs={dialogGraphs}
          loading={dialogLoading}
          error={dialogError}
          onClose={() => setDialogNotification(null)}
          onSelect={handleSelectGraph}
          onCreateNew={handleCreateNew}
        />
      </div>
    </div>
  );
}
