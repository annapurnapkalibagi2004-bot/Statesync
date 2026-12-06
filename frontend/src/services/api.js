import axios from 'axios';
import { getDeviceIdentifier } from '../utils/deviceInfo';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('statesync_token');
  const sessionToken = localStorage.getItem('statesync_session_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  if (sessionToken) {
    config.headers['X-Session-Token'] = sessionToken;
  }
  config.headers['X-Device-Id'] = getDeviceIdentifier();
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      const url = error.config?.url || '';
      if (!url.includes('/auth/login') && !url.includes('/auth/register')) {
        localStorage.removeItem('statesync_token');
        localStorage.removeItem('statesync_user');
        localStorage.removeItem('statesync_session_token');
        window.dispatchEvent(new Event('statesync:unauthorized'));
      }
    }
    return Promise.reject(error);
  }
);

export default api;
