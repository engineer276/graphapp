import React, { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { toast } from 'react-hot-toast';
import { UserCheck, UserX } from 'lucide-react';
import { userAPI } from '../../services/api';

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const RoleRequests = () => {
  const { key } = useLocation();
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    userAPI
      .listRoleRequests()
      .then((res) => setRequests(res.data || []))
      .catch(() => setRequests([]))
      .finally(() => setLoading(false));
  };

  useEffect(load, [key]);

  const handle = async (id, action) => {
    try {
      if (action === 'approve') {
        await userAPI.approveRoleRequest(id);
        toast.success('Request approved');
      } else {
        await userAPI.rejectRoleRequest(id);
        toast.success('Request rejected');
      }
      load();
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Operation failed');
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Role Upgrade Requests</h1>
      <p className="text-gray-500">Users requesting to become contributors</p>

      {loading && <p className="text-gray-400">Loading...</p>}
      {!loading && requests.length === 0 && (
        <p className="text-gray-400">No pending upgrade requests.</p>
      )}
      {!loading && requests.length > 0 && (
        <div className="card p-0 overflow-visible">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b text-left text-gray-500">
                <th className="p-4">User</th>
                <th className="p-4">Requested Role</th>
                <th className="p-4">Reason</th>
                <th className="p-4">Date</th>
                <th className="p-4">Actions</th>
              </tr>
            </thead>
            <tbody>
              {requests.map((r) => (
                <tr key={r.id} className="border-b last:border-0 hover:bg-gray-50">
                  <td className="p-4">
                    <div className="font-medium text-gray-900">User #{r.userId}</div>
                    <div className="text-xs text-gray-400">{r.username}</div>
                  </td>
                  <td className="p-4">{r.requestedRole}</td>
                  <td className="p-4 text-gray-500 max-w-xs truncate">{r.reason || '—'}</td>
                  <td className="p-4 text-gray-500">{fmtDate(r.createdAt)}</td>
                  <td className="p-4">
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => handle(r.id, 'approve')}
                        className="flex items-center gap-1 text-sm px-3 py-1.5 rounded-lg bg-green-100 text-green-700 hover:bg-green-200"
                      >
                        <UserCheck className="w-4 h-4" /> Approve
                      </button>
                      <button
                        onClick={() => handle(r.id, 'reject')}
                        className="flex items-center gap-1 text-sm px-3 py-1.5 rounded-lg bg-red-100 text-red-700 hover:bg-red-200"
                      >
                        <UserX className="w-4 h-4" /> Reject
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};

export default RoleRequests;
