import api from './api';
import { getDeviceIdentifier } from '../utils/deviceInfo';

export const syncService = {
  async getState(workspaceId) {
    const { data } = await api.get(`/states/${workspaceId}`);
    return data;
  },

  async restoreSession(workspaceId) {
    const { data } = await api.get(`/states/${workspaceId}/restore`);
    return data;
  },

  async getSyncStatus() {
    const { data } = await api.get('/sync/status');
    return data;
  },

  async getSyncHistory() {
    const { data } = await api.get('/sync/history');
    return data;
  },

  async getConflicts() {
    const { data } = await api.get('/conflicts');
    return data;
  },

  async resolveConflict(payload) {
    const { data } = await api.post('/conflicts/resolve', {
      ...payload,
      deviceIdentifier: getDeviceIdentifier(),
    });
    return data;
  },

  async getVersions(workspaceId) {
    const { data } = await api.get(`/versions/${workspaceId}`);
    return data;
  },

  async getVersion(workspaceId, versionId) {
    const { data } = await api.get(`/versions/${workspaceId}/${versionId}`);
    return data;
  },

  async restoreVersion(workspaceId, versionId) {
    const { data } = await api.post('/versions/restore', {
      workspaceId: Number(workspaceId),
      versionId: Number(versionId),
      deviceIdentifier: getDeviceIdentifier(),
    });
    return data;
  },
};
