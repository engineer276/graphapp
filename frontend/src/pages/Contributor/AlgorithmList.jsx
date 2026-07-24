import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { toast } from 'react-hot-toast';
import { Plus, Pencil } from 'lucide-react';
import { contributionAPI } from '../../services/api';

const STATUS_TABS = [
  { key: 'ALL', label: 'All' },
  { key: 'DRAFT', label: 'Draft' },
  { key: 'PENDING_REVIEW', label: 'Pending' },
  { key: 'APPROVED', label: 'Approved' },
  { key: 'REJECTED', label: 'Rejected' },
];

const STATUS_STYLE = {
  PENDING_REVIEW: 'bg-amber-100 text-amber-700',
  APPROVED: 'bg-green-100 text-green-700',
  REJECTED: 'bg-red-100 text-red-700',
  DRAFT: 'bg-gray-100 text-gray-700',
};

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const AlgorithmList = () => {
  const navigate = useNavigate();
  const { key } = useLocation();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState('ALL');

  const load = () => {
    setLoading(true);
    contributionAPI
      .listMine()
      .then((res) => setItems(Array.isArray(res.data) ? res.data : []))
      .catch(() => {
        toast.error('Failed to load algorithms');
        setItems([]);
      })
      .finally(() => setLoading(false));
  };

  useEffect(load, [key]);

  const filtered = tab === 'ALL' ? items : items.filter((a) => a.status === tab);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">My Algorithms</h1>
          <p className="text-gray-600">Algorithms you have submitted for review</p>
        </div>
        <button
          onClick={() => navigate('/contributor/algorithms/new')}
          className="btn-primary flex items-center gap-2"
        >
          <Plus className="w-4 h-4" />
          Submit New Algorithm
        </button>
      </div>

      <div className="flex gap-2 border-b">
        {STATUS_TABS.map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key)}
            className={`px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors ${
              tab === t.key
                ? 'border-primary-600 text-primary-700'
                : 'border-transparent text-gray-500 hover:text-gray-700'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="card overflow-visible p-0">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b text-left text-gray-500">
              <th className="p-4">Name</th>
              <th className="p-4">Category</th>
              <th className="p-4">Status</th>
              <th className="p-4">Date</th>
              <th className="p-4 w-10"></th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={5} className="p-8 text-center text-gray-400">Đang tải...</td>
              </tr>
            )}
            {!loading && filtered.length === 0 && (
              <tr>
                <td colSpan={5} className="p-8 text-center text-gray-400">
                  Không có thuật toán ở mục này.
                </td>
              </tr>
            )}
            {!loading &&
              filtered.map((a) => (
                <tr key={a.id} className="border-b last:border-0 hover:bg-gray-50">
                  <td className="p-4">
                    <div className="font-medium text-gray-900">{a.name}</div>
                    <div className="text-xs text-gray-400">{a.timeComplexity}</div>
                  </td>
                  <td className="p-4 text-gray-500">{a.category}</td>
                  <td className="p-4">
                    <span
                      className={`px-2 py-1 rounded-full text-xs font-medium ${
                        STATUS_STYLE[a.status] || 'bg-gray-100 text-gray-700'
                      }`}
                    >
                      {a.status}
                    </span>
                  </td>
                  <td className="p-4 text-gray-500">{fmtDate(a.createdAt)}</td>
                  <td className="p-4">
                    <button
                      onClick={() => navigate(`/contributor/algorithms/${a.id}/edit`)}
                      className="text-gray-400 hover:text-primary-600"
                      title="Edit"
                    >
                      <Pencil className="w-4 h-4" />
                    </button>
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default AlgorithmList;
