
import React, { useEffect, useState } from "react";
import { api } from "./api";

import {
  ResponsiveContainer,
  LineChart,
  Line,
  BarChart,
  Bar,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  Legend
} from "recharts";

export default function EnergyReports() {
  const today = new Date().toISOString().slice(0, 10);

  const [fromDate, setFromDate] = useState(today);
  const [toDate, setToDate] = useState(today);
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function loadReport() {
    if (fromDate > toDate) {
      setError("From date cannot be later than To date.");
      return;
    }

    try {
      setLoading(true);
      setError("");

      const data = await api.energyReport(fromDate, toDate);
      setReport(data);
    } catch (err) {
      setError(
        err?.message || "Unable to load energy report."
      );
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadReport();
  }, []);

  function downloadCSV() {
    if (!report) return;

    const rows = [
      ["PowerGuard AI Energy Report"],
      ["From Date", report.fromDate],
      ["To Date", report.toDate],
      ["Total Energy (kWh)", report.totalEnergyKwh],
      ["Peak Power (W)", report.peakPowerW],
      ["Total Readings", report.totalReadings],
      [],
      ["Daily Energy"],
      ["Date", "Energy (kWh)", "Reading Count"],
      ...report.dailyEnergy.map(item => [
        item.date,
        item.energyKwh,
        item.readingCount
      ]),
      [],
      ["Laboratory Comparison"],
      ["Lab Code", "Lab Name", "Energy (kWh)", "Peak Power (W)", "Readings"],
      ...report.laboratoryComparison.map(item => [
        item.labCode,
        item.labName,
        item.energyKwh,
        item.peakPowerW,
        item.readingCount
      ])
    ];

    const csv = rows
      .map(row =>
        row.map(value => {
          const text = String(value ?? "");
          return `"${text.replace(/"/g, '""')}"`;
        }).join(",")
      )
      .join("\n");

    const blob = new Blob([csv], {
      type: "text/csv;charset=utf-8;"
    });

    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");

    link.href = url;
    link.download = `powerguard-energy-${fromDate}-to-${toDate}.csv`;
    link.click();

    URL.revokeObjectURL(url);
  }

  const formatEnergy = value =>
    Number(value || 0).toFixed(3);

  const labs = report?.laboratoryComparison || [];
const days = report?.dailyEnergy || [];

const highestEnergyLab = labs.length
  ? [...labs].sort((a, b) => b.energyKwh - a.energyKwh)[0]
  : null;

const highestPeakLab = labs.length
  ? [...labs].sort((a, b) => b.peakPowerW - a.peakPowerW)[0]
  : null;

const highestEnergyDay = days.length
  ? [...days].sort((a, b) => b.energyKwh - a.energyKwh)[0]
  : null;

const averageLabEnergy = labs.length
  ? labs.reduce((sum, lab) => sum + Number(lab.energyKwh || 0), 0) / labs.length
  : 0;

const highConsumptionLabs = averageLabEnergy > 0
  ? labs.filter(lab => Number(lab.energyKwh) > averageLabEnergy * 1.25)
  : [];

  return (
    <section className="energy-reports">
      <div className="energy-header">
        <div>
          <h2>Energy Reports</h2>
          <p>Monitor and analyze laboratory energy consumption.</p>
        </div>

        <button onClick={downloadCSV} disabled={!report}>
          Download CSV
        </button>
      </div>

      <div className="energy-filters">
        <label>
          From Date
          <input
            type="date"
            value={fromDate}
            onChange={e => setFromDate(e.target.value)}
          />
        </label>

        <label>
          To Date
          <input
            type="date"
            value={toDate}
            onChange={e => setToDate(e.target.value)}
          />
        </label>

        <button onClick={loadReport} disabled={loading}>
          {loading ? "Loading..." : "Generate Report"}
        </button>
      </div>

      {error && <p role="alert" className="report-error">{error}</p>}

      {loading && <p>Loading energy report...</p>}

      {report && !loading && (
        <>
          <div className="energy-summary">
            <article>
              <span>Total Energy</span>
              <strong>{formatEnergy(report.totalEnergyKwh)} kWh</strong>
            </article>

            <article>
              <span>Peak Power</span>
              <strong>{formatEnergy(report.peakPowerW)} W</strong>
            </article>

            <article>
              <span>Total Readings</span>
              <strong>{report.totalReadings}</strong>
            </article>

            <article>
              <span>Peak Recorded At</span>
              <strong>
                {report.peakRecordedAt
                  ? new Date(report.peakRecordedAt).toLocaleString()
                  : "No data"}
              </strong>
            </article>
          </div>


{/* ENERGY CONSUMPTION INSIGHTS */}
<div className="energy-insights">
  <h3>Energy Consumption Insights</h3>

  <div className="insights-grid">

    <article className="insight-card">
      <span>Highest Energy Consumer</span>
      <strong>
        {highestEnergyLab?.labName || "No data"}
      </strong>
      <p>
        {highestEnergyLab
          ? `${formatEnergy(highestEnergyLab.energyKwh)} kWh consumed`
          : "No laboratory data available"}
      </p>
    </article>

    <article className="insight-card">
      <span>Highest Peak Power</span>
      <strong>
        {highestPeakLab?.labName || "No data"}
      </strong>
      <p>
        {highestPeakLab
          ? `${formatEnergy(highestPeakLab.peakPowerW)} W`
          : "No peak power data available"}
      </p>
    </article>

    <article className="insight-card">
      <span>Highest Consumption Day</span>
      <strong>
        {highestEnergyDay?.date || "No data"}
      </strong>
      <p>
        {highestEnergyDay
          ? `${formatEnergy(highestEnergyDay.energyKwh)} kWh consumed`
          : "No daily data available"}
      </p>
    </article>

    <article className="insight-card">
      <span>High Consumption Warning</span>
      <strong>
        {highConsumptionLabs.length > 0
          ? `${highConsumptionLabs.length} Laboratory(s)`
          : "No Warning"}
      </strong>
      <p>
        {highConsumptionLabs.length > 0
          ? highConsumptionLabs.map(lab => lab.labCode).join(", ") +
            " exceeds 125% of the average laboratory energy."
          : "No laboratory exceeds 125% of average consumption."}
      </p>
    </article>

  </div>
</div>

<div className="energy-charts-grid">

  {/* DAILY ENERGY LINE CHART */}
  <article className="energy-chart-card">
    <h3>Daily Energy Consumption Trend</h3>

    <div style={{ width: "100%", height: 280 }}>
      <ResponsiveContainer>
        <LineChart data={report.dailyEnergy}>
          <CartesianGrid strokeDasharray="3 3" />
          <XAxis dataKey="date" />
          <YAxis />
          <Tooltip />
          <Legend />
          <Line
            type="monotone"
            dataKey="energyKwh"
            name="Energy (kWh)"
            stroke="#38bdf8"
            strokeWidth={3}
            dot={{ r: 4 }}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  </article>

  {/* LAB ENERGY COMPARISON */}
  <article className="energy-chart-card">
    <h3>Laboratory Energy Comparison</h3>

    <div style={{ width: "100%", height: 280 }}>
      <ResponsiveContainer>
        <BarChart data={report.laboratoryComparison}>
          <CartesianGrid strokeDasharray="3 3" />
          <XAxis dataKey="labCode" />
          <YAxis />
          <Tooltip />
          <Legend />
          <Bar
            dataKey="energyKwh"
            name="Energy (kWh)"
            fill="#818cf8"
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  </article>

  {/* PEAK POWER COMPARISON */}
  <article className="energy-chart-card">
    <h3>Laboratory Peak Power</h3>

    <div style={{ width: "100%", height: 280 }}>
      <ResponsiveContainer>
        <BarChart data={report.laboratoryComparison}>
          <CartesianGrid strokeDasharray="3 3" />
          <XAxis dataKey="labCode" />
          <YAxis />
          <Tooltip />
          <Legend />
          <Bar
            dataKey="peakPowerW"
            name="Peak Power (W)"
            fill="#f59e0b"
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  </article>

</div>


          <div className="energy-table-section">
            <h3>Daily Energy Consumption</h3>

            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Energy (kWh)</th>
                    <th>Readings</th>
                  </tr>
                </thead>
                <tbody>
                  {report.dailyEnergy.map(item => (
                    <tr key={item.date}>
                      <td>{item.date}</td>
                      <td>{formatEnergy(item.energyKwh)}</td>
                      <td>{item.readingCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="energy-table-section">
            <h3>Laboratory Comparison</h3>

            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Lab Code</th>
                    <th>Laboratory</th>
                    <th>Energy (kWh)</th>
                    <th>Peak Power (W)</th>
                    <th>Readings</th>
                  </tr>
                </thead>
                <tbody>
                  {report.laboratoryComparison.map(lab => (
                    <tr key={lab.labCode}>
                      <td>{lab.labCode}</td>
                      <td>{lab.labName}</td>
                      <td>{formatEnergy(lab.energyKwh)}</td>
                      <td>{formatEnergy(lab.peakPowerW)}</td>
                      <td>{lab.readingCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </section>
  );
}
