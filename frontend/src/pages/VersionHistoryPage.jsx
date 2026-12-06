import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { workspaceService } from '../services/workspaceService';
import { syncService } from '../services/syncService';
import { useSync } from '../context/SyncContext';
import { formatDateTime, safeJsonParse } from '../utils/dateUtils';
import { saveLocalStateToIndexedDB } from '../state/stateCapture';

export default function VersionHistoryPage() {
  const [searchParams] = useSearchParams();
  const [workspaces, setWorkspaces] = useState([]);
  const [selectedWsId, setSelectedWsId] = useState(searchParams.get('workspaceId') || '');
  const [versions, setVersions] = useState([]);
  const [syncHistory, setSyncHistory] = useState([]);
  const [activityLogs, setActivityLogs] = useState([]);
  const [activeTab, setActiveTab] = useState('versions');
  const [loading, setLoading] = useState(true);
  const { showBanner } = useSync();
  const navigate = useNavigate();

  useEffect(() => {
    async function init() {
      setLoading(true);
      try {
        const [wsList, syncList, actList] = await Promise.all([
          workspaceService.list(),
          syncService.getSyncHistory(),
          workspaceService.getActivity(),
        ]);
        setWorkspaces(wsList);
        setSyncHistory(syncList);
        setActivityLogs(actList);
        const initialId = searchParams.get('workspaceId') || (wsList[0]?.id ? String(wsList[0].id) : '');
        setSelectedWsId(initialId);
      } finally {
        setLoading(false);
      }
    }
    init();
  }, [searchParams]);

  useEffect(() => {
    if (!selectedWsId) return;
    syncService.getVersions(selectedWsId).then(setVersions).catch(() => setVersions([]));
  }, [selectedWsId]);

  const handleRestoreVersion = async (versionId, versionNumber) => {
    if (!window.confirm(`Restore workspace to version v${versionNumber}?`)) return;
    try {
      const updated = await syncService.restoreVersion(selectedWsId, versionId);
      await saveLocalStateToIndexedDB(selectedWsId, {
        ...updated,
        baseVersion: updated.stateVersion,
        isDirty: false,
      }, { pendingSync: false });
      showBanner(`Restored v${versionNumber} as new authoritative state v${updated.stateVersion}.`, 'success');
      const updatedVersions = await syncService.getVersions(selectedWsId);
      setVersions(updatedVersions);
      navigate(`/workspaces/${selectedWsId}/edit?restore=true`);
    } catch (err) {
      showBanner(err.response?.data?.message || 'Failed to restore version.', 'danger');
    }
  };

  return (
    <AppLayout title="Version & Activity History">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h4 className="fw-bold mb-1">Version Snapshots, Sync Audit & Activity Logs</h4>
          <p className="text-muted small mb-0">
            Inspect every saved workspace version and roll back to any prior workflow state.
          </p>
        </div>

        <ul className="nav nav-pills bg-white p-1 rounded-3 shadow-sm">
          <li className="nav-item">
            <button
              className={`nav-link btn-sm ${activeTab === 'versions' ? 'active' : ''}`}
              onClick={() => setActiveTab('versions')}
            >
              State Versions
            </button>
          </li>
          <li className="nav-item">
            <button
              className={`nav-link btn-sm ${activeTab === 'sync' ? 'active' : ''}`}
              onClick={() => setActiveTab('sync')}
            >
              Sync History
            </button>
          </li>
          <li className="nav-item">
            <button
              className={`nav-link btn-sm ${activeTab === 'activity' ? 'active' : ''}`}
              onClick={() => setActiveTab('activity')}
            >
              Activity Logs
            </button>
          </li>
        </ul>
      </div>

      {loading ? (
        <div className="text-center py-5 text-muted">Loading history...</div>
      ) : activeTab === 'versions' ? (
        <div className="card border-0 shadow-sm rounded-4">
          <div className="card-header bg-white border-0 py-3 px-4 d-flex flex-wrap justify-content-between align-items-center gap-2">
            <h6 className="fw-bold mb-0">Workspace Version Timeline</h6>
            <select
              className="form-select form-select-sm"
              style={{ maxWidth: 300 }}
              value={selectedWsId}
              onChange={(e) => setSelectedWsId(e.target.value)}
            >
              {workspaces.map((ws) => (
                <option key={ws.id} value={ws.id}>
                  {ws.title} (v{ws.currentVersion})
                </option>
              ))}
            </select>
          </div>
          <div className="card-body px-4 pb-4 pt-0">
            {versions.length === 0 ? (
              <div className="text-muted small py-3">No version snapshots found for this workspace.</div>
            ) : (
              <div className="list-group list-group-flush">
                {versions.map((ver) => {
                  const snap = safeJsonParse(ver.snapshotJson, {});
                  return (
                    <div key={ver.id} className="list-group-item px-0 py-3">
                      <div className="d-flex flex-wrap justify-content-between align-items-start gap-2">
                        <div>
                          <div className="d-flex align-items-center gap-2 mb-1">
                            <span className="badge bg-primary">v{ver.versionNumber}</span>
                            <span className="badge bg-light text-dark border">{ver.workflowStage}</span>
                            {ver.isRestoredVersion && (
                              <span className="badge bg-info-subtle text-info-emphasis">Restored Snapshot</span>
                            )}
                            <strong className="small">{ver.changeSummary}</strong>
                          </div>
                          <div className="small text-muted">
                            Device: {ver.deviceName} · Created: {formatDateTime(ver.createdAt)}
                          </div>
                          {snap.notesContent && (
                            <div className="small text-secondary mt-1">
                              Notes preview: <em>{snap.notesContent.slice(0, 120)}</em>
                            </div>
                          )}
                        </div>
                        <button
                          className="btn btn-sm btn-outline-primary"
                          onClick={() => handleRestoreVersion(ver.id, ver.versionNumber)}
                        >
                          <i className="bi bi-arrow-counterclockwise me-1"></i>Restore v{ver.versionNumber}
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      ) : activeTab === 'sync' ? (
        <div className="card border-0 shadow-sm rounded-4">
          <div className="card-body p-4">
            <div className="table-responsive">
              <table className="table table-hover align-middle mb-0">
                <thead className="table-light small text-muted">
                  <tr>
                    <th>Workspace</th>
                    <th>Type</th>
                    <th>Status</th>
                    <th>Versions</th>
                    <th>Device</th>
                    <th>Time</th>
                  </tr>
                </thead>
                <tbody className="small">
                  {syncHistory.map((sh) => (
                    <tr key={sh.id}>
                      <td className="fw-semibold">{sh.workspaceTitle}</td>
                      <td>{sh.syncType}</td>
                      <td>
                        <span
                          className={`badge ${
                            sh.syncStatus === 'SYNCED' ? 'bg-success-subtle text-success' : 'bg-warning-subtle text-warning-emphasis'
                          }`}
                        >
                          {sh.syncStatus}
                        </span>
                      </td>
                      <td>v{sh.clientVersion} → v{sh.serverVersion}</td>
                      <td>{sh.deviceName}</td>
                      <td>{formatDateTime(sh.syncedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      ) : (
        <div className="card border-0 shadow-sm rounded-4">
          <div className="card-body p-4">
            <div className="list-group list-group-flush">
              {activityLogs.map((log) => (
                <div key={log.id} className="list-group-item px-0 py-3 d-flex justify-content-between align-items-start">
                  <div>
                    <span className="badge bg-secondary-subtle text-secondary me-2">{log.actionType}</span>
                    <span className="small fw-semibold">{log.description}</span>
                    <div className="small text-muted mt-1">
                      Device: {log.deviceName} {log.workspaceTitle ? `· Workspace: ${log.workspaceTitle}` : ''}
                    </div>
                  </div>
                  <small className="text-muted">{formatDateTime(log.createdAt)}</small>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
