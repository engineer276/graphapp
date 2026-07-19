import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { toast } from 'react-hot-toast';
import { ArrowLeft } from 'lucide-react';
import { userAPI } from '../../services/api';

const fmtDateTime = (iso) => (iso ? iso.replace('T', ' ').slice(0, 16) : '—');

const UserDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [role, setRole] = useState('');
  const [status, setStatus] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setLoading(true);
    fetchUser();
  }, [id]);

  const fetchUser = () => {
    // getUser is exposed via /api/admin/users/{id}; reuse list then find for simplicity
    userAPI
      .list({ size: 200 })
      .then((res) => {
        const found = (res.data.content || []).find((u) => String(u.id) === String(id));
        if (found) {
          setUser(found);
          setRole(found.role);
          setStatus(found.status);
        }
      })
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  };

  const save = async () => {
    setSaving(true);
    try {
      if (role !== user.role) await userAPI.updateRole(user.id, role);
      if (status !== user.status) await userAPI.updateStatus(user.id, status);
      toast.success('Đã lưu thay đổi');
      navigate('/admin/users');
    } catch {
      toast.error('Lưu thất bại');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <p className="text-gray-400">Đang tải...</p>;
  if (!user) return <p className="text-gray-400">Không tìm thấy người dùng.</p>;

  return (
    <div className="space-y-6 max-w-2xl">
      <button
        onClick={() => navigate('/admin/users')}
        className="flex items-center gap-1 text-sm text-gray-500 hover:text-gray-700"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Users
      </button>

      <h1 className="text-2xl font-bold text-gray-900">{user.displayName}</h1>

      <div className="card space-y-4">
        <div>
          <label className="text-sm font-medium text-gray-700">Email</label>
          <p className="text-sm text-gray-900 mt-1">{user.email}</p>
        </div>
        <div>
          <label className="text-sm font-medium text-gray-700">Account Name</label>
          <p className="text-sm text-gray-900 mt-1">{user.username}</p>
        </div>

        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="text-sm font-medium text-gray-700">Access Control</label>
            <select
              className="input-field mt-1 w-full"
              value={role}
              onChange={(e) => setRole(e.target.value)}
            >
              <option value="USER">User</option>
              <option value="CONTRIBUTOR">Contributor</option>
              <option value="ADMIN">Admin</option>
            </select>
          </div>
          <div>
            <label className="text-sm font-medium text-gray-700">Status</label>
            <select
              className="input-field mt-1 w-full"
              value={status}
              onChange={(e) => setStatus(e.target.value)}
            >
              <option value="ACTIVE">Active</option>
              <option value="SUSPENDED">Suspended</option>
              <option value="PENDING">Pending</option>
            </select>
          </div>
        </div>
      </div>

      <div className="card">
        <h3 className="font-bold text-lg mb-4">Active Overview</h3>
        <div className="space-y-2 text-sm">
          <div className="flex justify-between">
            <span className="text-gray-500">Created</span>
            <span className="font-medium">{fmtDateTime(user.createdAt)}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-gray-500">Last Active</span>
            <span className="font-medium">{fmtDateTime(user.lastActiveAt)}</span>
          </div>
        </div>
      </div>

      <div className="flex justify-end">
        <button onClick={save} disabled={saving} className="btn-primary">
          {saving ? 'Saving…' : 'Save Changes'}
        </button>
      </div>
    </div>
  );
};

export default UserDetail;
