const DEVICE_ID_KEY = 'statesync_device_id';
const DEVICE_NAME_KEY = 'statesync_device_name';

export function getDeviceIdentifier() {
  let id = localStorage.getItem(DEVICE_ID_KEY);
  if (!id) {
    id = 'dev-' + (crypto.randomUUID ? crypto.randomUUID() : Math.random().toString(36).slice(2) + Date.now());
    localStorage.setItem(DEVICE_ID_KEY, id);
  }
  return id;
}

export function getBrowserInfo() {
  const ua = navigator.userAgent || '';
  if (ua.includes('Edg/')) return 'Microsoft Edge';
  if (ua.includes('Chrome/')) return 'Google Chrome';
  if (ua.includes('Firefox/')) return 'Mozilla Firefox';
  if (ua.includes('Safari/') && !ua.includes('Chrome/')) return 'Apple Safari';
  return 'Web Browser';
}

export function getOsInfo() {
  const ua = navigator.userAgent || '';
  if (ua.includes('Windows')) return 'Windows';
  if (ua.includes('Mac OS')) return 'macOS';
  if (ua.includes('Android')) return 'Android';
  if (ua.includes('iPhone') || ua.includes('iPad')) return 'iOS';
  if (ua.includes('Linux')) return 'Linux';
  return 'Unknown OS';
}

export function getDeviceType() {
  const w = window.innerWidth || 1280;
  if (w < 768) return 'MOBILE';
  if (w < 1024) return 'TABLET';
  return 'DESKTOP';
}

export function getDeviceName() {
  const custom = localStorage.getItem(DEVICE_NAME_KEY);
  if (custom && custom.trim()) return custom.trim();
  return `${getBrowserInfo()} (${getOsInfo()})`;
}

export function setDeviceName(name) {
  if (name && name.trim()) {
    localStorage.setItem(DEVICE_NAME_KEY, name.trim());
  }
}

export function getDeviceMetadata() {
  return {
    deviceIdentifier: getDeviceIdentifier(),
    deviceName: getDeviceName(),
    deviceType: getDeviceType(),
    browserInfo: getBrowserInfo(),
    osInfo: getOsInfo(),
  };
}
