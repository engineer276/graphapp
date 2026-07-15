import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, Clock, Activity, Network, ArrowUpRight } from 'lucide-react';
import { graphsSpark, userGrowth } from './mockData';
import { adminAPI } from '../../services/api';

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const Sparkline = ({ data, color }) => {
  const w = 120;
  const h = 36;
  const max = Math.max(...data);
  const min = Math.min(...data);
  const pts = data
    .map((v, i) => {
      const x = (i / (data.length - 1)) * w;
      const y = h - ((v - min) / (max - min || 1)) * h;
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(' ');
  return (
    <svg width={w} height={h} className="overflow-visible">
      <polyline points={pts} fill="none" stroke={color} strokeWidth="2" />
      <circle cx={w} cy={h - ((data[data.length - 1] - min) / (max - min || 1)) * h} r="3" fill={color} />
    </svg>
  );
};

const BarChart = ({ data }) => {
  const max = Math.max(...data.map((d) => d.users));
  return (
    <div className="flex items-end gap-3 h-40">
      {data.map((d) => (
        <div key={d.month} className="flex-1 flex flex-col items-center gap-1">
          <div
            className="w-full bg-primary-500 rounded-t"
            style={{ height: `${(d.users / max) * 100}%` }}
          />
          <span className="text-xs text-gray-500">{d.month}</span>
        </div>
      ))}
    </div>
  );
};

const Dashboard = () => {
  const [stats, setStats] = useState({
    totalUsers: 0,
    pendingApprovals: 0,
    activeAlgorithms: 0,
    totalGraphsGenerated: 0,
  });
  const [approvals, setApprovals] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([adminAPI.getDashboard(), adminAPI.listApprovals({ status: 'PENDING', size: 3 })])
      .then(([s, p]) => {
        setStats(s.data);
        setApprovals(p.data.content || []);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const cards = [
    { label: 'Total Users', value: stats.totalUsers, icon: Users, color: '#3b82f6' },
    { label: 'Pending Approvals', value: stats.pendingApprovals, icon: Clock, color: '#f59e0b' },
    { label: 'Active Algorithms', value: stats.activeAlgorithms, icon: Activity, color: '#10b981' },
    { label: 'Graphs Generated', value: stats.totalGraphsGenerated, icon: Network, color: '#8b5cf6', spark: true },
  ];

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Dashboard</h1>

      {/* Stats */}
      <div className="grid md:grid-cols-2 lg:grid-cols-4 gap-4">
        {cards.map((c) => (
          <div key={c.label} className="card">
            <div className="flex items-center justify-between mb-2">
              <span className="text-sm text-gray-500">{c.label}</span>
              <c.icon className="w-5 h-5" style={{ color: c.color }} />
            </div>
            <div className="flex items-end justify-between">
              <span className="text-2xl font-bold">{c.value.toLocaleString()}</span>
              {c.spark && <Sparkline data={graphsSpark} color={c.color} />}
            </div>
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
                <div className="w-2 h-2 rounded-full bg-primary-500 mt-2 shrink-0" />
                <div>
                  <p className="text-sm">
                    <span className="font-semibold">{a.name}</span>
                    <span className="text-gray-500"> {a.status}</span>
                  </p>
                  <p className="text-xs text-gray-400">User #{a.submittedBy} • {fmtDate(a.createdAt)}</p>
                </div>
              </div>
            ))}
            {(stats.recentActivity || []).length === 0 && (
              <p className="text-sm text-gray-400">Chưa có hoạt động nào.</p>
            )}
          </div>
        </div>

        {/* Pending Approvals + Growth */}
        <div className="space-y-6">
          <div className="card">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-bold text-lg">Pending Approvals</h3>
              <Link to="/admin/approvals" className="text-sm text-primary-600 font-medium flex items-center gap-1">
                Xem tất cả <ArrowUpRight className="w-4 h-4" />
              </Link>
            </div>
            <ul className="space-y-2">
              {loading && <li className="text-sm text-gray-400">Đang tải...</li>}
              {!loading && approvals.length === 0 && (
                <li className="text-sm text-gray-400">Không có thuật toán chờ duyệt.</li>
              )}
              {!loading &&
                approvals.map((a) => (
                  <li key={a.id} className="flex justify-between items-center text-sm border-b pb-2">
                    <span className="font-medium">{a.name}</span>
                    <span className="text-xs text-gray-400">{fmtDate(a.createdAt)}</span>
                  </li>
                ))}
            </ul>
          </div>

          <div className="card">
            <h3 className="font-bold text-lg mb-4">User Growth</h3>
            <BarChart data={userGrowth} />
          </div>
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
