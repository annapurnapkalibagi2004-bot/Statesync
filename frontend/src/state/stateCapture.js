import { idbGet, idbPut, STORES } from '../offline/indexedDB';
import { getDeviceMetadata } from '../utils/deviceInfo';

export function buildStatePayload({
  workspaceId,
  currentRoute,
  selectedComponent,
  scrollX,
  scrollY,
  formValues,
  unsavedChanges,
  components,
  tasks,
  notesContent,
  tempCalculations,
  workflowStage,
  isDirty,
  baseVersion,
  changeSummary,
  syncType = 'AUTO_SYNC',
}) {
  const device = getDeviceMetadata();
  return {
    workspaceId: Number(workspaceId),
    deviceIdentifier: device.deviceIdentifier,
    deviceName: device.deviceName,
    currentRoute: currentRoute || window.location.pathname,
    selectedComponent: selectedComponent || null,
    scrollX: Math.round(scrollX ?? window.scrollX ?? 0),
    scrollY: Math.round(scrollY ?? window.scrollY ?? 0),
    formValuesJson: typeof formValues === 'string' ? formValues : JSON.stringify(formValues || {}),
    unsavedChangesJson: typeof unsavedChanges === 'string' ? unsavedChanges : JSON.stringify(unsavedChanges || { hasDraft: false, modifiedFields: [] }),
    componentsJson: typeof components === 'string' ? components : JSON.stringify(components || []),
    tasksJson: typeof tasks === 'string' ? tasks : JSON.stringify(tasks || []),
    notesContent: notesContent ?? '',
    tempCalculationsJson: typeof tempCalculations === 'string' ? tempCalculations : JSON.stringify(tempCalculations || {}),
    workflowStage: workflowStage || 'PLANNING',
    isDirty: Boolean(isDirty),
    baseVersion: baseVersion != null ? Number(baseVersion) : null,
    changeSummary: changeSummary || 'Auto-captured workspace state',
    syncType,
    lastActiveAt: new Date().toISOString(),
  };
}

export async function saveLocalStateToIndexedDB(workspaceId, statePayload, extraMeta = {}) {
  const record = {
    ...statePayload,
    workspaceId: Number(workspaceId),
    localSavedAt: new Date().toISOString(),
    ...extraMeta,
  };
  await idbPut(STORES.WORKSPACE_STATES, record);
  await idbPut(STORES.APP_META, {
    key: 'lastActiveWorkspace',
    workspaceId: Number(workspaceId),
    route: statePayload.currentRoute,
    updatedAt: new Date().toISOString(),
  });
  return record;
}

export async function loadLocalStateFromIndexedDB(workspaceId) {
  return idbGet(STORES.WORKSPACE_STATES, Number(workspaceId));
}

export async function saveLastRouteMeta(route, workspaceId = null) {
  return idbPut(STORES.APP_META, {
    key: 'lastRoute',
    route,
    workspaceId,
    updatedAt: new Date().toISOString(),
  });
}

export async function getLastRouteMeta() {
  return idbGet(STORES.APP_META, 'lastRoute');
}

export function restoreScrollPosition(scrollX = 0, scrollY = 0) {
  requestAnimationFrame(() => {
    window.scrollTo({
      left: Number(scrollX) || 0,
      top: Number(scrollY) || 0,
      behavior: 'smooth',
    });
  });
}
