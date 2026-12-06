import React, { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useSync } from '../context/SyncContext';
import SyncStatusBadge from '../components/SyncStatusBadge';
import { getDeviceName } from '../utils/deviceInfo';

export default function AppLayout({ children, title = 'Dashboard' }) {
  const { user, logout } = useAuth();
  const { pendingConflicts, toastMessage, clearToast, queuedCount } = useSync();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const navItems = [
    { to: '/dashboard', icon: 'bi-speedometer2', label: 'Main Dashboard' },
    { to: '/workspaces/new', icon: 'bi-plus-square', label: 'Create Workspace' },
    { to: '/sessions', icon: 'bi-laptop', label: 'My Active Sessions' },
    { to: '/recovery', icon: 'bi-arrow-counterclockwise', label: 'Cross-Device Recovery' },
    {
      to: '/conflicts',
      icon: 'bi-git',
      label: 'Conflict Resolution',
      badge: pendingConflicts > 0 ? pendingConflicts : null,
    },
    { to: '/versions', icon: 'bi-clock-history', label: 'Version & Sync History' },
    { to: '/settings', icon: 'bi-gear', label: 'User Settings' },
  ];

  return (
    <div className="ss-shell">
      {/* Sidebar */}
      <aside className={`ss-sidebar p-3 ${sidebarOpen ? 'open' : ''}`}>
        <div className="d-flex align-items-center justify-content-between mb-4 px-2">
          <div className="d-flex align-items-center gap-2">
            <div className="bg-primary rounded-3 p-2 d-flex align-items-center justify-content-center">
              <i className="bi bi-layers-half text-white fs-5"></i>
            </div>
            <div>
              <div className="fw-bold text-white lh-1">StateSync</div>
              <small className="text-secondary" style={{ fontSize: '0.72rem' }}>
                Resume Anywhere
              </small>
            </div>
          </div>
          <button
            className="btn btn-sm btn-outline-secondary d-lg-none"
            onClick={() => setSidebarOpen(false)}
          >
            <i className="bi bi-x-lg"></i>
          </button>
        </div>

        <nav className="nav flex-column flex-grow-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <i className={`bi ${item.icon}`}></i>
              <span className="flex-grow-1">{item.label}</span>
              {item.badge && <span className="badge bg-warning text-dark">{item.badge}</span>}
            </NavLink>
          ))}
        </nav>

        <div className="border-top border-secondary pt-3 mt-3 px-2">
          <div className="small text-secondary mb-1">Current Device</div>
          <div className="small text-white text-truncate mb-2">
            <i className="bi bi-pc-display me-1 text-info"></i>
            {getDeviceName()}
          </div>
          {queuedCount > 0 && (
            <div className="badge bg-warning text-dark w-100 mb-2 py-2">
              {queuedCount} offline change(s) queued
            </div>
          )}
          <div className="d-flex align-items-center justify-content-between mt-2">
            <div className="text-truncate me-2">
              <div className="small fw-semibold text-white text-truncate">{user?.fullName || 'User'}</div>
              <div className="text-secondary" style={{ fontSize: '0.75rem' }}>{user?.email}</div>
            </div>
            <button className="btn btn-sm btn-outline-light" onClick={handleLogout} title="Logout">
              <i className="bi bi-box-arrow-right"></i>
            </button>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="ss-main">
        <header className="ss-topbar d-flex align-items-center justify-content-between gap-3">
          <div className="d-flex align-items-center gap-2">
            <button
              className="btn btn-outline-secondary btn-sm d-lg-none"
              onClick={() => setSidebarOpen(true)}
            >
              <i className="bi bi-list fs-5"></i>
            </button>
            <h5 className="mb-0 fw-semibold">{title}</h5>
          </div>
          <SyncStatusBadge />
        </header>

        <main className="p-3 p-md-4 flex-grow-1">
          {toastMessage && (
            <div className={`alert alert-${toastMessage.variant} alert-dismissible fade show shadow-sm`} role="alert">
              <i className="bi bi-info-circle-fill me-2"></i>
              {toastMessage.text}
              <button type="button" className="btn-close" onClick={clearToast}></button>
            </div>
          )}
          {children}
        </main>
      </div>
    </div>
  );
}
