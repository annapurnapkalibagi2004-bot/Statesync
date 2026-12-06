import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { authService } from '../services/authService';
import { formatDateTime, formatRelativeTime } from '../utils/dateUtils';

export default function ActiveSessionsPage() {
  const [sessions, setSessions] = useState([]);
  const [devices, setDevices] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  const loadData = async () => {
    setLoading(true);
    try {
      const [sessData, devData] = await Promise.all([
        authService.getSessions(),
        authService.getDevices(),
      ]);
      setSessions(sessData);
      setDevices(devData);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  return (
    <AppLayout title="My Active Sessions">
      <div className="d-flex justify-content-between align-items-center mb-4">
        <div>
          <h4 className="fw-bold mb-1">Active & Historical Device Sessions</h4>
          <p className="text-muted small mb-0">
            Track every authenticated browser and device connected to your account.
          </p>
        </div>
        <button className="btn btn-outline-primary btn-sm" onClick={loadData}>
          <i className="bi bi-arrow-clockwise me-1"></i>Refresh
        </button>
      </div>

      <div className="row g-4">
        <div className="col-lg-8">
          <div className="card border-0 shadow-sm rounded-4">
            <div className="card-header bg-white border-0 py-3 px-4">
              <h6 className="fw-bold mb-0">User Sessions</h6>
            </div>
            <div className="card-body px-4 pb-4 pt-0">
              {loading ? (
                <div className="text-center py-4 text-muted">Loading sessions...</div>
              ) : sessions.length === 0 ? (
                <div className="text-muted small py-3">No sessions recorded yet.</div>
              ) : (
                <div className="table-responsive">
                  <table className="table align-middle mb-0">
                    <thead className="table-light small text-muted">
                      <tr>
                        <th>Device</th>
                        <th>Workspace</th>
                        <th>Status</th>
                        <th>Last Heartbeat</th>
                        <th className="text-end">Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {sessions.map((s) => (
                        <tr key={s.id}>
                          <td>
                            <div className="fw-semibold small">{s.deviceName}</div>
                            <small className="text-muted">{s.browserInfo || s.deviceType}</small>
                          </td>
                          <td>
                            {s.workspaceTitle ? (
                              <div>
                                <div className="small fw-semibold">{s.workspaceTitle}</div>
                                <span className="badge bg-primary-subtle text-primary">{s.workflowStage}</span>
                              </div>
                            ) : (
                              <span className="text-muted small">{s.lastRoute}</span>
                            )}
                          </td>
                          <td>
                            <span
                              className={`badge ${
                                s.sessionStatus === 'ACTIVE'
                                  ? 'bg-success-subtle text-success'
                                  : s.sessionStatus === 'SUSPENDED'
                                  ? 'bg-warning-subtle text-warning-emphasis'
                                  : 'bg-secondary-subtle text-secondary'
                              }`}
                            >
                              {s.sessionStatus}
                            </span>
                          </td>
                          <td className="small text-muted">
                            <div>{formatRelativeTime(s.lastHeartbeatAt)}</div>
                            <div style={{ fontSize: '0.72rem' }}>{formatDateTime(s.lastHeartbeatAt)}</div>
                          </td>
                          <td className="text-end">
                            {s.workspaceId && (
                              <button
                                className="btn btn-sm btn-outline-primary"
                                onClick={() => navigate(`/workspaces/${s.workspaceId}/edit?restore=true`)}
                              >
                                Resume
                              </button>
                            )}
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

        <div className="col-lg-4">
          <div className="card border-0 shadow-sm rounded-4">
            <div className="card-header bg-white border-0 py-3 px-4">
              <h6 className="fw-bold mb-0">Registered Devices ({devices.length})</h6>
            </div>
            <div className="card-body px-4 pb-4 pt-0">
              {devices.map((dev) => (
                <div key={dev.id} className="border-bottom py-3">
                  <div className="d-flex justify-content-between">
                    <strong className="small">{dev.deviceName}</strong>
                    <span className="badge bg-light text-dark border">{dev.deviceType}</span>
                  </div>
                  <div className="text-muted small">{dev.browserInfo} · {dev.osInfo}</div>
                  <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                    ID: <code>{dev.deviceIdentifier}</code>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
