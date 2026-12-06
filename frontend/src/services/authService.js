import api from './api';
import { getDeviceMetadata } from '../utils/deviceInfo';

export const authService = {
  async register(payload) {
    const device = getDeviceMetadata();
    const { data } = await api.post('/auth/register', { ...payload, ...device });
    return data;
  },

  async login(emailOrUsername, password) {
    const device = getDeviceMetadata();
    const { data } = await api.post('/auth/login', {
      emailOrUsername,
      password,
      ...device,
    });
    return data;
  },

  async logout() {
    const sessionTokenId = localStorage.getItem('statesync_session_token');
    try {
      await api.post('/auth/logout', { sessionTokenId });
    } catch {
      // Ignore network errors during logout
    }
  },

  async getProfile() {
    const { data } = await api.get('/auth/profile');
    return data;
  },

  async updateProfile(payload) {
    const { data } = await api.put('/auth/profile', payload);
    return data;
  },

  async getDevices() {
    const { data } = await api.get('/auth/devices');
    return data;
  },

  async getSessions() {
    const { data } = await api.get('/auth/sessions');
    return data;
  },

  async sendHeartbeat(workspaceId, lastRoute) {
    const sessionTokenId = localStorage.getItem('statesync_session_token');
    if (!sessionTokenId || !navigator.onLine) return;
    await api.post('/auth/sessions/heartbeat', {
      sessionTokenId,
      workspaceId,
      lastRoute,
    });
  },
};
