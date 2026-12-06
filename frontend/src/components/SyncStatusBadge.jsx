import React from 'react';
import { useSync } from '../context/SyncContext';
import { formatRelativeTime } from '../utils/dateUtils';

export default function SyncStatusBadge({ compact = false }) {
  const { isOnline, syncStatus, queuedCount, pendingConflicts, lastSyncedAt, triggerQueueFlush } = useSync();

  let badgeClass = 'bg-success-subtle text-success border border-success-subtle';
  let icon = 'bi-cloud-check-fill';
  let label = 'Synced';

  if (!isOnline || syncStatus === 'OFFLINE') {
    badgeClass = 'bg-secondary-subtle text-secondary border border-secondary-subtle';
    icon = 'bi-wifi-off';
    label = `Offline${queuedCount > 0 ? ` (${queuedCount} queued)` : ''}`;
  } else if (syncStatus === 'SYNCING') {
    badgeClass = 'bg-primary-subtle text-primary border border-primary-subtle';
    icon = 'bi-arrow-repeat';
    label = 'Syncing...';
  } else if (syncStatus === 'CONFLICT' || pendingConflicts > 0) {
    badgeClass = 'bg-warning-subtle text-warning-emphasis border border-warning-subtle';
    icon = 'bi-exclamation-triangle-fill';
    label = `Conflict (${pendingConflicts})`;
  }

  return (
    <div className="d-flex align-items-center gap-2">
      <span className={`badge rounded-pill px-3 py-2 d-inline-flex align-items-center gap-2 ${badgeClass}`}>
        <i className={`bi ${icon}`}></i>
        <span>{label}</span>
      </span>
      {!compact && lastSyncedAt && (
        <small className="text-muted d-none d-md-inline">
          Last sync: {formatRelativeTime(lastSyncedAt)}
        </small>
      )}
      {isOnline && queuedCount > 0 && (
        <button
          type="button"
          className="btn btn-sm btn-outline-primary"
          onClick={triggerQueueFlush}
          title="Flush queued offline changes now"
        >
          <i className="bi bi-cloud-upload me-1"></i>Sync Queue ({queuedCount})
        </button>
      )}
    </div>
  );
}
