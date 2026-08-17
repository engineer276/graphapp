import React, { useEffect, useState, useCallback } from 'react';
import { useLocation } from 'react-router-dom';
import { toast } from 'react-hot-toast';
import { UserCheck, UserX, FileText, X } from 'lucide-react';
import { userAPI } from '../../services/api';

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const RoleRequests = () => {
  const { key } = useLocation();
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);

  const [cvUrl, setCvUrl] = useState(null);
  const [cvTarget, setCvTarget] = useState(null);

  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectNote, setRejectNote] = useState('');

  const load = () => {
    setLoading(true);
    userAPI
      .listRoleRequests()
      .then((res) => setRequests(res.data || []))
      .catch(() => setRequests([]))
      .finally(() => setLoading(false));
  };

  useEffect(load, [key]);

  const handleApprove = async (id) => {
    try {
      await userAPI.approveRoleRequest(id);
      toast.success('Request approved');
      load();
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Operation failed');
    }
  };

  const openCv = async (r) => {
    try {
      const res = await userAPI.getRoleRequestCv(r.id);
      const url = URL.createObjectURL(res.data);
      setCvUrl(url);
      setCvTarget(r);
    } catch {
      toast.error('CV unavailable');
    }
  };

  const closeCv = useCallback(() => {
    if (cvUrl) URL.revokeObjectURL(cvUrl);
    setCvUrl(null);
    setCvTarget(null);
  }, [cvUrl]);

  useEffect(() => {
    return () => {
      if (cvUrl) URL.revokeObjectURL(cvUrl);
    };
  }, [cvUrl]);

  const openReject = (r) => {
    setRejectTarget(r);
    setRejectNote('');
  };

  const confirmReject = async () => {
    if (!rejectTarget) return;
    try {
      await userAPI.rejectRoleRequest(rejectTarget.id, rejectNote || undefined);
      toast.success('Request rejected');
      setRejectTarget(null);
      setRejectNote('');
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
                    <div className="font-medium text-gray-900">
                      {r.username || `User #${r.id}`}
                    </div>
                  </td>
                  <td className="p-4">{r.requestedRole}</td>
                  <td className="p-4 text-gray-500 max-w-xs truncate">{r.reason || '—'}</td>
                  <td className="p-4 text-gray-500">{fmtDate(r.createdAt)}</td>
                  <td className="p-4">
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => openCv(r)}
                        className="flex items-center gap-1 text-sm px-3 py-1.5 rounded-lg bg-blue-100 text-blue-700 hover:bg-blue-200"
                      >
                        <FileText className="w-4 h-4" /> View CV
                      </button>
                      <button
                        onClick={() => handleApprove(r.id)}
                        className="flex items-center gap-1 text-sm px-3 py-1.5 rounded-lg bg-green-100 text-green-700 hover:bg-green-200"
                      >
                        <UserCheck className="w-4 h-4" /> Approve
                      </button>
                      <button
                        onClick={() => openReject(r)}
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

      {cvUrl && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl max-w-3xl w-full mx-4 max-h-[90vh] flex flex-col">
            <div className="flex items-center justify-between p-4 border-b">
              <h2 className="text-lg font-bold">
                CV — {cvTarget?.username || `User #${cvTarget?.id}`}
              </h2>
              <button onClick={closeCv} className="p-2 hover:bg-gray-100 rounded-lg">
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="flex-1 p-4 overflow-auto">
              <iframe
                title="CV preview"
                src={cvUrl}
                className="w-full h-[70vh] border rounded"
              />
            </div>
          </div>
        </div>
      )}

      {rejectTarget && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl max-w-md w-full mx-4">
            <div className="flex items-center justify-between p-4 border-b">
              <h2 className="text-lg font-bold">Reject Request</h2>
              <button
                onClick={() => setRejectTarget(null)}
                className="p-2 hover:bg-gray-100 rounded-lg"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="p-4 space-y-3">
              <p className="text-sm text-gray-600">
                Rejecting upgrade request from{' '}
                <span className="font-medium">
                  {rejectTarget.username || `User #${rejectTarget.id}`}
                </span>
                .
              </p>
              <textarea
                value={rejectNote}
                onChange={(e) => setRejectNote(e.target.value)}
                placeholder="Reason (optional)"
                rows={3}
                className="w-full border rounded-lg p-2 text-sm resize-none focus:ring-2 focus:ring-red-300 focus:border-red-400"
              />
            </div>
            <div className="flex justify-end gap-2 p-4 border-t">
              <button
                onClick={() => setRejectTarget(null)}
                className="px-4 py-2 text-sm rounded-lg border hover:bg-gray-50"
              >
                Cancel
              </button>
              <button
                onClick={confirmReject}
                className="px-4 py-2 text-sm rounded-lg bg-red-600 text-white hover:bg-red-700"
              >
                Confirm Reject
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default RoleRequests;
