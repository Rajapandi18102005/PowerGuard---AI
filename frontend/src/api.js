
const API = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
    ...options
  });

  const body = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(body.message || body.detail || `Request failed (${response.status})`);
  }

  return body;
}

export const api = {
  labs: () => request('/labs'),
  dashboard: () => request('/dashboard/summary'),
  readings: (labCode) => request(`/readings?labCode=${encodeURIComponent(labCode)}`),

  manualReading: (payload) =>
    request('/readings/manual', {
      method: 'POST',
      body: JSON.stringify(payload)
    }),

  startSimulator: () => request('/simulator/start', { method: 'POST' }),
  stopSimulator: () => request('/simulator/stop', { method: 'POST' }),
  simulatorStatus: () => request('/simulator/status'),

  setAnomaly: (labCode, enabled) =>
    request(`/simulator/anomaly/${labCode}?enabled=${enabled}`, { method: 'POST' }),

  anomaly: (labCode) => request(`/analytics/${labCode}/anomaly`),
  forecast: (labCode) => request(`/analytics/${labCode}/forecast`),

  alerts: () => request('/alerts'),

  energyReport: (fromDate, toDate) =>
    request(
      `/reports/energy?fromDate=${encodeURIComponent(fromDate)}&toDate=${encodeURIComponent(toDate)}`
    ),

    powerControlEvents: (labCode) =>
    request(
        labCode
            ? `/power-control/events?labCode=${encodeURIComponent(labCode)}`
            : '/power-control/events'
    ),
    
  acknowledgeAlert: (alertId) =>
    request(`/alerts/${alertId}/acknowledge`, {
      method: 'PUT'
    }),

  resolveAlert: (alertId) =>
    request(`/alerts/${alertId}/resolve`, {
      method: 'PUT'
    }),
  // Virtual Power Control
  powerControlStatuses: () => request('/power-control/status'),

  powerControlStatus: (labCode) =>
    request(`/power-control/${encodeURIComponent(labCode)}`),

  cutOffPower: (labCode) =>
    request(`/power-control/${encodeURIComponent(labCode)}/cutoff`, {
      method: 'POST'
    }),

  restorePower: (labCode) =>
    request(`/power-control/${encodeURIComponent(labCode)}/restore`, {
      method: 'POST'
    }),

  updatePowerThreshold: (labCode, maxPowerW) =>
    request(
      `/power-control/${encodeURIComponent(labCode)}/threshold?maxPowerW=${encodeURIComponent(maxPowerW)}`,
      { method: 'PUT' }
    ),
  // System health monitoring
  health: () => request('/health')
};
