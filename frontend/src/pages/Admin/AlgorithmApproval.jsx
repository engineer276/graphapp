import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Eye } from 'lucide-react';
import { adminAPI } from '../../services/api';

const STATUS_TABS = ['PENDING_REVIEW', 'APPROVED', 'REJECTED'];
const STATUS_LABEL = {
  PENDING_REVIEW: 'Pending',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  DRAFT: 'Draft',
};

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const AlgorithmApproval = () => {
  const [tab, setTab] = useState('PENDING_REVIEW');
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const { key } = useLocation();

  const load = () => {
    setLoading(true);
    adminAPI
      .listApprovals({ status: tab, size: 50 })
      .then((res) => setItems(res.data.content || []))
      .catch(() => setItems([]))
      .finally(() => setLoading(false));
  };

  useEffect(load, [tab, key]);

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-ink">Algorithm Approvals</h1>

      <div className="flex gap-2 border-b border-edge">
        {STATUS_TABS.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors ${
              tab === t
                ? 'border-accent text-accent'
                : 'border-transparent text-ink-soft hover:text-ink'
            }`}
          >
            {STATUS_LABEL[t]}
          </button>
        ))}
      </div>

      <div className="card overflow-visible p-0">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-edge text-left text-ink-muted">
              <th className="p-4">Algorithm</th>
              <th className="p-4">Category</th>
              <th className="p-4">Submitted By</th>
              <th className="p-4">Date</th>
              <th className="p-4">Status</th>
              <th className="p-4 w-10"></th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={6} className="p-8 text-center text-ink-muted">Đang tải...</td>
              </tr>
            )}
            {!loading && items.length === 0 && (
              <tr>
                <td colSpan={6} className="p-8 text-center text-ink-muted">
                  Không có thuật toán ở trạng thái này.
                </td>
              </tr>
            )}
            {!loading &&
              items.map((a) => (
                <tr
                  key={a.id}
                  onClick={() => navigate(`/admin/approvals/${a.id}`)}
                  className="border-b border-edge last:border-0 hover:bg-night-elevated cursor-pointer"
                >
                  <td className="p-4">
                    <div className="font-medium text-ink">{a.name}</div>
                    <div className="text-xs text-ink-muted">{a.timeComplexity}</div>
                  </td>
                  <td className="p-4">{a.category}</td>
                  <td className="p-4 text-ink-muted">User #{a.submittedBy}</td>
                  <td className="p-4 text-ink-muted">{fmtDate(a.createdAt)}</td>
                  <td className="p-4">
                    <span
                      className={`badge ${
                        a.status === 'APPROVED'
                          ? 'badge-success'
                          : a.status === 'REJECTED'
                          ? 'badge-danger'
                          : 'badge-warning'
                      }`}
                    >
                      {STATUS_LABEL[a.status] || a.status}
                    </span>
                  </td>
                  <td className="p-4">
                    <Eye className="w-4 h-4 text-ink-muted" />
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default AlgorithmApproval;
