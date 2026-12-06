import { idbDelete, idbGetAll, idbPut, STORES } from './indexedDB';

/**
 * Adds or updates the latest offline mutation for a workspace in IndexedDB.
 * Keeping the latest pending snapshot per workspace (or FIFO list) prevents redundant payloads
 * while preserving the original baseVersion for accurate conflict detection on reconnect.
 */
export async function enqueueOfflineOperation(workspaceId, statePayload) {
  const existing = await idbGetAll(STORES.OFFLINE_QUEUE);
  const matching = existing.find((item) => Number(item.workspaceId) === Number(workspaceId));

  // Preserve the oldest un-synced baseVersion so server detects conflicts accurately
  const preservedBaseVersion = matching
    ? matching.payload.baseVersion
    : statePayload.baseVersion;

  const entry = {
    ...(matching ? { queueId: matching.queueId } : {}),
    workspaceId: Number(workspaceId),
    payload: {
      ...statePayload,
      baseVersion: preservedBaseVersion,
      syncType: 'OFFLINE_QUEUE_SYNC',
    },
    queuedAt: new Date().toISOString(),
  };

  return idbPut(STORES.OFFLINE_QUEUE, entry);
}

export async function getQueuedOperations() {
  const all = await idbGetAll(STORES.OFFLINE_QUEUE);
  return all.sort((a, b) => new Date(a.queuedAt) - new Date(b.queuedAt));
}

export async function getQueuedCount() {
  const all = await idbGetAll(STORES.OFFLINE_QUEUE);
  return all.length;
}

export async function removeQueuedOperation(queueId) {
  return idbDelete(STORES.OFFLINE_QUEUE, queueId);
}
