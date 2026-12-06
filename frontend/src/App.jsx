import React, { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { SyncProvider } from './context/SyncContext';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import DashboardPage from './pages/DashboardPage';
import CreateWorkspacePage from './pages/CreateWorkspacePage';
import WorkspaceEditorPage from './pages/WorkspaceEditorPage';
import ActiveSessionsPage from './pages/ActiveSessionsPage';
import CrossDeviceRecoveryPage from './pages/CrossDeviceRecoveryPage';
import ConflictResolutionPage from './pages/ConflictResolutionPage';
import VersionHistoryPage from './pages/VersionHistoryPage';
import SettingsPage from './pages/SettingsPage';
import { saveLastRouteMeta } from './state/stateCapture';

function RouteTracker() {
  const location = useLocation();
  const { isAuthenticated } = useAuth();

  useEffect(() => {
    if (isAuthenticated && !['/login', '/register'].includes(location.pathname)) {
      saveLastRouteMeta(location.pathname + location.search).catch(() => {});
    }
  }, [location, isAuthenticated]);

  return null;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <SyncProvider>
          <RouteTracker />
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/workspaces/new"
              element={
                <ProtectedRoute>
                  <CreateWorkspacePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/workspaces/:id/edit"
              element={
                <ProtectedRoute>
                  <WorkspaceEditorPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/sessions"
              element={
                <ProtectedRoute>
                  <ActiveSessionsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/recovery"
              element={
                <ProtectedRoute>
                  <CrossDeviceRecoveryPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/conflicts"
              element={
                <ProtectedRoute>
                  <ConflictResolutionPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/versions"
              element={
                <ProtectedRoute>
                  <VersionHistoryPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/settings"
              element={
                <ProtectedRoute>
                  <SettingsPage />
                </ProtectedRoute>
              }
            />

            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </SyncProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
