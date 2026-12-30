
import { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  Power,
  RefreshCw,
  ShieldCheck,
  ShieldAlert,
  History,
  Zap,
  TrendingDown
} from 'lucide-react';
import { api } from './api';

export default function PowerControl() {
  const [controls, setControls] = useState([]);
  const [events, setEvents] = useState([]);
  const [thresholds, setThresholds] = useState({});
  const [loading, setLoading] = useState(true);
  const [busyLab, setBusyLab] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const loadControls = useCallback(async () => {
    try {
      const [statusData, eventData] = await Promise.all([
        api.powerControlStatuses(),
        api.powerControlEvents()
      ]);

      const items = Array.isArray(statusData) ? statusData : [];
      setControls(items);
      setEvents(Array.isArray(eventData) ? eventData : []);

      setThresholds(previous => {
        const updated = { ...previous };
        items.forEach(item => {
          if (updated[item.labCode] === undefined) {
            updated[item.labCode] = String(item.maxPowerW);
          }
        });
        return updated;
      });

      setError('');
    } catch (err) {
      setError(err.message || 'Unable to load power control data.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadControls();
    const timer = setInterval(loadControls, 10000);
    return () => clearInterval(timer);
  }, [loadControls]);

  async function performAction(labCode, action) {
    setBusyLab(labCode);
    setError('');
    setMessage('');

    try {
      if (action === 'cutoff') {
        await api.cutOffPower(labCode);
        setMessage(`${labCode}: Virtual power cut-off activated.`);
      } else {
        await api.restorePower(labCode);
        setMessage(`${labCode}: Virtual power restored.`);
      }

      await loadControls();
    } catch (err) {
      setError(err.message || 'Power control action failed.');
    } finally {
      setBusyLab('');
    }
  }

  async function saveThreshold(labCode) {
    const value = Number(thresholds[labCode]);

    if (!Number.isFinite(value) || value <= 0) {
      setError('Enter a valid threshold greater than zero.');
      return;
    }

    setBusyLab(labCode);
    setError('');
    setMessage('');

    try {
      await api.updatePowerThreshold(labCode, value);
      setMessage(`${labCode}: Threshold updated to ${value} W.`);
      await loadControls();
    } catch (err) {
      setError(err.message || 'Unable to update threshold.');
    } finally {
      setBusyLab('');
    }
  }

  function formatDate(date) {
    if (!date) return '—';
    return new Date(date).toLocaleString();
  }

  function eventLabel(type) {
    return (type || '').replaceAll('_', ' ');
  }

  return (
    <section className="section" id="power-control">
      <div className="section-heading">
        <div>
          <div className="eyebrow">AUTOMATED PROTECTION</div>
          <h2>Virtual Power Control</h2>
          <p className="muted">
            Monitor power usage, overload protection and automatic recovery.
          </p>
        </div>

        <button className="secondary-button" onClick={loadControls}>
          <RefreshCw size={16} /> Refresh
        </button>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {message && <div className="success-banner">{message}</div>}

      {loading ? (
        <div className="panel">Loading power control status...</div>
      ) : controls.length === 0 ? (
        <div className="panel">No power control records found.</div>
      ) : (
        <div className="lab-grid">
          {controls.map(control => {
            const isOn = control.virtualPowerOn;
            const isBusy = busyLab === control.labCode;
            const latestPower = control.latestPowerW;
            const threshold = control.maxPowerW;
            const progress = control.recoverySafeReadings ?? 0;
            const required = control.requiredSafeReadings ?? 3;
            const percentage = required > 0
              ? Math.min((progress / required) * 100, 100)
              : 0;

            return (
              <div className="panel" key={control.labCode}>
                <div className="section-heading">
                  <h3>{control.labCode}</h3>

                  {isOn ? (
                    <span className="status-badge success">
                      <ShieldCheck size={14} /> VIRTUAL POWER ON
                    </span>
                  ) : (
                    <span className="status-badge danger">
                      <ShieldAlert size={14} /> VIRTUAL POWER OFF
                    </span>
                  )}
                </div>

                {/* Live power usage */}
                <div className="stat-card">
                  <div className="stat-icon blue">
                    <Zap size={19} />
                  </div>
                  <div>
                    <div className="muted small">
                      {isOn ? 'Latest simulated power usage' : 'Estimated demand while OFF'}
                    </div>
                    <div className="stat-value">
                      {latestPower == null
                        ? 'Waiting for reading'
                        : `${Number(latestPower).toFixed(2)} W`}
                    </div>
                    <div className="muted small">
                      {control.powerReadingType || 'No reading available'}
                    </div>
                  </div>
                </div>

                <div className="stat-card">
                  <div className="stat-icon blue">
                    <Activity size={19} />
                  </div>
                  <div>
                    <div className="muted small">Maximum power threshold</div>
                    <div className="stat-value">{threshold} W</div>
                  </div>
                </div>

                {latestPower != null && (
                  <div className="panel">
                    <div className="muted small">
                      Power usage compared with threshold
                    </div>
                    <div className="stat-value">
                      {Math.min((latestPower / threshold) * 100, 999).toFixed(1)}%
                    </div>
                    <div className="muted small">
                      {isOn
                        ? latestPower > threshold
                          ? 'Threshold exceeded'
                          : 'Within configured threshold'
                        : 'Estimated demand; supply is OFF'}
                    </div>
                  </div>
                )}

                {/* Recovery progress */}
                {!isOn && (
                  <div className="panel">
                    <div className="section-heading">
                      <h4>Automatic Recovery</h4>
                      <TrendingDown size={18} />
                    </div>

                    <div className="stat-value">
                      {progress}/{required} safe readings
                    </div>

                    <div
                      style={{
                        height: '9px',
                        background: 'var(--border-color, #d1d5db)',
                        borderRadius: '10px',
                        overflow: 'hidden',
                        margin: '12px 0'
                      }}
                    >
                      <div
                        style={{
                          height: '100%',
                          width: `${percentage}%`,
                          background: 'var(--success-color, #16a34a)',
                          transition: 'width 0.3s ease'
                        }}
                      />
                    </div>

                    <p className="muted small">
                      Recovery requires 3 consecutive safe readings.
                      Recovery threshold: {control.recoveryThresholdW ?? (threshold * 0.95)} W.
                    </p>
                  </div>
                )}

                <label
                  className="field-label"
                  htmlFor={`threshold-${control.labCode}`}
                >
                  Update threshold (W)
                </label>

                <input
                  id={`threshold-${control.labCode}`}
                  type="number"
                  min="1"
                  value={thresholds[control.labCode] ?? ''}
                  onChange={event =>
                    setThresholds(previous => ({
                      ...previous,
                      [control.labCode]: event.target.value
                    }))
                  }
                />

                <button
                  className="secondary-button"
                  disabled={isBusy}
                  onClick={() => saveThreshold(control.labCode)}
                >
                  Update Threshold
                </button>

                <button
                  className={isOn ? 'danger-button' : 'primary-button'}
                  disabled={isBusy}
                  onClick={() =>
                    performAction(control.labCode, isOn ? 'cutoff' : 'restore')
                  }
                >
                  <Power size={16} />
                  {isBusy
                    ? 'Processing...'
                    : isOn
                      ? 'Virtual Cut-Off'
                      : 'Restore Virtual Power'}
                </button>

                <p className="muted small">
                  Last cut-off: {formatDate(control.cutoffAt)}
                </p>
              </div>
            );
          })}
        </div>
      )}

      {/* Persistent event history */}
      <div className="panel" style={{ marginTop: '24px' }}>
        <div className="section-heading">
          <div>
            <div className="eyebrow">AUDIT LOG</div>
            <h3>
              <History size={19} style={{ verticalAlign: 'middle' }} /> Power Event History
            </h3>
            <p className="muted">
              Latest 100 power control events stored in the database.
            </p>
          </div>
        </div>

        {events.length === 0 ? (
          <p className="muted">No power events recorded yet.</p>
        ) : (
          <div style={{ overflowX: 'auto' }}>
            <table>
              <thead>
                <tr>
                  <th>Laboratory</th>
                  <th>Event</th>
                  <th>Power (W)</th>
                  <th>Threshold (W)</th>
                  <th>Description</th>
                  <th>Date & Time</th>
                </tr>
              </thead>
              <tbody>
                {events.map(event => (
                  <tr key={event.id}>
                    <td>{event.labCode}</td>
                    <td>{eventLabel(event.eventType)}</td>
                    <td>{event.powerW == null ? '—' : Number(event.powerW).toFixed(2)}</td>
                    <td>{event.thresholdW == null ? '—' : Number(event.thresholdW).toFixed(2)}</td>
                    <td>{event.description || '—'}</td>
                    <td>{formatDate(event.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <p className="muted small">
        Prototype only: these controls change virtual software status.
        They do not physically disconnect or restore electrical supply.
        When power is OFF, displayed demand is estimated, not actual consumption.
      </p>
    </section>
  );
}
