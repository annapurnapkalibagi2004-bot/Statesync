import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { workspaceService } from '../services/workspaceService';
import { syncService } from '../services/syncService';
import { authService } from '../services/authService';
import { useSync } from '../context/SyncContext';
import { useAutoSave } from '../hooks/useAutoSave';
import {
  buildStatePayload,
  loadLocalStateFromIndexedDB,
  restoreScrollPosition,
  saveLocalStateToIndexedDB,
} from '../state/stateCapture';
import { safeJsonParse, formatRelativeTime } from '../utils/dateUtils';

const STAGES = ['PLANNING', 'DESIGN', 'IMPLEMENTATION', 'REVIEW', 'COMPLETED'];

const DEFAULT_COMPONENTS = [
  { id: 'comp-tasks', type: 'TASK_BOARD', title: 'Workflow Tasks', w: 6 },
  { id: 'comp-calc', type: 'CALCULATOR', title: 'Temporary Cost & Metric Estimator', w: 6 },
  { id: 'comp-notes', type: 'NOTES', title: 'Session Notes & Unsaved Draft', w: 12 },
];

export default function WorkspaceEditorPage() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { syncNow, isOnline, showBanner, lastWsEvent } = useSync();

  const [workspace, setWorkspace] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [restoredBanner, setRestoredBanner] = useState('');
  const [conflictBanner, setConflictBanner] = useState(null);

  // Full captured workflow & UI state
  const [workflowStage, setWorkflowStage] = useState('PLANNING');
  const [selectedComponent, setSelectedComponent] = useState('comp-tasks');
  const [components, setComponents] = useState(DEFAULT_COMPONENTS);
  const [tasks, setTasks] = useState([]);
  const [notesContent, setNotesContent] = useState('');
  const [formValues, setFormValues] = useState({
    projectLead: '',
    targetMilestone: '',
    priorityLevel: 'MEDIUM',
    notesDraft: '',
  });
  const [tempCalculations, setTempCalculations] = useState({
    baseAmount: 1000,
    taxRate: 10,
    discount: 50,
    estimatedTotal: 1050,
  });
  const [baseVersion, setBaseVersion] = useState(1);
  const [isDirty, setIsDirty] = useState(false);
  const [lastSavedLocalAt, setLastSavedLocalAt] = useState(null);
  const [newTaskTitle, setNewTaskTitle] = useState('');
  const [newComponentType, setNewComponentType] = useState('FORM_CARD');
  const [newComponentTitle, setNewComponentTitle] = useState('');
  const [showMetaModal, setShowMetaModal] = useState(false);
  const [metaForm, setMetaForm] = useState({ title: '', description: '', category: 'Engineering' });

  const hydratedRef = useRef(false);
  const scrollTimerRef = useRef(null);
  const baseVersionRef = useRef(1);
  const isDirtyRef = useRef(false);

  const applyLoadedState = useCallback((stateObj, showRestoreMsg = false, customMsg = null) => {
    setWorkflowStage(stateObj.workflowStage || 'PLANNING');
    setSelectedComponent(stateObj.selectedComponent || 'comp-tasks');
    const parsedComps = safeJsonParse(stateObj.componentsJson, DEFAULT_COMPONENTS);
    setComponents(Array.isArray(parsedComps) && parsedComps.length ? parsedComps : DEFAULT_COMPONENTS);
    setTasks(safeJsonParse(stateObj.tasksJson, []));
    setNotesContent(stateObj.notesContent || '');
    setFormValues(
      safeJsonParse(stateObj.formValuesJson, {
        projectLead: '',
        targetMilestone: '',
        priorityLevel: 'MEDIUM',
        notesDraft: '',
      })
    );
    setTempCalculations(
      safeJsonParse(stateObj.tempCalculationsJson, {
        baseAmount: 0,
        taxRate: 0,
        discount: 0,
        estimatedTotal: 0,
      })
    );
    const ver = stateObj.stateVersion ?? stateObj.baseVersion ?? 1;
    const dirty = Boolean(stateObj.isDirty || stateObj.pendingSync);
    baseVersionRef.current = ver;
    isDirtyRef.current = dirty;
    setBaseVersion(ver);
    setIsDirty(dirty);

    if (showRestoreMsg) {
      setRestoredBanner(customMsg || 'Your previous session has been restored. Continue where you left off.');
    }

    if (stateObj.scrollX || stateObj.scrollY) {
      setTimeout(() => restoreScrollPosition(stateObj.scrollX, stateObj.scrollY), 150);
    }
  }, []);

  // Load workspace + state (with IndexedDB local recovery if unsynced/offline)
  useEffect(() => {
    let active = true;
    hydratedRef.current = false;

    async function load() {
      setLoading(true);
      setError('');
      try {
        const localDraft = await loadLocalStateFromIndexedDB(id);
        const wantRestore = searchParams.get('restore') === 'true';

        if (!navigator.onLine) {
          if (localDraft) {
            if (!active) return;
            setWorkspace({ id: Number(id), title: localDraft.workspaceTitle || `Workspace #${id}`, currentVersion: localDraft.baseVersion });
            applyLoadedState(
              localDraft,
              true,
              'Your previous offline session has been restored from IndexedDB. Continue where you left off.'
            );
            hydratedRef.current = true;
            setLoading(false);
            return;
          }
          throw new Error('You are offline and no local cache exists for this workspace.');
        }

        const wsData = await workspaceService.getById(id);
        let serverState;
        let restoreMessage = null;

        if (wantRestore) {
          const restored = await syncService.restoreSession(id);
          serverState = restored.state;
          restoreMessage = restored.message;
        } else {
          serverState = await syncService.getState(id);
        }

        if (!active) return;
        setWorkspace(wsData);
        setMetaForm({
          title: wsData.title || '',
          description: wsData.description || '',
          category: wsData.category || 'Engineering',
        });

        // If IndexedDB holds unsaved/pending local edits newer than or matching this session, prefer local draft
        if (localDraft && localDraft.pendingSync) {
          applyLoadedState(
            localDraft,
            true,
            'Recovered unsynced local changes from IndexedDB. Continue where you left off.'
          );
        } else {
          applyLoadedState(serverState, wantRestore || Boolean(serverState?.stateVersion > 1), restoreMessage);
        }

        authService.sendHeartbeat(Number(id), `/workspaces/${id}/edit`).catch(() => {});
        hydratedRef.current = true;
      } catch (err) {
        if (!active) return;
        if (err.response?.status === 403) {
          setError('Access Denied: You do not have permission to view or edit another user’s workspace.');
        } else {
          setError(err.response?.data?.message || err.message || 'Failed to load workspace.');
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    load();
    return () => {
      active = false;
    };
  }, [id, searchParams, applyLoadedState]);

  // Listen for WebSocket remote updates
  useEffect(() => {
    if (lastWsEvent && Number(lastWsEvent.workspaceId) === Number(id)) {
      if (lastWsEvent.eventType === 'VERSION_RESTORED' || lastWsEvent.eventType === 'CONFLICT_RESOLVED') {
        if (lastWsEvent.payload) {
          applyLoadedState(lastWsEvent.payload, true, 'Workspace updated from remote synchronization.');
        }
      }
    }
  }, [lastWsEvent, id, applyLoadedState]);

  const currentPayload = useMemo(() => {
    const base = Number(tempCalculations.baseAmount) || 0;
    const tax = Number(tempCalculations.taxRate) || 0;
    const discount = Number(tempCalculations.discount) || 0;
    const computedTotal = Math.max(0, +(base + (base * tax) / 100 - discount).toFixed(2));

    const calcObj = { ...tempCalculations, estimatedTotal: computedTotal };

    return buildStatePayload({
      workspaceId: id,
      currentRoute: `/workspaces/${id}/edit`,
      selectedComponent,
      scrollX: window.scrollX,
      scrollY: window.scrollY,
      formValues,
      unsavedChanges: {
        hasDraft: isDirty,
        modifiedFields: Object.keys(formValues).filter((k) => Boolean(formValues[k])),
      },
      components,
      tasks,
      notesContent,
      tempCalculations: calcObj,
      workflowStage,
      isDirty,
      baseVersion,
      changeSummary: `Stage ${workflowStage} · ${tasks.length} tasks`,
    });
  }, [id, selectedComponent, formValues, isDirty, components, tasks, notesContent, tempCalculations, workflowStage, baseVersion]);

  const handleLocalSave = useCallback(async () => {
    if (!hydratedRef.current) return;
    isDirtyRef.current = true;
    await saveLocalStateToIndexedDB(id, { ...currentPayload, baseVersion: baseVersionRef.current, workspaceTitle: workspace?.title }, { pendingSync: true });
    setLastSavedLocalAt(new Date().toISOString());
    setIsDirty(true);
  }, [id, currentPayload, workspace?.title]);

  const handleRemoteSync = useCallback(async (manual = false) => {
    if (!hydratedRef.current) return;
    if (!manual && !isDirtyRef.current) return;
    try {
      const payloadToSend = {
        ...currentPayload,
        baseVersion: baseVersionRef.current,
        syncType: manual ? 'MANUAL_SYNC' : 'AUTO_SYNC',
      };
      const res = await syncNow(id, payloadToSend);
      if (res.status === 'SYNCED') {
        baseVersionRef.current = res.state.stateVersion;
        isDirtyRef.current = false;
        setBaseVersion(res.state.stateVersion);
        setIsDirty(false);
        setConflictBanner(null);
        if (manual) showBanner(`Saved & synced version v${res.state.stateVersion}.`, 'success');
      } else if (res.status === 'OFFLINE_QUEUED') {
        isDirtyRef.current = true;
        setIsDirty(true);
        if (manual) showBanner('Saved offline in IndexedDB queue. Will sync automatically when online.', 'warning');
      } else if (res.status === 'CONFLICT') {
        setConflictBanner(res.conflict);
      }
    } catch (err) {
      showBanner(err.response?.data?.message || 'Sync error occurred.', 'danger');
    }
  }, [currentPayload, id, syncNow, showBanner]);

  // Auto-save to IndexedDB immediately + debounce backend sync every 1.8s
  useAutoSave({
    enabled: hydratedRef.current && !loading && !error,
    delayMs: 1800,
    deps: [workflowStage, selectedComponent, components, tasks, notesContent, formValues, tempCalculations],
    onLocalSave: handleLocalSave,
    onRemoteSync: () => handleRemoteSync(false),
  });

  // Capture scroll position smoothly & persist locally on scroll + beforeunload
  useEffect(() => {
    const onScroll = () => {
      if (!hydratedRef.current) return;
      if (scrollTimerRef.current) clearTimeout(scrollTimerRef.current);
      scrollTimerRef.current = setTimeout(() => {
        saveLocalStateToIndexedDB(id, {
          ...currentPayload,
          scrollX: Math.round(window.scrollX),
          scrollY: Math.round(window.scrollY),
          workspaceTitle: workspace?.title,
        }, { pendingSync: isDirty });
      }, 350);
    };

    const onBeforeUnload = () => {
      if (hydratedRef.current) {
        saveLocalStateToIndexedDB(id, {
          ...currentPayload,
          scrollX: Math.round(window.scrollX),
          scrollY: Math.round(window.scrollY),
          workspaceTitle: workspace?.title,
        }, { pendingSync: true });
      }
    };

    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('beforeunload', onBeforeUnload);
    return () => {
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('beforeunload', onBeforeUnload);
    };
  }, [id, currentPayload, workspace?.title, isDirty]);

  const addTask = (e) => {
    e.preventDefault();
    if (!newTaskTitle.trim()) return;
    setTasks((prev) => [
      ...prev,
      { id: 't-' + Date.now(), title: newTaskTitle.trim(), done: false, priority: 'MEDIUM' },
    ]);
    setNewTaskTitle('');
  };

  const toggleTask = (taskId) => {
    setTasks((prev) => prev.map((t) => (t.id === taskId ? { ...t, done: !t.done } : t)));
  };

  const removeTask = (taskId) => {
    setTasks((prev) => prev.filter((t) => t.id !== taskId));
  };

  const addComponent = (e) => {
    e.preventDefault();
    const title = newComponentTitle.trim() || `Custom ${newComponentType}`;
    const newComp = { id: 'comp-' + Date.now(), type: newComponentType, title, w: 6 };
    setComponents((prev) => [...prev, newComp]);
    setSelectedComponent(newComp.id);
    setNewComponentTitle('');
  };

  const removeComponent = (compId) => {
    setComponents((prev) => prev.filter((c) => c.id !== compId));
    if (selectedComponent === compId) setSelectedComponent(null);
  };

  const handleSaveWorkspaceMeta = async (e) => {
    e.preventDefault();
    try {
      const updated = await workspaceService.update(id, metaForm);
      setWorkspace(updated);
      setShowMetaModal(false);
      showBanner('Workspace details updated.', 'success');
    } catch (err) {
      showBanner(err.response?.data?.message || 'Failed to update workspace details.', 'danger');
    }
  };

  const calcTotal = useMemo(() => {
    const base = Number(tempCalculations.baseAmount) || 0;
    const tax = Number(tempCalculations.taxRate) || 0;
    const discount = Number(tempCalculations.discount) || 0;
    return Math.max(0, +(base + (base * tax) / 100 - discount).toFixed(2));
  }, [tempCalculations]);

  if (loading) {
    return (
      <AppLayout title="Workspace Editor">
        <div className="text-center py-5 text-muted">Restoring workspace state...</div>
      </AppLayout>
    );
  }

  if (error) {
    return (
      <AppLayout title="Workspace Editor">
        <div className="alert alert-danger">{error}</div>
        <button className="btn btn-primary" onClick={() => navigate('/dashboard')}>
          Back to Dashboard
        </button>
      </AppLayout>
    );
  }

  return (
    <AppLayout title={`Editor · ${workspace?.title || ''}`}>
      {/* Session Restored Banner */}
      {restoredBanner && (
        <div className="alert alert-success alert-dismissible fade show shadow-sm border-0 rounded-4 mb-3">
          <i className="bi bi-check-circle-fill me-2"></i>
          <strong>{restoredBanner}</strong>
          <button type="button" className="btn-close" onClick={() => setRestoredBanner('')}></button>
        </div>
      )}

      {/* Conflict Alert Banner */}
      {conflictBanner && (
        <div className="alert alert-warning shadow-sm border-0 rounded-4 d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <div>
            <i className="bi bi-exclamation-triangle-fill me-2"></i>
            <strong>Conflict Detected:</strong> {conflictBanner.message}
          </div>
          <Link to="/conflicts" className="btn btn-warning btn-sm fw-semibold">
            Resolve Conflict Now
          </Link>
        </div>
      )}

      {/* Editor Control Bar */}
      <div className="card border-0 shadow-sm rounded-4 mb-4">
        <div className="card-body p-3 p-md-4">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-3">
            <div>
              <div className="d-flex align-items-center gap-2">
                <h4 className="fw-bold mb-0">{workspace?.title}</h4>
                <span className="badge bg-light text-dark border">Server v{baseVersion}</span>
                {isDirty ? (
                  <span className="badge bg-warning-subtle text-warning-emphasis">Unsaved / Local Draft</span>
                ) : (
                  <span className="badge bg-success-subtle text-success">All Changes Saved</span>
                )}
              </div>
              <small className="text-muted">
                Selected Component: <code>{selectedComponent || 'none'}</code> · Scroll Y: <code>{Math.round(window.scrollY)}px</code>
                {lastSavedLocalAt && ` · IndexedDB snapshot: ${formatRelativeTime(lastSavedLocalAt)}`}
              </small>
            </div>

            <div className="d-flex flex-wrap gap-2">
              <button
                type="button"
                className="btn btn-outline-secondary btn-sm"
                onClick={() => setShowMetaModal((v) => !v)}
              >
                <i className="bi bi-pencil-square me-1"></i>Edit Info
              </button>
              <Link to={`/versions?workspaceId=${id}`} className="btn btn-outline-secondary btn-sm">
                <i className="bi bi-clock-history me-1"></i>Version History
              </Link>
              <button className="btn btn-primary btn-sm px-3" onClick={() => handleRemoteSync(true)}>
                <i className="bi bi-cloud-arrow-up me-1"></i>
                {isOnline ? 'Save & Sync Now' : 'Save Offline to IndexedDB'}
              </button>
            </div>
          </div>

          {showMetaModal && (
            <form onSubmit={handleSaveWorkspaceMeta} className="p-3 mb-3 bg-light rounded-3 border">
              <div className="row g-2 align-items-end">
                <div className="col-md-4">
                  <label className="form-label small fw-semibold mb-1">Workspace Title</label>
                  <input
                    type="text"
                    className="form-control form-control-sm"
                    value={metaForm.title}
                    onChange={(e) => setMetaForm((p) => ({ ...p, title: e.target.value }))}
                    required
                  />
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold mb-1">Category</label>
                  <select
                    className="form-select form-select-sm"
                    value={metaForm.category}
                    onChange={(e) => setMetaForm((p) => ({ ...p, category: e.target.value }))}
                  >
                    <option value="Engineering">Engineering</option>
                    <option value="Product">Product</option>
                    <option value="Design">Design</option>
                    <option value="Marketing">Marketing</option>
                    <option value="Finance">Finance</option>
                    <option value="General">General</option>
                  </select>
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold mb-1">Description</label>
                  <input
                    type="text"
                    className="form-control form-control-sm"
                    value={metaForm.description}
                    onChange={(e) => setMetaForm((p) => ({ ...p, description: e.target.value }))}
                  />
                </div>
                <div className="col-md-2 d-flex gap-1">
                  <button type="submit" className="btn btn-primary btn-sm flex-grow-1">Save</button>
                  <button type="button" className="btn btn-light btn-sm" onClick={() => setShowMetaModal(false)}>Cancel</button>
                </div>
              </div>
            </form>
          )}

          {/* Workflow Stage Selector */}
          <div className="d-flex flex-wrap align-items-center gap-2 pt-2 border-top">
            <span className="small fw-semibold text-muted me-2">Workflow Stage:</span>
            {STAGES.map((stage) => (
              <button
                key={stage}
                type="button"
                className={`ss-stage-pill ${workflowStage === stage ? 'active' : ''}`}
                onClick={() => setWorkflowStage(stage)}
              >
                {stage}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Add Component Toolbar */}
      <div className="card border-0 shadow-sm rounded-4 mb-4">
        <div className="card-body py-2 px-3">
          <form className="row g-2 align-items-center" onSubmit={addComponent}>
            <div className="col-auto">
              <span className="small fw-semibold text-muted">
                <i className="bi bi-grid-3x3-gap me-1"></i>Layout Builder:
              </span>
            </div>
            <div className="col-sm-3">
              <select
                className="form-select form-select-sm"
                value={newComponentType}
                onChange={(e) => setNewComponentType(e.target.value)}
              >
                <option value="FORM_CARD">Workflow Form Card</option>
                <option value="TASK_BOARD">Task Checklist</option>
                <option value="CALCULATOR">Estimator Panel</option>
                <option value="NOTES">Notes Block</option>
              </select>
            </div>
            <div className="col-sm-4">
              <input
                type="text"
                className="form-control form-control-sm"
                placeholder="New component title..."
                value={newComponentTitle}
                onChange={(e) => setNewComponentTitle(e.target.value)}
              />
            </div>
            <div className="col-auto">
              <button type="submit" className="btn btn-outline-primary btn-sm">
                <i className="bi bi-plus-circle me-1"></i>Add Component
              </button>
            </div>
          </form>
        </div>
      </div>

      {/* Interactive Workspace Grid */}
      <div className="row g-4">
        {components.map((comp) => {
          const isSelected = selectedComponent === comp.id;
          return (
            <div key={comp.id} className={comp.w === 12 ? 'col-12' : 'col-lg-6'}>
              <div
                className={`ss-component-card p-3 p-md-4 h-100 ${isSelected ? 'selected' : ''}`}
                onClick={() => setSelectedComponent(comp.id)}
              >
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <div className="d-flex align-items-center gap-2">
                    <span className={`badge ${isSelected ? 'bg-primary' : 'bg-secondary-subtle text-secondary'}`}>
                      {comp.type}
                    </span>
                    <h6 className="fw-bold mb-0">{comp.title}</h6>
                  </div>
                  <div className="d-flex align-items-center gap-2">
                    {isSelected && <span className="small text-primary fw-semibold">Selected</span>}
                    {components.length > 1 && (
                      <button
                        type="button"
                        className="btn btn-sm btn-outline-danger py-0 px-2"
                        onClick={(e) => {
                          e.stopPropagation();
                          removeComponent(comp.id);
                        }}
                        title="Remove component"
                      >
                        <i className="bi bi-x"></i>
                      </button>
                    )}
                  </div>
                </div>

                {/* Component Body by Type */}
                {comp.type === 'TASK_BOARD' && (
                  <div>
                    <form className="input-group input-group-sm mb-3" onSubmit={addTask}>
                      <input
                        type="text"
                        className="form-control"
                        placeholder="Add workflow task..."
                        value={newTaskTitle}
                        onChange={(e) => setNewTaskTitle(e.target.value)}
                      />
                      <button className="btn btn-primary" type="submit">Add</button>
                    </form>
                    {tasks.length === 0 ? (
                      <p className="text-muted small mb-0">No tasks yet. Add tasks above — they auto-save across devices.</p>
                    ) : (
                      <ul className="list-group list-group-flush">
                        {tasks.map((task) => (
                          <li key={task.id} className="list-group-item px-0 d-flex justify-content-between align-items-center">
                            <div className="form-check mb-0">
                              <input
                                className="form-check-input"
                                type="checkbox"
                                checked={Boolean(task.done)}
                                onChange={() => toggleTask(task.id)}
                                id={`task-${task.id}`}
                              />
                              <label
                                className={`form-check-label small ${task.done ? 'text-decoration-line-through text-muted' : ''}`}
                                htmlFor={`task-${task.id}`}
                              >
                                {task.title}
                              </label>
                            </div>
                            <button
                              type="button"
                              className="btn btn-link btn-sm text-danger p-0"
                              onClick={() => removeTask(task.id)}
                            >
                              <i className="bi bi-trash"></i>
                            </button>
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                )}

                {comp.type === 'CALCULATOR' && (
                  <div className="row g-3">
                    <div className="col-sm-4">
                      <label className="form-label small fw-semibold">Base Amount ($)</label>
                      <input
                        type="number"
                        className="form-control form-control-sm"
                        value={tempCalculations.baseAmount ?? 0}
                        onChange={(e) =>
                          setTempCalculations((prev) => ({ ...prev, baseAmount: Number(e.target.value) }))
                        }
                      />
                    </div>
                    <div className="col-sm-4">
                      <label className="form-label small fw-semibold">Tax / Buffer (%)</label>
                      <input
                        type="number"
                        className="form-control form-control-sm"
                        value={tempCalculations.taxRate ?? 0}
                        onChange={(e) =>
                          setTempCalculations((prev) => ({ ...prev, taxRate: Number(e.target.value) }))
                        }
                      />
                    </div>
                    <div className="col-sm-4">
                      <label className="form-label small fw-semibold">Discount ($)</label>
                      <input
                        type="number"
                        className="form-control form-control-sm"
                        value={tempCalculations.discount ?? 0}
                        onChange={(e) =>
                          setTempCalculations((prev) => ({ ...prev, discount: Number(e.target.value) }))
                        }
                      />
                    </div>
                    <div className="col-12">
                      <div className="p-3 bg-light rounded-3 d-flex justify-content-between align-items-center">
                        <span className="small fw-semibold text-muted">Temporary Calculation Result</span>
                        <span className="fs-5 fw-bold text-primary">${calcTotal.toLocaleString()}</span>
                      </div>
                    </div>
                  </div>
                )}

                {(comp.type === 'NOTES' || comp.type === 'FORM_CARD') && (
                  <div className="row g-3">
                    <div className="col-md-4">
                      <label className="form-label small fw-semibold">Project Lead</label>
                      <input
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="Owner name"
                        value={formValues.projectLead || ''}
                        onChange={(e) => setFormValues((p) => ({ ...p, projectLead: e.target.value }))}
                      />
                    </div>
                    <div className="col-md-4">
                      <label className="form-label small fw-semibold">Target Milestone</label>
                      <input
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g., Sprint 12 Release"
                        value={formValues.targetMilestone || ''}
                        onChange={(e) => setFormValues((p) => ({ ...p, targetMilestone: e.target.value }))}
                      />
                    </div>
                    <div className="col-md-4">
                      <label className="form-label small fw-semibold">Priority Level</label>
                      <select
                        className="form-select form-select-sm"
                        value={formValues.priorityLevel || 'MEDIUM'}
                        onChange={(e) => setFormValues((p) => ({ ...p, priorityLevel: e.target.value }))}
                      >
                        <option value="LOW">Low</option>
                        <option value="MEDIUM">Medium</option>
                        <option value="HIGH">High</option>
                        <option value="CRITICAL">Critical</option>
                      </select>
                    </div>
                    <div className="col-12">
                      <label className="form-label small fw-semibold">Live Notes & Unsaved Draft</label>
                      <textarea
                        className="form-control"
                        rows={4}
                        placeholder="Type workflow notes here. Even if you go offline or close the browser, your exact text is preserved..."
                        value={notesContent}
                        onChange={(e) => setNotesContent(e.target.value)}
                      />
                    </div>
                  </div>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </AppLayout>
  );
}
