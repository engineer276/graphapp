import React from 'react';
import { BrowserRouter as Router, Routes, Route, Link, Navigate, Outlet } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';
import { Network, Home, List, PlusCircle, Shield } from 'lucide-react';

import HomePage from './pages/HomePage';
import GraphBuilder from './pages/GraphBuilder';
import GraphList from './pages/GraphList';
import GraphViewer from './pages/GraphViewer';
import ContributeLayout from './pages/Contribute/ContributeLayout';
import AdminLayout from './pages/Admin/AdminLayout';
import Dashboard from './pages/Admin/Dashboard';
import UserManagement from './pages/Admin/UserManagement';
import AlgorithmApproval from './pages/Admin/AlgorithmApproval';

import Login from './pages/Login';
import Register from './pages/Register';
import ForgotPassword from './pages/ForgotPassword';
import ContributorDashboard from './pages/Contributor/Dashboard';
import UserDashboard from './pages/User/Dashboard';
import AlgorithmLibrary from './pages/AlgorithmLibrary';
import MyGraph from './pages/MyGraph';

function AppLayout() {
  return (
    <div className="min-h-screen bg-gray-50">
      <Toaster position="top-right" />

      <nav className="border-b bg-white shadow-sm">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-8">
            <Link to="/" className="flex items-center gap-2">
              <Network className="h-8 w-8 text-primary-600" />
              <span className="text-xl font-bold text-gray-900">Graph Algorithm System</span>
            </Link>

            <div className="hidden gap-4 md:flex">
              <Link
                to="/"
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-gray-700 transition-colors hover:bg-gray-100"
              >
                <Home className="h-4 w-4" />
                Home
              </Link>
              <Link
                to="/graphs"
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-gray-700 transition-colors hover:bg-gray-100"
              >
                <List className="h-4 w-4" />
                My Graphs
              </Link>
              <Link
                to="/contribute"
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-gray-700 transition-colors hover:bg-gray-100"
              >
                <PlusCircle className="h-4 w-4" />
                New Algorithm
              </Link>
              <Link
                to="/admin"
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-gray-700 transition-colors hover:bg-gray-100"
              >
                <Shield className="h-4 w-4" />
                Admin
              </Link>
            </div>
          </div>
        </div>
      </nav>

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <Outlet />
      </main>

      <footer className="mt-12 border-t bg-white">
        <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8">
          <p className="text-center text-sm text-gray-600">
            Graph Algorithm System © 2024 - Built with React + D3.js + Spring Boot
          </p>
        </div>
      </footer>
    </div>
  );
}

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/library" element={<AlgorithmLibrary />} />
        <Route path="/my-graph" element={<MyGraph />} />

        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />

        <Route element={<AppLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/builder" element={<GraphBuilder />} />
          <Route path="/graphs" element={<GraphList />} />
          <Route path="/graph/:id" element={<GraphViewer />} />
          <Route path="/contribute" element={<ContributeLayout />} />
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<Navigate to="dashboard" replace />} />
            <Route path="dashboard" element={<Dashboard />} />
            <Route path="users" element={<UserManagement />} />
            <Route path="approvals" element={<AlgorithmApproval />} />
          </Route>
          <Route path="/contributor/dashboard" element={<ContributorDashboard />} />
          <Route path="/user/dashboard" element={<UserDashboard />} />
        </Route>
      </Routes>
    </Router>
  );
}

export default App;
