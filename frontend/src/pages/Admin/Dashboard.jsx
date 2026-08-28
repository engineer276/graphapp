import React, { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Users, Clock, Activity, Network, ArrowUpRight } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import { adminAPI } from '../../services/api';

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const STATUS_LABEL = {
  PENDING_REVIEW: 'Pending',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  DRAFT: 'Draft',
};

const Dashboard = () => {
  const [stats, setStats] = useState({
    totalUsers: 0,
    totalLogins: 0,
    activeAlgorithms: 0,
    pendingApprovals: 0,
    recentActivity: [],
  });
  const [approvals, setApprovals] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const { key } = useLocation();

  useEffect(() => {
    Promise.all([
      adminAPI.getDashboard(),
      adminAPI.listApprovals({ status: 'PENDING_REVIEW', size: 3 }),
      adminAPI.getSubmissions(),
    ])
      .then(([s, p, sub]) => {
        const data = s.data || {};
        setStats({
          totalUsers: data.totalUsers || 0,
          totalLogins: data.totalLogins || 0,
          activeAlgorithms: data.activeAlgorithms || 0,
          pendingApprovals: data.pendingApprovals || 0,
          recentActivity: data.recentActivity || [],
        });
        setApprovals(p.data.content || []);
        setSubmissions(sub.data || []);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [key]);

  const cards = [
    { label: 'Total Users', value: stats.totalUsers, icon: Users, color: '#3b82f6' },
    { label: 'Total Logins', value: stats.totalLogins, icon: Clock, color: '#f59e0b' },
    { label: 'Total Algorithms', value: stats.activeAlgorithms, icon: Activity, color: '#10b981' },
    { label: 'Pending Approvals', value: stats.pendingApprovals, icon: Network, color: '#8b5cf6' },
  ];

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-ink">Dashboard</h1>

      {/* Stats */}
      <div className="grid md:grid-cols-2 lg:grid-cols-4 gap-4">
        {cards.map((c) => (
          <div key={c.label} className="card">
            <div className="flex items-center justify-between mb-2">
              <span className="text-sm text-ink-muted">{c.label}</span>
              <c.icon className="w-5 h-5" style={{ color: c.color }} />
            </div>
            <span className="text-2xl font-bold">{c.value.toLocaleString()}</span>
          </div>
        ))}
      </div>

      <div className="grid lg:grid-cols-2 gap-6">
        {/* Recent Activity */}
        <div className="card">
          <h3 className="font-bold text-lg mb-4">Recent Activity</h3>
          <div className="space-y-4">
            {(stats.recentActivity || []).map((a, i) => (
              <div key={i} className="flex gap-3">
                <div className="w-2 h-2 rounded-full bg-accent mt-2 shrink-0" />
                <div>
                  <p className="text-sm">
                    <span className="font-semibold">{a.name}</span>
                    <span className="text-ink-muted"> {STATUS_LABEL[a.status] || a.status}</span>
                  </p>
                  <p className="text-xs text-ink-muted">User #{a.submittedBy} • {fmtDate(a.createdAt)}</p>
                </div>
              </div>
            ))}
            {(stats.recentActivity || []).length === 0 && (
              <p className="text-sm text-ink-muted">Chưa có hoạt động nào.</p>
            )}
          </div>
        </div>

        {/* Pending Approvals + Submissions chart */}
        <div className="space-y-6">
          <div className="card">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-bold text-lg">Pending Approvals</h3>
              <Link to="/admin/approvals" className="text-sm text-accent font-medium flex items-center gap-1">
                Xem tất cả <ArrowUpRight className="w-4 h-4" />
              </Link>
            </div>
            <ul className="space-y-2">
              {loading && <li className="text-sm text-ink-muted">Đang tải...</li>}
              {!loading && approvals.length === 0 && (
                <li className="text-sm text-ink-muted">Không có thuật toán chờ duyệt.</li>
              )}
              {!loading &&
                approvals.map((a) => (
                  <li key={a.id} className="flex justify-between items-center text-sm border-b border-edge pb-2">
                    <span className="font-medium">{a.name}</span>
                    <span className="text-xs text-ink-muted">{fmtDate(a.createdAt)}</span>
                  </li>
                ))}
            </ul>
          </div>

          <div className="card">
            <h3 className="font-bold text-lg mb-4">Algorithm Submissions</h3>
            {submissions.length === 0 ? (
              <p className="text-sm text-ink-muted">Chưa có dữ liệu submissions.</p>
            ) : (
              <ResponsiveContainer width="100%" height={200}>
                <BarChart data={submissions}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#3b82f6" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
