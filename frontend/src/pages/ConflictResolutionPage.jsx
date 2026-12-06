import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { syncService } from '../services/syncService';
import { useSync } from '../context/SyncContext';
import { formatDateTime, safeJsonParse } from '../utils/dateUtils';
import { saveLocalStateToIndexedDB } from '../state/stateCapture';

export default function ConflictResolutionPage() {
  const [conflicts, setConflicts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedConflict, setSelectedConflict] = useState(null);
  const [mergeNotes, setMergeNotes] = useState('');
  const [mergeStage, setMergeStage] = useState('IMPLEMENTATION');
  const [versions, setVersions] = useState([]);
  const [restoreVersionNumber, setRestoreVersionNumber] = useState('');
  const [resolving, setResolving] = useState(false);
  const { showBanner, refreshQueueAndStatus } = useSync();
  const navigate = useNavigate();

  const loadConflicts = async () => {
    setLoading(true);
    try {
      const data = await syncService.getConflicts();
      setConflicts(data);
      const firstPending = data.find((c) => c.resolutionStatus === 'PENDING') || data[0] || null;
      setSelectedConflict(firstPending);
      if (firstPending) {
        const serverObj = safeJsonParse(firstPending.serverStateJson, {});
        const clientObj = safeJsonParse(firstPending.clientStateJson, {});
        setMergeNotes(
          `${serverObj.notesContent || ''}\n--- Merged from ${firstPending.sourceDeviceName} ---\n${clientObj.notesContent || ''}`.trim()
        );
        setMergeStage(serverObj.workflowStage || clientObj.workflowStage || 'IMPLEMENTATION');
        syncService.getVersions(firstPending.workspaceId).then((vers) => {
          setVersions(vers);
          if (vers.length > 0) setRestoreVersionNumber(String(vers[0].versionNumber));
        }).catch(() => setVersions([]));
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadConflicts();
  }, []);

  const handleResolve = async (choice) => {
    if (!selectedConflict) return;
    setResolving(true);
    try {
      const serverObj = safeJsonParse(selectedConflict.serverStateJson, {});
      const payload = {
        conflictId: selectedConflict.id,
        resolutionChoice: choice,
      };

      if (choice === 'MANUAL_MERGE') {
        payload.mergedState = {
          workspaceId: selectedConflict.workspaceId,
          currentRoute: serverObj.currentRoute,
          selectedComponent: serverObj.selectedComponent,
          scrollX: serverObj.scrollX || 0,
          scrollY: serverObj.scrollY || 0,
          workflowStage: mergeStage,
          formValuesJson: serverObj.formValuesJson,
          componentsJson: serverObj.componentsJson,
          tasksJson: serverObj.tasksJson,
          notesContent: mergeNotes,
          tempCalculationsJson: serverObj.tempCalculationsJson,
        };
      } else if (choice === 'RESTORE_VERSION') {
        payload.restoreVersionNumber = Number(restoreVersionNumber);
      }

      const resolvedState = await syncService.resolveConflict(payload);
      await saveLocalStateToIndexedDB(resolvedState.workspaceId, {
        ...resolvedState,
        baseVersion: resolvedState.stateVersion,
        isDirty: false,
      }, { pendingSync: false });
      await refreshQueueAndStatus();
      showBanner(`Conflict resolved via ${choice}. Workspace is now at v${resolvedState.stateVersion}.`, 'success');
      await loadConflicts();
    } catch (err) {
      showBanner(err.response?.data?.message || 'Failed to resolve conflict.', 'danger');
    } finally {
      setResolving(false);
    }
  };

  const diffData = selectedConflict ? safeJsonParse(selectedConflict.diffSummaryJson, { differences: [] }) : { differences: [] };
  const serverState = selectedConflict ? safeJsonParse(selectedConflict.serverStateJson, {}) : {};
  const clientState = selectedConflict ? safeJsonParse(selectedConflict.clientStateJson, {}) : {};

  return (
    <AppLayout title="Conflict Resolution">
      <div className="d-flex justify-content-between align-items-center mb-4">
        <div>
          <h4 className="fw-bold mb-1">Intelligent Conflict Detection & Resolution</h4>
          <p className="text-muted small mb-0">
            Compare simultaneous edits across devices by version & field diff without silently overwriting newer work.
          </p>
        </div>
        <button className="btn btn-outline-primary btn-sm" onClick={loadConflicts}>
          <i className="bi bi-arrow-clockwise me-1"></i>Refresh
        </button>
      </div>

      {loading ? (
        <div className="text-center py-5 text-muted">Loading conflict records...</div>
      ) : conflicts.length === 0 ? (
        <div className="card border-0 shadow-sm rounded-4 p-5 text-center">
          <i className="bi bi-shield-check text-success fs-1 mb-2"></i>
          <h5>No Conflicts Detected</h5>
          <p className="text-muted small mb-0">All devices and workspaces are cleanly synchronized.</p>
        </div>
      ) : (
        <div className="row g-4">
          {/* Conflict List */}
          <div className="col-lg-4">
            <div className="card border-0 shadow-sm rounded-4">
              <div className="card-header bg-white border-0 py-3 px-4">
                <h6 className="fw-bold mb-0">Conflict History ({conflicts.length})</h6>
              </div>
              <div className="list-group list-group-flush">
                {conflicts.map((c) => (
                  <button
                    key={c.id}
                    type="button"
                    className={`list-group-item list-group-item-action p-3 ${selectedConflict?.id === c.id ? 'active' : ''}`}
                    onClick={() => setSelectedConflict(c)}
                  >
                    <div className="d-flex justify-content-between align-items-center mb-1">
                      <strong className="small">{c.workspaceTitle}</strong>
                      <span
                        className={`badge ${
                          c.resolutionStatus === 'PENDING' ? 'bg-warning text-dark' : 'bg-success'
                        }`}
                      >
                        {c.resolutionStatus}
                      </span>
                    </div>
                    <div className="small opacity-75">
                      Client v{c.clientVersion} vs Server v{c.serverVersion}
                    </div>
                    <div style={{ fontSize: '0.72rem' }} className="opacity-75">
                      Detected: {formatDateTime(c.detectedAt)}
                    </div>
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* Conflict Diff & Resolution Controls */}
          <div className="col-lg-8">
            {selectedConflict && (
              <div className="card border-0 shadow-sm rounded-4">
                <div className="card-body p-4">
                  <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3 pb-3 border-bottom">
                    <div>
                      <h5 className="fw-bold mb-1">
                        {selectedConflict.workspaceTitle} — Conflict #{selectedConflict.id}
                      </h5>
                      <small className="text-muted">
                        Incoming: <strong>{selectedConflict.sourceDeviceName}</strong> (base v{selectedConflict.clientVersion}) vs
                        Server: <strong>{selectedConflict.targetDeviceName}</strong> (v{selectedConflict.serverVersion})
                      </small>
                    </div>
                    <button
                      className="btn btn-sm btn-outline-secondary"
                      onClick={() => navigate(`/workspaces/${selectedConflict.workspaceId}/edit`)}
                    >
                      Open Workspace
                    </button>
                  </div>

                  {/* Field-by-field Diff Table */}
                  <h6 className="fw-bold mb-2">Detected State Differences ({diffData.differences?.length || 0})</h6>
                  <div className="table-responsive mb-4">
                    <table className="table table-bordered table-sm align-middle">
                      <thead className="table-light small">
                        <tr>
                          <th>Field</th>
                          <th>Server Version (v{selectedConflict.serverVersion})</th>
                          <th>Incoming Device (base v{selectedConflict.clientVersion})</th>
                        </tr>
                      </thead>
                      <tbody className="small">
                        {(diffData.differences || []).length === 0 ? (
                          <tr>
                            <td colSpan={3} className="text-center text-muted">
                              Metadata/version mismatch with identical content.
                            </td>
                          </tr>
                        ) : (
                          diffData.differences.map((d, idx) => (
                            <tr key={idx}>
                              <td className="fw-semibold">{d.field}</td>
                              <td className="bg-success-subtle text-break">{d.serverValue || <em>(empty)</em>}</td>
                              <td className="bg-warning-subtle text-break">{d.clientValue || <em>(empty)</em>}</td>
                            </tr>
                          ))
                        )}
                      </tbody>
                    </table>
                  </div>

                  {selectedConflict.resolutionStatus === 'PENDING' ? (
                    <div>
                      <div className="p-3 bg-light rounded-3 mb-3">
                        <h6 className="fw-bold small mb-2">Manual Merge Editor (Optional)</h6>
                        <div className="mb-2">
                          <label className="form-label small fw-semibold">Merged Workflow Stage</label>
                          <select
                            className="form-select form-select-sm"
                            value={mergeStage}
                            onChange={(e) => setMergeStage(e.target.value)}
                          >
                            <option value="PLANNING">PLANNING</option>
                            <option value="DESIGN">DESIGN</option>
                            <option value="IMPLEMENTATION">IMPLEMENTATION</option>
                            <option value="REVIEW">REVIEW</option>
                            <option value="COMPLETED">COMPLETED</option>
                          </select>
                        </div>
                        <div>
                          <label className="form-label small fw-semibold">Merged Notes Content</label>
                          <textarea
                            className="form-control form-control-sm"
                            rows={4}
                            value={mergeNotes}
                            onChange={(e) => setMergeNotes(e.target.value)}
                          />
                        </div>
                      </div>

                      <div className="d-flex flex-wrap gap-2">
                        <button
                          className="btn btn-success"
                          disabled={resolving}
                          onClick={() => handleResolve('KEEP_SERVER')}
                        >
                          <i className="bi bi-cloud-check me-1"></i>Keep Latest Server (v{selectedConflict.serverVersion})
                        </button>
                        <button
                          className="btn btn-warning"
                          disabled={resolving}
                          onClick={() => handleResolve('USE_CLIENT')}
                        >
                          <i className="bi bi-laptop me-1"></i>Use Incoming Device State
                        </button>
                        <button
                          className="btn btn-primary"
                          disabled={resolving}
                          onClick={() => handleResolve('MANUAL_MERGE')}
                        >
                          <i className="bi bi-intersect me-1"></i>Save Manual Merge
                        </button>
                      </div>

                      {versions.length > 0 && (
                        <div className="d-flex flex-wrap align-items-center gap-2 mt-3 pt-3 border-top">
                          <span className="small fw-semibold text-muted">Or Restore Earlier Version:</span>
                          <select
                            className="form-select form-select-sm"
                            style={{ maxWidth: 240 }}
                            value={restoreVersionNumber}
                            onChange={(e) => setRestoreVersionNumber(e.target.value)}
                          >
                            {versions.map((v) => (
                              <option key={v.id} value={v.versionNumber}>
                                v{v.versionNumber} · {v.workflowStage}
                              </option>
                            ))}
                          </select>
                          <button
                            className="btn btn-outline-secondary btn-sm"
                            disabled={resolving || !restoreVersionNumber}
                            onClick={() => handleResolve('RESTORE_VERSION')}
                          >
                            Restore Version
                          </button>
                        </div>
                      )}
                    </div>
                  ) : (
                    <div className="alert alert-success mb-0">
                      <i className="bi bi-check-circle-fill me-2"></i>
                      Resolved using <strong>{selectedConflict.resolutionChoice}</strong> on{' '}
                      {formatDateTime(selectedConflict.resolvedAt)}.
                      <div className="small mt-1 text-muted">
                        Server notes at conflict time: {serverState.notesContent?.slice(0, 80)} | Client notes: {clientState.notesContent?.slice(0, 80)}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </AppLayout>
  );
}
