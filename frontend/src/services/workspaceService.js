import api from './api';
import { getDeviceIdentifier } from '../utils/deviceInfo';
import { idbGetAll, idbPut, STORES } from '../offline/indexedDB';

export const workspaceService = {
  async list() {
    if (!navigator.onLine) {
      return idbGetAll(STORES.WORKSPACES_CACHE);
    }
    const { data } = await api.get('/workspaces');
    for (const ws of data) {
      await idbPut(STORES.WORKSPACES_CACHE, ws);
    }
    return data;
  },

  async getById(id) {
    const { data } = await api.get(`/workspaces/${id}`);
    await idbPut(STORES.WORKSPACES_CACHE, data);
    return data;
  },

  async create(payload) {
    const { data } = await api.post('/workspaces', {
      ...payload,
      deviceIdentifier: getDeviceIdentifier(),
    });
    await idbPut(STORES.WORKSPACES_CACHE, data);
    return data;
  },

  async update(id, payload) {
    const { data } = await api.put(`/workspaces/${id}`, payload);
    await idbPut(STORES.WORKSPACES_CACHE, data);
    return data;
  },

  async remove(id) {
    const { data } = await api.delete(`/workspaces/${id}`);
    return data;
  },

  async getDashboardSummary() {
    const { data } = await api.get('/dashboard/summary');
    return data;
  },

  async getActivity() {
    const { data } = await api.get('/activity');
    return data;
  },
};
