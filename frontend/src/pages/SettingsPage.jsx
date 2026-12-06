import React, { useEffect, useState } from 'react';
import AppLayout from '../layouts/AppLayout';
import { useAuth } from '../context/AuthContext';
import { useSync } from '../context/SyncContext';
import { authService } from '../services/authService';
import { getDeviceIdentifier, getDeviceName, setDeviceName } from '../utils/deviceInfo';
import { idbClear, STORES } from '../offline/indexedDB';

export default function SettingsPage() {
  const { user, refreshProfile } = useAuth();
  const { showBanner, queuedCount, refreshQueueAndStatus } = useSync();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [autoSyncEnabled, setAutoSyncEnabled] = useState(user?.autoSyncEnabled ?? true);
  const [syncIntervalSeconds, setSyncIntervalSeconds] = useState(user?.syncIntervalSeconds ?? 5);
  const [preferredConflictStrategy, setPreferredConflictStrategy] = useState(user?.preferredConflictStrategy || 'PROMPT');
  const [localDeviceName, setLocalDeviceName] = useState(getDeviceName());
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (user) {
      setFullName(user.fullName || '');
      setAutoSyncEnabled(user.autoSyncEnabled ?? true);
      setSyncIntervalSeconds(user.syncIntervalSeconds ?? 5);
      setPreferredConflictStrategy(user.preferredConflictStrategy || 'PROMPT');
    }
  }, [user]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      setDeviceName(localDeviceName);
      await authService.updateProfile({
        fullName,
        autoSyncEnabled,
        syncIntervalSeconds: Number(syncIntervalSeconds),
        preferredConflictStrategy,
      });
      await refreshProfile();
      showBanner('Profile and synchronization settings saved.', 'success');
    } catch (err) {
      showBanner(err.response?.data?.message || 'Failed to update settings.', 'danger');
    } finally {
      setSaving(false);
    }
  };

  const handleClearLocalCache = async () => {
    if (!window.confirm('Clear locally cached states and offline queue in IndexedDB?')) return;
    await idbClear(STORES.WORKSPACE_STATES);
    await idbClear(STORES.WORKSPACES_CACHE);
    await idbClear(STORES.OFFLINE_QUEUE);
    await refreshQueueAndStatus();
    showBanner('Cleared local IndexedDB cache.', 'info');
  };

  return (
    <AppLayout title="User Settings">
      <div className="row g-4">
        <div className="col-lg-7">
          <div className="card border-0 shadow-sm rounded-4">
            <div className="card-body p-4">
              <h5 className="fw-bold mb-3">Profile & Synchronization Preferences</h5>
              <form onSubmit={handleSave}>
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Full Name</label>
                  <input
                    type="text"
                    className="form-control"
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    required
                  />
                </div>

                <div className="row g-3 mb-3">
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Email</label>
                    <input type="text" className="form-control" value={user?.email || ''} disabled />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">This Device Name</label>
                    <input
                      type="text"
                      className="form-control"
                      value={localDeviceName}
                      onChange={(e) => setLocalDeviceName(e.target.value)}
                    />
                  </div>
                </div>

                <div className="form-check form-switch mb-3">
                  <input
                    className="form-check-input"
                    type="checkbox"
                    id="autoSyncSwitch"
                    checked={autoSyncEnabled}
                    onChange={(e) => setAutoSyncEnabled(e.target.checked)}
                  />
                  <label className="form-check-label fw-semibold small" htmlFor="autoSyncSwitch">
                    Enable Automatic Background State Synchronization
                  </label>
                </div>

                <div className="row g-3 mb-4">
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Sync Interval (seconds)</label>
                    <input
                      type="number"
                      min={2}
                      max={60}
                      className="form-control"
                      value={syncIntervalSeconds}
                      onChange={(e) => setSyncIntervalSeconds(e.target.value)}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Preferred Conflict Strategy</label>
                    <select
                      className="form-select"
                      value={preferredConflictStrategy}
                      onChange={(e) => setPreferredConflictStrategy(e.target.value)}
                    >
                      <option value="PROMPT">Prompt Before Overwriting</option>
                      <option value="KEEP_SERVER">Prefer Latest Server Version</option>
                      <option value="USE_CLIENT">Prefer Local Device Version</option>
                    </select>
                  </div>
                </div>

                <button type="submit" className="btn btn-primary px-4" disabled={saving}>
                  {saving ? 'Saving...' : 'Save Settings'}
                </button>
              </form>
            </div>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="card border-0 shadow-sm rounded-4">
            <div className="card-body p-4">
              <h5 className="fw-bold mb-3">Local Offline Storage (IndexedDB)</h5>
              <p className="text-muted small">
                StateSync stores your active workspace drafts and offline sync queue inside this browser’s IndexedDB so browser refreshes or crashes never lose your work.
              </p>
              <div className="bg-light rounded-3 p-3 small mb-3">
                <div className="d-flex justify-content-between mb-1">
                  <span className="text-muted">Device Identifier:</span>
                  <code>{getDeviceIdentifier()}</code>
                </div>
                <div className="d-flex justify-content-between">
                  <span className="text-muted">Queued Offline Operations:</span>
                  <strong>{queuedCount}</strong>
                </div>
              </div>
              <button type="button" className="btn btn-outline-danger btn-sm" onClick={handleClearLocalCache}>
                <i className="bi bi-trash me-1"></i>Clear Local IndexedDB Cache
              </button>
            </div>
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
