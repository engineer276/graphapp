import { Navigate, useLocation } from 'react-router-dom';
import toast from 'react-hot-toast';
import { useAuthStore } from '../store/authStore';

// ponytail: hierarchical role check — admin can reach contributor & user pages, etc.
const ROLE_HIERARCHY = {
  admin: ['admin', 'contributor', 'user'],
  contributor: ['contributor', 'user'],
  user: ['user'],
};

export default function ProtectedRoute({ roles, children }) {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const location = useLocation();

  if (!token || !user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (roles && !ROLE_HIERARCHY[user.role]?.some((r) => roles.includes(r))) {
    toast.error("You don't have access to this page");
    return <Navigate to="/" replace />;
  }

  return children;
}
