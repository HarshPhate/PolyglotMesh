import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getMetrics } from "../services/api";

export default function DashboardPage() {
  const [metrics, setMetrics] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    getMetrics(5)
      .then((r) => setMetrics(r.data))
      .catch((e) => setError(e.message));
  }, []);

  return (
    <>
      <div className="page-header">
        <h1>PolyglotMesh Dashboard</h1>
        <p>GraalVM multi-language execution platform — Python · JavaScript · Java</p>
      </div>

      {error && <div className="state-msg" style={{ color: "var(--danger)" }}>Could not reach backend: {error}</div>}

      {metrics && (
        <div className="stat-grid">
          <div className="stat-card">
            <div className="label">Total Runs</div>
            <div className="value">{metrics.totalExecutions}</div>
          </div>
          <div className="stat-card">
            <div className="label">Successful</div>
            <div className="value" style={{ color: "var(--success)" }}>{metrics.successfulExecutions}</div>
          </div>
          <div className="stat-card">
            <div className="label">Failed</div>
            <div className="value" style={{ color: "var(--danger)" }}>{metrics.failedExecutions}</div>
          </div>
          <div className="stat-card">
            <div className="label">Avg Time</div>
            <div className="value">{metrics.averageExecutionTimeMs.toFixed(1)}</div>
            <div className="sub">milliseconds</div>
          </div>
          <div className="stat-card">
            <div className="label">Active Now</div>
            <div className="value">{metrics.activeExecutions}</div>
          </div>
          <div className="stat-card">
            <div className="label">JVM Heap</div>
            <div className="value" style={{ fontSize: "1rem", paddingTop: "4px" }}>
              {(metrics.jvmHeapUsedBytes / 1024 / 1024).toFixed(0)} MB
            </div>
            <div className="sub">of {(metrics.jvmHeapMaxBytes / 1024 / 1024).toFixed(0)} MB max</div>
          </div>
        </div>
      )}

      <div className="page-content">
        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "16px" }}>
          <div className="card">
            <h3 style={{ marginBottom: "10px", color: "var(--accent)" }}>Quick Actions</h3>
            <div style={{ display: "flex", flexDirection: "column", gap: "8px" }}>
              <Link to="/editor" className="btn btn-primary" style={{ textDecoration: "none", justifyContent: "center" }}>Open Code Editor</Link>
              <Link to="/scripts" className="btn btn-secondary" style={{ textDecoration: "none", justifyContent: "center" }}>Manage Scripts</Link>
              <Link to="/metrics" className="btn btn-secondary" style={{ textDecoration: "none", justifyContent: "center" }}>View Performance Metrics</Link>
            </div>
          </div>
          <div className="card">
            <h3 style={{ marginBottom: "10px", color: "var(--accent)" }}>Runtime Stack</h3>
            <table className="data-table">
              <tbody>
                <tr><td>Java</td><td><span className="badge badge-success">JDK 21 Process</span></td></tr>
                <tr><td>Python</td><td><span className="badge badge-info">GraalPy 24.1.2</span></td></tr>
                <tr><td>JavaScript</td><td><span className="badge badge-info">GraalJS 24.1.2</span></td></tr>
                <tr><td>Web API</td><td><span className="badge badge-success">Spring WebFlux</span></td></tr>
                <tr><td>Storage</td><td><span className="badge badge-success">Reactive MongoDB</span></td></tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </>
  );
}
