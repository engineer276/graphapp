import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';

import PublicLanding from './pages/PublicLanding';
import Login from './pages/Login';
import Register from './pages/Register';
import ForgotPassword from './pages/ForgotPassword';
import ProfilePage from './pages/ProfilePage';
import ChangeRolePage from './pages/ChangeRolePage';
import Notifications from './pages/Notifications';
import ProtectedRoute from './components/ProtectedRoute';
import UserLayout from './pages/User/UserLayout';
import GraphList from './pages/User/GraphList';
import GraphBuilder from './pages/User/GraphBuilder';
import GraphViewer from './pages/User/GraphViewer';
import GraphHistory from './pages/User/GraphHistory';
import ContributorLayout from './pages/Contributor/ContributorLayout';
import AlgorithmList from './pages/Contributor/AlgorithmList';
import AlgorithmEditor from './pages/Contributor/AlgorithmEditor';

import AdminLayout from './pages/Admin/AdminLayout';
import Dashboard from './pages/Admin/Dashboard';
import UserManagement from './pages/Admin/UserManagement';
import AlgorithmApproval from './pages/Admin/AlgorithmApproval';
import UserDetail from './pages/Admin/UserDetail';
import AlgorithmReviewDetail from './pages/Admin/AlgorithmReviewDetail';
import RoleRequests from './pages/Admin/RoleRequests';

function App() {
  return (
    <Router>
      <Toaster position="top-right" />
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />

        <Route
          path="/user/profile"
          element={
            <ProtectedRoute roles={['user', 'contributor', 'admin']}>
              <ProfilePage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/user/change-role"
          element={
            <ProtectedRoute roles={['user']}>
              <ChangeRolePage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/notifications"
          element={
            <ProtectedRoute roles={['user', 'contributor', 'admin']}>
              <Notifications />
            </ProtectedRoute>
          }
        />

        <Route path="/" element={<PublicLanding />} />

        <Route
          path="/admin"
          element={
            <ProtectedRoute roles={['admin']}>
              <AdminLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="dashboard" replace />} />
          <Route path="dashboard" element={<Dashboard />} />
          <Route path="users" element={<UserManagement />} />
          <Route path="users/:id" element={<UserDetail />} />
          <Route path="approvals" element={<AlgorithmApproval />} />
          <Route path="approvals/:id" element={<AlgorithmReviewDetail />} />
          <Route path="role-requests" element={<RoleRequests />} />
        </Route>

        <Route
          path="/user"
          element={
            <ProtectedRoute roles={['user']}>
              <UserLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="graphs" replace />} />
          <Route path="graphs" element={<GraphList />} />
          <Route path="graphs/new" element={<GraphBuilder />} />
          <Route path="graphs/:id" element={<GraphViewer />} />
          <Route path="history" element={<GraphHistory />} />
        </Route>

        <Route
          path="/contributor"
          element={
            <ProtectedRoute roles={['contributor']}>
              <ContributorLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="algorithms" replace />} />
          <Route path="algorithms" element={<AlgorithmList />} />
          <Route path="algorithms/new" element={<AlgorithmEditor />} />
          <Route path="algorithms/:id/edit" element={<AlgorithmEditor />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}

export default App;
