import api from '../services/api';
import { enqueueOfflineOperation, getQueuedOperations, removeQueuedOperation } from './offlineQueue';
import { saveLocalStateToIndexedDB } from '../state/stateCapture';

export async function syncStateOrQueue(workspaceId, payload) {
  // Always persist locally first so refresh or crash never loses work
  await saveLocalStateToIndexedDB(workspaceId, payload, { pendingSync: !navigator.onLine });

  if (!navigator.onLine) {
    await enqueueOfflineOperation(workspaceId, payload);
    return { status: 'OFFLINE_QUEUED', state: payload };
  }

  try {
    const response = await api.post('/states/save', payload);
    const saved = response.data;
    await saveLocalStateToIndexedDB(workspaceId, {
      ...payload,
      baseVersion: saved.stateVersion,
      stateVersion: saved.stateVersion,
      isDirty: false,
    }, { pendingSync: false });
    return { status: 'SYNCED', state: saved };
  } catch (err) {
    if (err.response && err.response.status === 409) {
      return {
        status: 'CONFLICT',
        conflict: err.response.data,
      };
    }
    if (!err.response || err.code === 'ERR_NETWORK') {
      await enqueueOfflineOperation(workspaceId, payload);
      return { status: 'OFFLINE_QUEUED', state: payload };
    }
    throw err;
  }
}

export async function flushOfflineQueue() {
  if (!navigator.onLine) {
    return { syncedCount: 0, conflictCount: 0, conflictIds: [] };
  }

  const queued = await getQueuedOperations();
  if (!queued.length) {
    return { syncedCount: 0, conflictCount: 0, conflictIds: [] };
  }

  const operations = queued.map((item) => item.payload);
  const response = await api.post('/sync/offline-queue', {
    deviceIdentifier: operations[0]?.deviceIdentifier,
    operations,
  });

  const result = response.data;

  if (result.updatedStates && result.updatedStates.length > 0) {
    for (const st of result.updatedStates) {
      await saveLocalStateToIndexedDB(st.workspaceId, {
        ...st,
        baseVersion: st.stateVersion,
        isDirty: false,
      }, { pendingSync: false });
    }
  }

  // Queued operations have either synced or been recorded on the server in conflict_records
  for (const item of queued) {
    await removeQueuedOperation(item.queueId);
  }

  return result;
}
