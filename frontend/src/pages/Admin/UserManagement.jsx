import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Search, ShieldAlert, Trash2, UserCheck, UserX } from 'lucide-react';
import { toast } from 'react-hot-toast';
import { userAPI } from '../../services/api';

const ROLES = ['All', 'Admin', 'Contributor', 'User'];
const STATUSES = ['All', 'Active', 'Suspended', 'Pending'];

const ROLE_LABEL = { ADMIN: 'Admin', CONTRIBUTOR: 'Contributor', USER: 'User' };
const STATUS_LABEL = { ACTIVE: 'Active', SUSPENDED: 'Suspended', PENDING: 'Pending' };

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const UserManagement = () => {
  const [search, setSearch] = useState('');
  const [role, setRole] = useState('All');
  const [status, setStatus] = useState('All');
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState(() => new Set());
  const [roleRequests, setRoleRequests] = useState([]);

  const navigate = useNavigate();
  const { key } = useLocation();

  const load = () => {
    setLoading(true);
    userAPI
      .list({
        search: search || undefined,
        role: role === 'All' ? undefined : role,
        status: status === 'All' ? undefined : status,
        page: 0,
        size: 50,
      })
      .then((res) => setUsers(res.data.content || []))
      .catch(() => setUsers([]))
      .finally(() => setLoading(false));
  };

  const loadRoleRequests = () => {
    userAPI
      .listRoleRequests()
      .then((res) => setRoleRequests(res.data || []))
      .catch(() => setRoleRequests([]));
  };

  useEffect(load, [search, role, status, key]);
  useEffect(loadRoleRequests, [key]);

  const filtered = users;

  const toggle = (id) =>
    setSelected((prev) => {
      const next = new Set(prev);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });

  const allChecked = filtered.length > 0 && filtered.every((u) => selected.has(u.id));
  const toggleAll = () =>
    setSelected(() => {
      if (allChecked) return new Set();
      return new Set(filtered.map((u) => u.id));
    });

  const applyRole = async (newRole) => {
    try {
      await Promise.all([...selected].map((id) => userAPI.updateRole(id, newRole)));
      toast.success(`Đã đổi vai trò thành ${newRole}`);
      setSelected(new Set());
      load();
    } catch {
      toast.error('Đổi vai trò thất bại');
    }
  };

  const suspend = async () => {
    try {
      await Promise.all([...selected].map((id) => userAPI.updateStatus(id, 'SUSPENDED')));
      toast.success('Đã tạm ngưng người dùng');
      setSelected(new Set());
      load();
    } catch {
      toast.error('Tạm ngưng thất bại');
    }
  };

  const bulkDelete = async () => {
    try {
      await userAPI.deleteBulk([...selected]);
      toast.success('Đã xoá người dùng');
      setSelected(new Set());
      load();
    } catch {
      toast.error('Xoá thất bại');
    }
  };

  const reviewRoleRequest = async (id, action) => {
    try {
      if (action === 'approve') await userAPI.approveRoleRequest(id);
      else await userAPI.rejectRoleRequest(id);
      toast.success(action === 'approve' ? 'Đã duyệt yêu cầu' : 'Đã từ chối yêu cầu');
      loadRoleRequests();
    } catch {
      toast.error('Xử lý yêu cầu thất bại');
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-ink">User Management</h1>

      <div className="card flex flex-wrap items-center gap-3">
        <div className="flex items-center gap-2 flex-1 min-w-[200px]">
          <Search className="w-4 h-4 text-ink-muted" />
          <input
            className="input-field"
            placeholder="Tìm kiếm tên / email..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select className="input-field w-auto" value={role} onChange={(e) => setRole(e.target.value)}>
          {ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
        </select>
        <select className="input-field w-auto" value={status} onChange={(e) => setStatus(e.target.value)}>
          {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
        </select>
      </div>

      <div className="card overflow-visible p-0">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-edge text-left text-ink-muted">
              <th className="p-4 w-10">
                <input type="checkbox" checked={allChecked} onChange={toggleAll} />
              </th>
              <th className="p-4">User</th>
              <th className="p-4">Role</th>
              <th className="p-4">Status</th>
              <th className="p-4">Date</th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={5} className="p-8 text-center text-ink-muted">Đang tải...</td>
              </tr>
            )}
            {!loading &&
              filtered.map((u) => (
                <tr key={u.id} className="border-b border-edge last:border-0 hover:bg-night-elevated">
                  <td className="p-4">
                    <input type="checkbox" checked={selected.has(u.id)} onChange={() => toggle(u.id)} />
                  </td>
                  <td
                    className="p-4 cursor-pointer"
                    onClick={() => navigate(`/admin/users/${u.id}`)}
                  >
                    <div className="font-medium text-ink hover:text-accent">{u.displayName}</div>
                    <div className="text-xs text-ink-muted">{u.email}</div>
                  </td>
                  <td className="p-4">{ROLE_LABEL[u.role] || u.role}</td>
                  <td className="p-4">
                    <span
                      className={`badge ${
                        u.status === 'ACTIVE'
                          ? 'badge-success'
                          : u.status === 'SUSPENDED'
                          ? 'badge-danger'
                          : 'badge-warning'
                      }`}
                    >
                      {STATUS_LABEL[u.status] || u.status}
                    </span>
                  </td>
                  <td className="p-4 text-ink-muted">{fmtDate(u.createdAt)}</td>
                </tr>
              ))}
            {!loading && filtered.length === 0 && (
              <tr>
                <td colSpan={5} className="p-8 text-center text-ink-muted">
                  Không tìm thấy người dùng.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {/* Role Upgrade Requests */}
      <div className="card">
        <h3 className="font-bold text-lg mb-4">Role Upgrade Requests</h3>
        {roleRequests.length === 0 ? (
          <p className="text-sm text-ink-muted">Không có yêu cầu nâng cấp vai trò.</p>
        ) : (
          <div className="space-y-3">
            {roleRequests.map((r) => (
              <div
                key={r.id}
                className="flex flex-wrap items-center justify-between gap-3 border border-edge rounded-lg p-3"
              >
                <div>
                  <div className="font-medium text-ink">
                    User #{r.userId} → {r.requestedRole}
                  </div>
                  <div className="text-xs text-ink-muted">
                    {r.reason || 'Không có lý do'} • {fmtDate(r.createdAt)}
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    onClick={() => reviewRoleRequest(r.id, 'approve')}
                    className="btn-primary"
                  >
                    <UserCheck className="w-4 h-4" /> Approve
                  </button>
                  <button
                    onClick={() => reviewRoleRequest(r.id, 'reject')}
                    className="btn-danger"
                  >
                    <UserX className="w-4 h-4" /> Reject
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {selected.size > 0 && (
        <div className="fixed bottom-6 left-1/2 -translate-x-1/2 z-30 bg-night-surface text-ink rounded-xl shadow-xl px-6 py-3 flex items-center gap-4">
          <span className="text-sm font-medium">{selected.size} đã chọn</span>
          <div className="h-5 w-px bg-edge" />
          <select
            className="bg-night-elevated text-ink text-sm rounded-lg px-2 py-1 border border-edge"
            defaultValue="Change Role"
            onChange={(e) => {
              const v = e.target.value;
              if (v && v !== 'Change Role') {
                applyRole(v);
                e.target.value = 'Change Role';
              }
            }}
          >
            <option>Change Role</option>
            <option>Admin</option>
            <option>Contributor</option>
            <option>User</option>
          </select>
          <button onClick={suspend} className="btn-secondary">
            <ShieldAlert className="w-4 h-4" /> Suspend
          </button>
          <button onClick={bulkDelete} className="btn-danger">
            <Trash2 className="w-4 h-4" /> Delete
          </button>
          <button
            onClick={() => setSelected(new Set())}
            className="btn-ghost"
          >
            Huỷ
          </button>
        </div>
      )}
    </div>
  );
};

export default UserManagement;
