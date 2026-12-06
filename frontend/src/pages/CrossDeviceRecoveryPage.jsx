import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { workspaceService } from '../services/workspaceService';
import { authService } from '../services/authService';
import { formatDateTime, formatRelativeTime } from '../utils/dateUtils';

export default function CrossDeviceRecoveryPage() {
  const [workspaces, setWorkspaces] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    async function load() {
      setLoading(true);
      try {
        const [wsList, sessList] = await Promise.all([
          workspaceService.list(),
          authService.getSessions().catch(() => []),
        ]);
        setWorkspaces(wsList);
        setSessions(sessList);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  const continueSession = (workspaceId) => {
    navigate(`/workspaces/${workspaceId}/edit?restore=true`);
  };

  return (
    <AppLayout title="Cross-Device Recovery">
      <div className="mb-4">
        <h4 className="fw-bold mb-1">Resume Unfinished Workflows Across Devices</h4>
        <p className="text-muted small mb-0">
          Select any previously active workspace to restore its exact workflow stage, selected component, scroll position, form values, and temporary calculations.
        </p>
      </div>

      {loading ? (
        <div className="text-center py-5 text-muted">Scanning recoverable sessions...</div>
      ) : workspaces.length === 0 ? (
        <div className="alert alert-info">No workspaces found. Create a workspace to begin.</div>
      ) : (
        <div className="row g-4">
          {workspaces.map((ws) => {
            const matchingSession = sessions.find((s) => s.workspaceId === ws.id);
            return (
              <div key={ws.id} className="col-md-6 col-xl-4">
                <div className="card border-0 shadow-sm rounded-4 h-100">
                  <div className="card-body p-4 d-flex flex-column">
                    <div className="d-flex justify-content-between align-items-start mb-2">
                      <span className="badge bg-primary-subtle text-primary">{ws.workflowStage}</span>
                      <span className="badge bg-light text-dark border">v{ws.currentVersion}</span>
                    </div>
                    <h5 className="fw-bold mb-1">{ws.title}</h5>
                    <p className="text-muted small flex-grow-1">{ws.description || 'No description provided.'}</p>

                    <div className="bg-light rounded-3 p-3 mb-3 small">
                      <div className="d-flex justify-content-between mb-1">
                        <span className="text-muted">Last Device:</span>
                        <span className="fw-semibold">{ws.lastDeviceName || matchingSession?.deviceName || 'Web Browser'}</span>
                      </div>
                      <div className="d-flex justify-content-between mb-1">
                        <span className="text-muted">Last Synced:</span>
                        <span>{formatRelativeTime(ws.lastSyncedAt || ws.updatedAt)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span className="text-muted">Captured Route:</span>
                        <code>{ws.lastRoute || `/workspaces/${ws.id}/edit`}</code>
                      </div>
                    </div>

                    <button
                      className="btn btn-primary w-100 fw-semibold"
                      onClick={() => continueSession(ws.id)}
                    >
                      <i className="bi bi-arrow-repeat me-1"></i>Continue Previous Session
                    </button>
                    <small className="text-muted text-center mt-2" style={{ fontSize: '0.72rem' }}>
                      Updated: {formatDateTime(ws.updatedAt)}
                    </small>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </AppLayout>
  );
}
