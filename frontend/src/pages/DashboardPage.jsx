import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { workspaceService } from '../services/workspaceService';
import { useSync } from '../context/SyncContext';
import { formatDateTime, formatRelativeTime } from '../utils/dateUtils';
import { idbGetAll, STORES } from '../offline/indexedDB';

export default function DashboardPage() {
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [offlineWorkspaces, setOfflineWorkspaces] = useState([]);
  const { isOnline, queuedCount, pendingConflicts, lastWsEvent } = useSync();
  const navigate = useNavigate();

  const loadDashboard = async () => {
    setLoading(true);
    try {
      if (navigator.onLine) {
        const data = await workspaceService.getDashboardSummary();
        setSummary(data);
      } else {
        const cached = await idbGetAll(STORES.WORKSPACES_CACHE);
        setOfflineWorkspaces(cached);
      }
    } catch {
      const cached = await idbGetAll(STORES.WORKSPACES_CACHE);
      setOfflineWorkspaces(cached);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, [lastWsEvent]);

  const recentWorkspaces = summary?.recentWorkspaces || offlineWorkspaces;
  const recoverable = summary?.latestRecoverableSession;

  const handleContinueWorking = () => {
    if (recoverable?.workspaceId) {
      navigate(`/workspaces/${recoverable.workspaceId}/edit?restore=true`);
    } else if (recentWorkspaces.length > 0) {
      navigate(`/workspaces/${recentWorkspaces[0].id}/edit?restore=true`);
    } else {
      navigate('/workspaces/new');
    }
  };

  const handleDeleteWorkspace = async (id) => {
    if (!window.confirm('Delete this workspace and all its saved versions?')) return;
    await workspaceService.remove(id);
    loadDashboard();
  };

  return (
    <AppLayout title="Main Dashboard">
      {/* Cross-device Continue Session Banner */}
      {recoverable && (
        <div className="alert alert-primary border-0 shadow-sm d-flex flex-wrap align-items-center justify-content-between gap-3 rounded-4 mb-4">
          <div className="d-flex align-items-center gap-3">
            <div className="bg-primary text-white rounded-3 p-2 px-3">
              <i className="bi bi-arrow-repeat fs-4"></i>
            </div>
            <div>
              <div className="fw-bold">Unfinished Session Ready to Resume</div>
              <div className="small">
                Workspace <strong>{recoverable.workspaceTitle}</strong> ({recoverable.workflowStage}) was last active on{' '}
                <strong>{recoverable.deviceName}</strong> ({formatRelativeTime(recoverable.lastHeartbeatAt)}).
              </div>
            </div>
          </div>
          <button
            className="btn btn-primary fw-semibold px-4"
            onClick={() => navigate(`/workspaces/${recoverable.workspaceId}/edit?restore=true`)}
          >
            <i className="bi bi-play-fill me-1"></i>Continue Working
          </button>
        </div>
      )}

      {/* Action Header */}
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
        <div>
          <h4 className="fw-bold mb-1">Workspace Overview</h4>
          <p className="text-muted small mb-0">
            Real-time state capture, offline IndexedDB resilience, and multi-device synchronization.
          </p>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-outline-primary" onClick={handleContinueWorking}>
            <i className="bi bi-play-circle me-1"></i>Continue Working
          </button>
          <Link to="/workspaces/new" className="btn btn-primary">
            <i className="bi bi-plus-lg me-1"></i>Create Workspace
          </Link>
        </div>
      </div>

      {/* Stat Cards */}
      <div className="row g-3 mb-4">
        <div className="col-sm-6 col-xl-3">
          <div className="ss-stat-card p-3 h-100">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <span className="text-muted small fw-semibold">Total Workspaces</span>
              <i className="bi bi-kanban text-primary fs-5"></i>
            </div>
            <h3 className="fw-bold mb-1">{summary?.totalWorkspaces ?? recentWorkspaces.length}</h3>
            <small className="text-muted">Protected by user isolation</small>
          </div>
        </div>

        <div className="col-sm-6 col-xl-3">
          <div className="ss-stat-card p-3 h-100">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <span className="text-muted small fw-semibold">Active Sessions</span>
              <i className="bi bi-laptop text-info fs-5"></i>
            </div>
            <h3 className="fw-bold mb-1">{summary?.activeSessions ?? (isOnline ? 1 : 0)}</h3>
            <small className="text-muted">{summary?.devices?.length ?? 1} registered device(s)</small>
          </div>
        </div>

        <div className="col-sm-6 col-xl-3">
          <div className="ss-stat-card p-3 h-100">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <span className="text-muted small fw-semibold">Unsaved / Queued</span>
              <i className="bi bi-hdd-stack text-warning fs-5"></i>
            </div>
            <h3 className="fw-bold mb-1">{(summary?.unsavedChangesCount ?? 0) + queuedCount}</h3>
            <small className="text-muted">
              {queuedCount > 0 ? `${queuedCount} queued in IndexedDB` : 'All changes captured'}
            </small>
          </div>
        </div>

        <div className="col-sm-6 col-xl-3">
          <div className="ss-stat-card p-3 h-100">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <span className="text-muted small fw-semibold">Last Synchronization</span>
              <i className="bi bi-cloud-check text-success fs-5"></i>
            </div>
            <h5 className="fw-bold mb-1">{formatRelativeTime(summary?.lastSynchronization)}</h5>
            <small className="text-muted">
              {pendingConflicts > 0 ? (
                <Link to="/conflicts" className="text-warning fw-semibold text-decoration-none">
                  {pendingConflicts} conflict(s) pending
                </Link>
              ) : (
                'Zero conflicts'
              )}
            </small>
          </div>
        </div>
      </div>

      <div className="row g-4">
        {/* Recent Workspaces */}
        <div className="col-lg-8">
          <div className="card border-0 shadow-sm rounded-4">
            <div className="card-header bg-white border-0 py-3 px-4 d-flex justify-content-between align-items-center">
              <h6 className="fw-bold mb-0">Recent Workspaces</h6>
              <Link to="/recovery" className="small text-decoration-none fw-semibold">
                Cross-Device Recovery <i className="bi bi-arrow-right"></i>
              </Link>
            </div>
            <div className="card-body px-4 pb-4 pt-0">
              {loading ? (
                <div className="text-center py-4 text-muted">Loading workspaces...</div>
              ) : recentWorkspaces.length === 0 ? (
                <div className="text-center py-5">
                  <i className="bi bi-folder-plus fs-1 text-muted d-block mb-2"></i>
                  <p className="text-muted mb-3">No workspaces created yet.</p>
                  <Link to="/workspaces/new" className="btn btn-primary btn-sm">
                    Create Your First Workspace
                  </Link>
                </div>
              ) : (
                <div className="table-responsive">
                  <table className="table table-hover align-middle mb-0">
                    <thead className="table-light small text-muted">
                      <tr>
                        <th>Workspace</th>
                        <th>Stage</th>
                        <th>Version</th>
                        <th>Last Device</th>
                        <th className="text-end">Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {recentWorkspaces.map((ws) => (
                        <tr key={ws.id}>
                          <td>
                            <div className="fw-semibold">{ws.title}</div>
                            <small className="text-muted">{ws.category}</small>
                          </td>
                          <td>
                            <span className="badge bg-primary-subtle text-primary">{ws.workflowStage}</span>
                          </td>
                          <td>
                            <span className="badge bg-light text-dark border">v{ws.currentVersion}</span>
                          </td>
                          <td className="small text-muted">
                            <div>{ws.lastDeviceName || 'Web Browser'}</div>
                            <div>{formatRelativeTime(ws.lastSyncedAt || ws.updatedAt)}</div>
                          </td>
                          <td className="text-end">
                            <div className="btn-group btn-group-sm">
                              <button
                                className="btn btn-primary"
                                onClick={() => navigate(`/workspaces/${ws.id}/edit?restore=true`)}
                              >
                                Open
                              </button>
                              <button
                                className="btn btn-outline-danger"
                                onClick={() => handleDeleteWorkspace(ws.id)}
                                title="Delete workspace"
                              >
                                <i className="bi bi-trash"></i>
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
          </div>
        </div>

        {/* Device Synchronization Status */}
        <div className="col-lg-4">
          <div className="card border-0 shadow-sm rounded-4 h-100">
            <div className="card-header bg-white border-0 py-3 px-4">
              <h6 className="fw-bold mb-0">Device Synchronization Status</h6>
            </div>
            <div className="card-body px-4 pb-4 pt-0">
              {(!summary?.devices || summary.devices.length === 0) ? (
                <div className="text-muted small py-3">
                  Device info will appear when connected to the server.
                </div>
              ) : (
                <div className="list-group list-group-flush">
                  {summary.devices.map((dev) => (
                    <div key={dev.id} className="list-group-item px-0 py-3">
                      <div className="d-flex justify-content-between align-items-start">
                        <div>
                          <div className="fw-semibold small">
                            <i className="bi bi-display me-2 text-primary"></i>
                            {dev.deviceName}
                          </div>
                          <small className="text-muted d-block">
                            {dev.browserInfo || 'Browser'} · {dev.osInfo || 'OS'}
                          </small>
                          <small className="text-muted">Seen: {formatDateTime(dev.lastSeenAt)}</small>
                        </div>
                        <span className={`badge ${dev.isActive ? 'bg-success-subtle text-success' : 'bg-secondary-subtle text-secondary'}`}>
                          {dev.isActive ? 'Active' : 'Idle'}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
