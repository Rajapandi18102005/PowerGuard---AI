
import { useCallback, useEffect, useState } from 'react';
import { Activity, Database, Server, BrainCircuit, RefreshCw } from 'lucide-react';
import { api } from './api';

const services = [
  {
    key: 'backend',
    name: 'Spring Boot Backend',
    description: 'Application server',
    icon: Server
  },
  {
    key: 'database',
    name: 'MySQL Database',
    description: 'Database connection',
    icon: Database
  },
  {
    key: 'aiService',
    name: 'Python AI Service',
    description: 'Anomaly detection and forecasting',
    icon: BrainCircuit
  }
];

export default function SystemHealth() {
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [lastChecked, setLastChecked] = useState(null);

  const checkHealth = useCallback(async () => {
    try {
      setLoading(true);
      const result = await api.health();
      setHealth(result);
      setError('');
      setLastChecked(new Date());
    } catch (err) {
      setError(err.message || 'Unable to connect to health API');
      setHealth(null);
      setLastChecked(new Date());
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    checkHealth();

    const interval = setInterval(checkHealth, 10000);

    return () => clearInterval(interval);
  }, [checkHealth]);

  const isUp = (value) => value === 'UP';

  const overallUp = health?.overall === 'UP';

  return (
    <section className="system-health-section">
      <div className="system-health-header">
        <div>
          <h2>
            <Activity size={21} />
            System Health Monitoring
          </h2>
          <p>Live status of PowerGuard AI services</p>
        </div>

        <button
          className="health-refresh-btn"
          onClick={checkHealth}
          disabled={loading}
        >
          <RefreshCw size={16} className={loading ? 'health-spinning' : ''} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="health-error">
          <span>Connection error: {error}</span>
        </div>
      )}

      <div className="health-service-grid">
        {services.map((service) => {
          const Icon = service.icon;
          const up = isUp(health?.[service.key]);

          return (
            <div className="health-service-card" key={service.key}>
              <div className="health-service-icon">
                <Icon size={23} />
              </div>

              <div className="health-service-info">
                <h3>{service.name}</h3>
                <p>{service.description}</p>
              </div>

              <span
                className={`health-status ${up ? 'status-up' : 'status-down'}`}
              >
                <span className="health-status-dot" />
                {loading && !health ? 'CHECKING' : up ? 'UP' : 'DOWN'}
              </span>
            </div>
          );
        })}
      </div>

      <div className="health-footer">
        <div>
          <span className="health-footer-label">Overall system status</span>
          <strong className={overallUp ? 'health-text-up' : 'health-text-down'}>
            {loading && !health
              ? 'CHECKING'
              : overallUp
                ? 'ALL SYSTEMS OPERATIONAL'
                : 'SYSTEM DEGRADED'}
          </strong>
        </div>

        <span className="health-last-checked">
          Last checked:{' '}
          {lastChecked ? lastChecked.toLocaleTimeString() : 'Not checked yet'}
        </span>
      </div>
    </section>
  );
}
