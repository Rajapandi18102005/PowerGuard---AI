
import { useCallback, useEffect, useMemo, useState } from 'react';
import PowerControl from './PowerControl';

import {
  Activity,
  AlertTriangle,
  BrainCircuit,
  Building2,
  ChartLine,
  Play,
  PlusCircle,
  RefreshCw,
  Square,
  Zap,
  LayoutDashboard,
  Menu,
  X,
  FileBarChart,
  Bell,
  Radio
} from 'lucide-react';

import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';

import { api } from './api';
import EnergyReports from './EnergyReports';
import SystemHealth from './SystemHealth';

function StatCard({
  icon: Icon,
  label,
  value,
  suffix = '',
  tone = 'blue'
}) {
  return (
    <div className="stat-card">
      <div className={`stat-icon ${tone}`}>
        <Icon size={19} />
      </div>

      <div>
        <div className="muted small">{label}</div>
        <div className="stat-value">
          {value}{suffix}
        </div>
      </div>
    </div>
  );
}


export default function App() {

  // ---------------- STATE MANAGEMENT ----------------

  const [labs, setLabs] = useState([]);

  const [dashboard, setDashboard] = useState({
    totalPowerW: 0,
    labs: []
  });

  const [selectedLab, setSelectedLab] = useState('LAB-01');

  const [readings, setReadings] = useState([]);

  const [running, setRunning] = useState(false);

  const [manual, setManual] = useState({
    labCode: 'LAB-01',
    powerW: '750',
    energyKwh: '0.18'
  });

  const [analysis, setAnalysis] = useState(null);

  const [forecast, setForecast] = useState(null);

  const [alerts, setAlerts] = useState([]);

  const [alertSearch, setAlertSearch] = useState('');

  const [alertStatusFilter, setAlertStatusFilter] = useState('ALL');

  const [alertSeverityFilter, setAlertSeverityFilter] = useState('ALL');

  const [alertLabFilter, setAlertLabFilter] = useState('ALL');

  const [busy, setBusy] = useState(false);

  // Separate AI loading states
  const [analyzing, setAnalyzing] = useState(false);

  const [forecasting, setForecasting] = useState(false);

  const [error, setError] = useState('');

  const [message, setMessage] = useState('');

  // Sidebar navigation

  const [sidebarOpen, setSidebarOpen] = useState(false);

  const [activeSection, setActiveSection] = useState('overview');


  // ---------------- NAVIGATION ITEMS ----------------

  const navigation = [
    {
      id: 'overview',
      label: 'Overview',
      icon: LayoutDashboard
    },
    {
      id: 'monitoring',
      label: 'Live Monitoring',
      icon: Radio
    },
    {
  id: 'power-control',
  label: 'Power Control',
  icon: Zap
},  
    {
      id: 'analytics',
      label: 'AI Analytics',
      icon: BrainCircuit
    },
    {
      id: 'alerts',
      label: 'Alerts & Notifications',
      icon: Bell
    },
    {
      id: 'readings',
      label: 'Recent Readings',
      icon: Activity
    },
    {
      id: 'reports',
      label: 'Energy Reports',
      icon: FileBarChart
    }
  ];


  // ---------------- ACTIVE NAVIGATION TRACKING ----------------

  useEffect(() => {

    const sectionIds = [
      'overview',
      'monitoring',
      'power-control',
      'analytics',
      'alerts',
      'readings',
      'reports'
    ];

    const sections = sectionIds
      .map(id => document.getElementById(id))
      .filter(Boolean);

    const observer = new IntersectionObserver(
      entries => {

        const visibleSections = entries
          .filter(entry => entry.isIntersecting)
          .sort(
            (a, b) =>
              b.intersectionRatio - a.intersectionRatio
          );

        if (visibleSections.length > 0) {
          setActiveSection(visibleSections[0].target.id);
        }
      },
      {
        rootMargin: '-15% 0px -65% 0px',
        threshold: [0, 0.2, 0.5, 1]
      }
    );

    sections.forEach(section => observer.observe(section));

    return () => observer.disconnect();

  }, []);


  // ---------------- NAVIGATION ----------------

  function navigateTo(id) {

    setActiveSection(id);

    setSidebarOpen(false);

    document.getElementById(id)?.scrollIntoView({
      behavior: 'smooth',
      block: 'start'
    });

  }


  // ---------------- REFRESH DASHBOARD ----------------

  const refresh = useCallback(async () => {

    try {

      const [
        labData,
        summary,
        status,
        alertData
      ] = await Promise.all([
        api.labs(),
        api.dashboard(),
        api.simulatorStatus(),
        api.alerts()
      ]);

      setAlerts(alertData);

      setLabs(labData);

      setDashboard(summary);

      setRunning(status.running);

      if (
        labData.length &&
        !labData.some(l => l.labCode === selectedLab)
      ) {
        setSelectedLab(labData[0].labCode);
      }

    } catch (e) {

      setError(e.message);

    }

  }, [selectedLab]);


  // ---------------- REFRESH READINGS ----------------

  const refreshReadings = useCallback(async () => {

    if (!selectedLab) return;

    try {

      const data = await api.readings(selectedLab);

      setReadings([...data].reverse());

    } catch (e) {

      setError(e.message);

    }

  }, [selectedLab]);


  // ---------------- AUTOMATIC REFRESH ----------------

  useEffect(() => {

    refresh();

  }, [refresh]);


  useEffect(() => {

    refreshReadings();

    const timer = setInterval(() => {

      refresh();

      refreshReadings();

    }, 5000);

    return () => clearInterval(timer);

  }, [refresh, refreshReadings]);


  // ---------------- SELECTED LAB DATA ----------------

  const selectedLabInfo = labs.find(
    l => l.labCode === selectedLab
  );

  const selectedStatus = dashboard.labs.find(
    l => l.labCode === selectedLab
  );


  // ---------------- CHART DATA ----------------

  const chartData = useMemo(() => {

    return readings.slice(-30).map((r, i) => ({

      index: i + 1,

      power: Number(
        r.powerW?.toFixed?.(1) ?? r.powerW
      ),

      time: r.recordedAt
        ? new Date(r.recordedAt).toLocaleTimeString(
            [],
            {
              hour: '2-digit',
              minute: '2-digit'
            }
          )
        : ''

    }));

  }, [readings]);


  // ---------------- COMMON ACTION HANDLER ----------------

  async function runAction(action, successMessage) {

    setBusy(true);

    setError('');

    setMessage('');

    try {

      const result = await action();

      setMessage(successMessage);

      await refresh();

      await refreshReadings();

      return result;

    } catch (e) {

      setError(e.message);

    } finally {

      setBusy(false);

    }

  }


  // ---------------- MANUAL READING ----------------

  async function submitManual(event) {

    event.preventDefault();

    await runAction(
      () => api.manualReading({

        labCode: manual.labCode,

        powerW: Number(manual.powerW),

        energyKwh:
          manual.energyKwh === ''
            ? null
            : Number(manual.energyKwh)

      }),
      'Manual reading saved.'
    );

  }


  // ---------------- TEST ANOMALY ----------------

  async function setTestAnomaly(enabled) {

    await runAction(
      () => api.setAnomaly(selectedLab, enabled),

      enabled
        ? 'Test high-consumption scenario enabled. Wait for the next simulator reading.'
        : 'Test high-consumption scenario disabled.'
    );

  }


  // ---------------- ANOMALY DETECTION ----------------

  async function runAnomaly() {

    if (!selectedLab) return;

    setAnalyzing(true);

    setError('');

    setMessage('');

    try {

      const result = await api.anomaly(selectedLab);

      setAnalysis(result);

      setMessage('Anomaly analysis completed.');

    } catch (e) {

      setError(e.message || 'Anomaly analysis failed.');

    } finally {

      setAnalyzing(false);

    }

  }


  // ---------------- ENERGY FORECAST ----------------

  async function runForecast() {

    if (!selectedLab) return;

    setForecasting(true);

    setError('');

    setMessage('');

    try {

      const result = await api.forecast(selectedLab);

      setForecast(result);

      setMessage('Energy prediction completed.');

    } catch (e) {

      setError(e.message || 'Energy prediction failed.');

    } finally {

      setForecasting(false);

    }

  }


  // ---------------- ALERT MANAGEMENT ----------------

  async function acknowledgeAlert(alertId) {

    await runAction(
      () => api.acknowledgeAlert(alertId),
      'Alert acknowledged successfully.'
    );

  }


  async function resolveAlert(alertId) {

    await runAction(
      () => api.resolveAlert(alertId),
      'Alert resolved successfully.'
    );

  }


  // ---------------- ALERT STATISTICS ----------------

  const anomalyActive = Boolean(analysis?.isAnomaly);

  const alertStats = useMemo(() => ({

    total: alerts.length,

    open: alerts.filter(
      a => a.status === 'OPEN'
    ).length,

    acknowledged: alerts.filter(
      a => a.status === 'ACKNOWLEDGED'
    ).length,

    resolved: alerts.filter(
      a => a.status === 'RESOLVED'
    ).length

  }), [alerts]);


  // ---------------- ALERT FILTERING ----------------

  const filteredAlerts = useMemo(() => {

    return alerts.filter(alert => {

      const search = alertSearch.trim().toLowerCase();

      const matchesSearch =
        String(alert.id).includes(search) ||
        (alert.alertType || '').toLowerCase().includes(search);

      const matchesStatus =
        alertStatusFilter === 'ALL' ||
        alert.status === alertStatusFilter;

      const matchesSeverity =
        alertSeverityFilter === 'ALL' ||
        alert.severity === alertSeverityFilter;

      const matchesLab =
        alertLabFilter === 'ALL' ||
        alert.labCode === alertLabFilter;

      return (
        matchesSearch &&
        matchesStatus &&
        matchesSeverity &&
        matchesLab
      );

    });

  }, [
    alerts,
    alertSearch,
    alertStatusFilter,
    alertSeverityFilter,
    alertLabFilter
  ]);


  // ==================================================
  // MAIN UI
  // ==================================================

  return (

    <div className="app-shell">

      {/* SIDEBAR */}

      <aside className={`sidebar ${sidebarOpen ? 'sidebar-open' : ''}`}>

        <div className="sidebar-brand">

          <div className="brand-mark">
            <Zap size={23} fill="currentColor" />
          </div>

          <div>
            <div className="brand-name">
              POWERGUARD <span>AI</span>
            </div>

            <div className="brand-sub">
              Energy Intelligence
            </div>
          </div>

          <button
            className="sidebar-close"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close navigation"
          >
            <X size={19} />
          </button>

        </div>


        <div className="sidebar-label">
          WORKSPACE
        </div>


        <nav className="sidebar-nav">

          {navigation.map(item => {

            const Icon = item.icon;

            return (

              <button
                key={item.id}
                className={`nav-item ${
                  activeSection === item.id ? 'active' : ''
                }`}
                onClick={() => navigateTo(item.id)}
              >

                <Icon size={18} />

                <span>{item.label}</span>

              </button>

            );

          })}

        </nav>


        <div className="sidebar-bottom">

          <div className="sidebar-status">

            <span className="live-dot" />

            <div>
              <strong>System Online</strong>
              <small>Monitoring service</small>
            </div>

          </div>

          <div className="sidebar-footer">
            POWERGUARD AI · PROTOTYPE
          </div>

        </div>

      </aside>


      {/* MOBILE SIDEBAR OVERLAY */}

      {sidebarOpen && (

        <div
          className="sidebar-overlay"
          onClick={() => setSidebarOpen(false)}
        />

      )}


      {/* MAIN CONTENT AREA */}

      <div className="main-area">


        {/* TOP HEADER */}

        <header className="topbar">

          <button
            className="mobile-menu"
            onClick={() => setSidebarOpen(true)}
            aria-label="Open navigation"
          >
            <Menu size={22} />
          </button>

          <div className="brand">

            <div className="brand-mark">
              <Zap size={22} fill="currentColor" />
            </div>

            <div>
              <div className="brand-name">
                POWERGUARD <span>AI</span>
              </div>

              <div className="brand-sub">
                Smart Energy Monitoring & Intelligence
              </div>
            </div>

          </div>

          <div className="prototype-pill">
            <span className="live-dot" />
            SOFTWARE PROTOTYPE · SIMULATED DATA
          </div>

        </header>


        {/* DASHBOARD CONTENT */}

        <main className="container">


          {/* OVERVIEW */}

          <section className="hero-row" id="overview">

            <div>

              <div className="eyebrow">
                CAMPUS ENERGY OVERVIEW
              </div>

              <h1>
                Energy Intelligence Dashboard
              </h1>

              <p className="muted">
                Monitor two virtual laboratories, detect unusual usage
                and forecast energy demand.
              </p>

            </div>


            <div className="sim-controls">

              <span className={`status-label ${
                running ? 'online' : 'offline'
              }`}>

                {running
                  ? 'Simulator running'
                  : 'Simulator stopped'}

              </span>


              <button
                className="btn primary"
                disabled={busy || running}
                onClick={() =>
                  runAction(
                    api.startSimulator,
                    'Automatic simulation started.'
                  )
                }
              >

                <Play size={15} />

                Start

              </button>


              <button
                className="btn secondary"
                disabled={busy || !running}
                onClick={() =>
                  runAction(
                    api.stopSimulator,
                    'Automatic simulation stopped.'
                  )
                }
              >

                <Square size={14} />

                Stop

              </button>

            </div>

          </section>


          {/* NOTIFICATIONS */}

          {error && (

            <div className="notice error">

              <AlertTriangle size={16} />

              {error}

            </div>

          )}


          {message && (

            <div className="notice success">
              {message}
            </div>

          )}


          {/* MAIN STATISTICS */}

          <section className="stats-grid">  

            <StatCard
              icon={Zap}
              label="Combined current power"
              value={Number(
                dashboard.totalPowerW || 0
              ).toFixed(0)}
              suffix=" W"
              tone="blue"
            />

            <StatCard
              icon={Building2}
              label="Connected virtual labs"
              value={labs.length}
              tone="green"
            />

            <StatCard
              icon={Activity}
              label="Selected lab readings"
              value={readings.length}
              tone="purple"
            />

            <StatCard
              icon={BrainCircuit}
              label="AI analysis"
              value={analyzing || forecasting ? 'Processing' : 'Ready'}
              tone="orange"
            />

          </section>
          <SystemHealth />


          {/* ALERT ANALYTICS */}

          <section className="section-heading">

            <div>

              <h2>Alert Analytics</h2>

              <p className="muted">
                Live overview of AI-generated alerts and their status.
              </p>

            </div>

          </section>


          <section className="stats-grid">

            <StatCard
              icon={Activity}
              label="Total alerts"
              value={alertStats.total}
              tone="blue"
            />

            <StatCard
              icon={AlertTriangle}
              label="Open alerts"
              value={alertStats.open}
              tone="orange"
            />

            <StatCard
              icon={BrainCircuit}
              label="Acknowledged alerts"
              value={alertStats.acknowledged}
              tone="purple"
            />

            <StatCard
              icon={Building2}
              label="Resolved alerts"
              value={alertStats.resolved}
              tone="green"
            />

          </section>


          {/* LAB MONITORING */}

          <section
            className="section-heading"
            id="monitoring"
          >

            <div>

              <h2>Laboratory Monitoring</h2>

              <p className="muted">
                Each lab has its own virtual meter identity.
              </p>

            </div>


            <button
              className="btn secondary"
              onClick={() => {
                refresh();
                refreshReadings();
              }}
            >

              <RefreshCw size={15} />

              Refresh

            </button>

          </section>


          <section className="lab-grid">

            {dashboard.labs.map(lab => (

              <button
                key={lab.labCode}
                className={`lab-card ${
                  selectedLab === lab.labCode ? 'selected' : ''
                }`}
                onClick={() => {

                  setSelectedLab(lab.labCode);

                  setAnalysis(null);

                  setForecast(null);

                }}
              >

                <div className="lab-card-top">

                  <div className="lab-symbol">
                    <Building2 size={19} />
                  </div>

                  <span className={`state ${
                    lab.status === 'HIGH_USAGE'
                      ? 'warning'
                      : 'normal'
                  }`}>
                    {lab.status.replace('_', ' ')}
                  </span>

                </div>

                <div className="lab-name">
                  {lab.labName}
                </div>

                <div className="lab-code">
                  {lab.labCode}
                </div>

                <div className="lab-reading">

                  {Number(
                    lab.currentPowerW || 0
                  ).toFixed(1)}

                  <small> W</small>

                </div>

                <div className="lab-baseline">
                  Expected baseline: {lab.expectedPowerW} W
                </div>

              </button>

            ))}

          </section>


          {/* LIVE MONITORING AND MANUAL INPUT */}

          <section className="content-grid">


            {/* CONSUMPTION CHART */}

            <div className="panel chart-panel">

              <div className="panel-heading">

                <div>

                  <h3>Consumption Trend</h3>

                  <p className="muted">
                    {selectedLabInfo?.labName || selectedLab}
                    {' '}· latest readings
                  </p>

                </div>

                <span className="unit-tag">
                  POWER · W
                </span>

              </div>


              <div className="chart-wrap">

                {chartData.length ? (

                  <ResponsiveContainer
                    width="100%"
                    height="100%"
                  >

                    <LineChart
                      data={chartData}
                      margin={{
                        top: 10,
                        right: 18,
                        left: 0,
                        bottom: 0
                      }}
                    >

                      <CartesianGrid
                        strokeDasharray="3 3"
                        stroke="#e8edf3"
                      />

                      <XAxis
                        dataKey="index"
                        tick={{
                          fill: '#8290a3',
                          fontSize: 11
                        }}
                        label={{
                          value: 'Reading sequence',
                          position: 'insideBottom',
                          offset: -2,
                          fill: '#8290a3',
                          fontSize: 11
                        }}
                      />

                      <YAxis
                        tick={{
                          fill: '#8290a3',
                          fontSize: 11
                        }}
                      />

                      <Tooltip
                        labelFormatter={v =>
                          `Reading ${v}`
                        }
                        formatter={v => [
                          `${Number(v).toFixed(1)} W`,
                          'Power'
                        ]}
                      />

                      <Line
                        type="monotone"
                        dataKey="power"
                        stroke="#1677d2"
                        strokeWidth={2.5}
                        dot={false}
                        activeDot={{ r: 5 }}
                      />

                    </LineChart>

                  </ResponsiveContainer>

                ) : (

                  <div className="empty">
                    Start the simulator to generate readings.
                  </div>

                )}

              </div>

            </div>


            {/* MANUAL READING */}

            <div className="panel input-panel">

              <div className="panel-heading">

                <div>

                  <h3>Manual Reading</h3>

                  <p className="muted">
                    Enter a test reading for either lab.
                  </p>

                </div>

                <PlusCircle
                  size={20}
                  className="panel-icon"
                />

              </div>


              <form
                onSubmit={submitManual}
                className="form-grid"
              >

                <label>

                  Laboratory

                  <select
                    value={manual.labCode}
                    onChange={e =>
                      setManual({
                        ...manual,
                        labCode: e.target.value
                      })
                    }
                  >

                    {labs.map(l => (

                      <option
                        key={l.labCode}
                        value={l.labCode}
                      >
                        {l.labName}
                      </option>

                    ))}

                  </select>

                </label>


                <label>

                  Power (W)

                  <input
                    type="number"
                    min="0"
                    step="0.1"
                    required
                    value={manual.powerW}
                    onChange={e =>
                      setManual({
                        ...manual,
                        powerW: e.target.value
                      })
                    }
                  />

                </label>


                <label>

                  Energy for interval (kWh)

                  <input
                    type="number"
                    min="0"
                    step="0.001"
                    value={manual.energyKwh}
                    onChange={e =>
                      setManual({
                        ...manual,
                        energyKwh: e.target.value
                      })
                    }
                  />

                </label>


                <button
                  className="btn primary full"
                  disabled={busy}
                >

                  <PlusCircle size={15} />

                  Save Manual Reading

                </button>

              </form>


              <div className="small muted helper">
                Manual entries are labelled MANUAL;
                automatic values are labelled SIMULATED.
              </div>

            </div>

          </section>


          {/* VIRTUAL POWER CONTROL */}

          <PowerControl />


          {/* AI ANALYTICS */}

          <section
            className="section-heading"
            id="analytics"
          >

            <div>

              <h2>AI Intelligence</h2>

              <p className="muted">
                Run the selected lab's analysis using its stored readings.
              </p>

            </div>

          </section>


          <section className="content-grid ai-grid">


            {/* ANOMALY DETECTION */}

            <div className="panel ai-panel">

              <div className="ai-title">

                <div className="ai-icon purple">
                  <BrainCircuit size={20} />
                </div>

                <div>

                  <h3>Anomaly Detection</h3>

                  <p className="muted">
                    Isolation Forest + expected lab baseline
                  </p>

                </div>

              </div>


              <p className="panel-copy">
                Checks whether the latest reading is unusual
                compared with the lab's expected load and recent history.
              </p>


              <div className="button-row">

                <button
                  className="btn primary"
                  disabled={busy || analyzing || !selectedLab}
                  onClick={runAnomaly}
                >

                  {analyzing && (
                    <span className="loading-spinner" />
                  )}

                  {analyzing
                    ? 'Analyzing...'
                    : 'Analyze Selected Lab'}

                </button>


                <button
                  className="btn secondary"
                  disabled={busy || analyzing || !running || !selectedLab}
                  onClick={() => setTestAnomaly(true)}
                >
                  Trigger Test Anomaly
                </button>


                <button
                  className="btn secondary"
                  disabled={busy || analyzing || !selectedLab}
                  onClick={() => setTestAnomaly(false)}
                >
                  Clear Test Anomaly
                </button>

              </div>


              {analysis && (

                <div className={`result-box ${
                  anomalyActive
                    ? 'alert-result'
                    : 'normal-result'
                }`}>

                  <strong>
                    {analysis.isAnomaly
                      ? 'Unusual usage detected'
                      : 'No unusual usage detected'}
                  </strong>

                  <p>{analysis.reason}</p>

                  <p>
                    <b>Recommendation:</b>
                    {' '}{analysis.recommendation}
                  </p>

                  <span className="small muted">
                    Method: {analysis.method}
                  </span>

                </div>

              )}

            </div>


            {/* ENERGY PREDICTION */}

            <div className="panel ai-panel">

              <div className="ai-title">

                <div className="ai-icon green">
                  <ChartLine size={20} />
                </div>

                <div>

                  <h3>Energy Prediction</h3>

                  <p className="muted">
                    Random Forest regression
                  </p>

                </div>

              </div>


              <p className="panel-copy">
                Uses recent power readings to estimate consumption
                over the next four 15-minute intervals.
              </p>


              <button
                className="btn primary"
                disabled={busy || forecasting || !selectedLab}
                onClick={runForecast}
              >

                {forecasting && (
                  <span className="loading-spinner" />
                )}

                {forecasting
                  ? 'Predicting...'
                  : 'Predict Next Hour'}

              </button>


              {forecast && (

                <div className="result-box forecast-result">

                  <strong>
                    Estimated next-hour energy:
                    {' '}{forecast.nextHourEnergyKwh} kWh
                  </strong>


                  <div className="forecast-steps">

                    {forecast.steps?.map(step => (

                      <div key={step.step}>

                        <span>
                          Interval {step.step}
                        </span>

                        <b>
                          {step.predictedPowerW} W
                        </b>

                        <small>
                          {step.predictedEnergyKwh} kWh
                        </small>

                      </div>

                    ))}

                  </div>


                  <span className="small muted">
                    {forecast.method}
                  </span>

                  <p className="small muted">
                    {forecast.note}
                  </p>

                </div>

              )}

            </div>

          </section>


          {/* ALERT MANAGEMENT */}

          <section
            className="panel readings-panel"
            id="alerts"
          >

            <div className="panel-heading">

              <div>

                <h3>Critical Alerts & Notifications</h3>

                <p className="muted">
                  AI-generated and high-power consumption alerts
                </p>

              </div>

              <span className="unit-tag">
                {alerts.length} ALERTS
              </span>

            </div>


            {/* ALERT FILTERS */}

            <div className="alert-filters">

              <input
                type="text"
                placeholder="Search by alert ID or type..."
                value={alertSearch}
                onChange={e =>
                  setAlertSearch(e.target.value)
                }
              />


              <select
                value={alertStatusFilter}
                onChange={e =>
                  setAlertStatusFilter(e.target.value)
                }
              >

                <option value="ALL">All statuses</option>
                <option value="OPEN">Open</option>
                <option value="ACKNOWLEDGED">Acknowledged</option>
                <option value="RESOLVED">Resolved</option>

              </select>


              <select
                value={alertSeverityFilter}
                onChange={e =>
                  setAlertSeverityFilter(e.target.value)
                }
              >

                <option value="ALL">All severities</option>
                <option value="CRITICAL">Critical</option>
                <option value="HIGH">High</option>
                <option value="MEDIUM">Medium</option>
                <option value="LOW">Low</option>

              </select>


              <select
                value={alertLabFilter}
                onChange={e =>
                  setAlertLabFilter(e.target.value)
                }
              >

                <option value="ALL">
                  All laboratories
                </option>

                {labs.map(lab => (

                  <option
                    key={lab.labCode}
                    value={lab.labCode}
                  >
                    {lab.labCode}
                  </option>

                ))}

              </select>

            </div>


            {/* ALERT TABLE */}

            <div className="table-scroll">

              <table>

                <thead>

                  <tr>
                    <th>Alert ID</th>
                    <th>Laboratory</th>
                    <th>Alert Type</th>
                    <th>Severity</th>
                    <th>Detected Power</th>
                    <th>Status</th>
                    <th>Created At</th>
                    <th>Action</th>
                  </tr>

                </thead>


                <tbody>

                  {filteredAlerts.length === 0 ? (

                    <tr>
                      <td colSpan="8">
                        No alerts available.
                      </td>
                    </tr>

                  ) : (

                    filteredAlerts.map(alert => (

                      <tr key={alert.id}>

                        <td>#{alert.id}</td>

                        <td>{alert.labCode}</td>

                        <td>
                          {alert.alertType?.replaceAll('_', ' ') || '—'}
                        </td>

                        <td>

                          <span className={`state ${
                            alert.severity === 'CRITICAL' ||
                            alert.severity === 'HIGH'
                              ? 'warning'
                              : 'normal'
                          }`}>
                            {alert.severity}
                          </span>

                        </td>

                        <td>
                          {Number(
                            alert.detectedPowerW
                          ).toFixed(1)} W
                        </td>

                        <td>

                          <span className={`state ${
                            alert.status === 'OPEN'
                              ? 'warning'
                              : 'normal'
                          }`}>
                            {alert.status}
                          </span>

                        </td>

                        <td>
                          {alert.createdAt
                            ? new Date(
                                alert.createdAt
                              ).toLocaleString()
                            : '—'}
                        </td>

                        <td>

                          {alert.status === 'OPEN' && (

                            <button
                              className="btn secondary"
                              disabled={busy}
                              onClick={() =>
                                acknowledgeAlert(alert.id)
                              }
                            >
                              Acknowledge
                            </button>

                          )}


                          {alert.status === 'ACKNOWLEDGED' && (

                            <button
                              className="btn primary"
                              disabled={busy}
                              onClick={() =>
                                resolveAlert(alert.id)
                              }
                            >
                              Resolve
                            </button>

                          )}


                          {alert.status === 'RESOLVED' && (

                            <span className="state normal">
                              Completed
                            </span>

                          )}

                        </td>

                      </tr>

                    ))

                  )}

                </tbody>

              </table>

            </div>

          </section>


          {/* RECENT READINGS */}

          <section
            className="panel readings-panel"
            id="readings"
          >

            <div className="panel-heading">

              <div>

                <h3>Recent Readings</h3>

                <p className="muted">
                  {selectedLabInfo?.labName || selectedLab}
                </p>

              </div>

              <span className="unit-tag">
                LATEST 30
              </span>

            </div>


            <div className="table-scroll">

              <table>

                <thead>

                  <tr>
                    <th>Time</th>
                    <th>Source</th>
                    <th>Power</th>
                    <th>Interval Energy</th>
                  </tr>

                </thead>


                <tbody>

                  {[...readings]
                    .reverse()
                    .slice(0, 30)
                    .map(r => (

                      <tr key={r.id}>

                        <td>
                          {r.recordedAt
                            ? new Date(
                                r.recordedAt
                              ).toLocaleString()
                            : '—'}
                        </td>

                        <td>

                          <span className={`source-tag ${
                            r.source === 'MANUAL'
                              ? 'manual'
                              : 'simulated'
                          }`}>
                            {r.source}
                          </span>

                        </td>

                        <td>
                          {Number(r.powerW).toFixed(1)} W
                        </td>

                        <td>
                          {r.energyKwh == null
                            ? '—'
                            : `${Number(
                                r.energyKwh
                              ).toFixed(4)} kWh`}
                        </td>

                      </tr>

                    ))}


                  {!readings.length && (

                    <tr>
                      <td
                        colSpan="4"
                        className="empty-cell"
                      >
                        No readings yet.
                      </td>
                    </tr>

                  )}

                </tbody>

              </table>

            </div>

          </section>


          {/* ENERGY REPORTS */}

          <section
            className="section-heading"
            id="reports"
          >

            <div>

              <h2>Energy Reports & Analytics</h2>

              <p className="muted">
                Daily consumption, laboratory comparison
                and energy analysis.
              </p>

            </div>

          </section>


          <EnergyReports />


          {/* FOOTER */}

          <footer>
            POWERGUARD AI · Software prototype ·
            Simulated readings are for demonstration only.
          </footer>


        </main>

      </div>

    </div>

  );

}
