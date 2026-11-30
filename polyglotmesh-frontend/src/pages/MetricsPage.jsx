import React, { useEffect, useState } from "react";
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Cell
} from "recharts";
import { getMetrics, runBenchmark } from "../services/api";

const COLORS = { python: "#3fb950", js: "#f0a500", java: "#0e9efd" };

export default function MetricsPage() {
  const [metrics, setMetrics] = useState(null);
  const [bench, setBench] = useState(null);
  const [benchLoading, setBenchLoading] = useState(false);
  const [benchLang, setBenchLang] = useState("python");
  const [benchIter, setBenchIter] = useState(5);

  const refresh = () =>
    getMetrics(10).then((r) => setMetrics(r.data)).catch(() => {});

  useEffect(() => { refresh(); }, []);

  const handleBenchmark = async () => {
    setBenchLoading(true);
    setBench(null);
    try {
      const { data } = await runBenchmark(benchLang, benchIter);
      setBench(data);
    } catch (e) {
      setBench({ error: e.message });
    } finally {
      setBenchLoading(false);
    }
  };

  const langChartData = metrics
    ? Object.entries(metrics.byLanguage || {}).map(([lang, s]) => ({
        lang,
        avg: parseFloat(s.averageExecutionTimeMs.toFixed(2)),
        count: s.count,
      }))
    : [];

  return (
    <>
      <div className="page-header">
        <h1>Performance Metrics</h1>
        <p>Real JVM memory and execution time measurements — counters reset on restart</p>
      </div>

      {metrics && (
        <>
          <div className="stat-grid">
            <div className="stat-card"><div className="label">Total Runs</div><div className="value">{metrics.totalExecutions}</div></div>
            <div className="stat-card"><div className="label">Succeeded</div><div className="value" style={{ color: "var(--success)" }}>{metrics.successfulExecutions}</div></div>
            <div className="stat-card"><div className="label">Failed</div><div className="value" style={{ color: "var(--danger)" }}>{metrics.failedExecutions}</div></div>
            <div className="stat-card"><div className="label">Avg Time</div><div className="value">{metrics.averageExecutionTimeMs.toFixed(1)} ms</div></div>
            <div className="stat-card"><div className="label">Heap Used</div><div className="value" style={{ fontSize: "1rem", paddingTop: "4px" }}>{(metrics.jvmHeapUsedBytes / 1024 / 1024).toFixed(1)} MB</div></div>
            <div className="stat-card"><div className="label">Non-Heap</div><div className="value" style={{ fontSize: "1rem", paddingTop: "4px" }}>{(metrics.jvmNonHeapUsedBytes / 1024 / 1024).toFixed(1)} MB</div></div>
          </div>

          {langChartData.length > 0 && (
            <div className="page-content" style={{ paddingTop: 0 }}>
              <div className="card" style={{ marginBottom: "16px" }}>
                <h3 style={{ marginBottom: "12px" }}>Avg Execution Time by Language (ms)</h3>
                <ResponsiveContainer width="100%" height={200}>
                  <BarChart data={langChartData} margin={{ top: 4, right: 20, bottom: 4, left: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#3c3c3c" />
                    <XAxis dataKey="lang" tick={{ fill: "#9d9d9d", fontSize: 12 }} />
                    <YAxis tick={{ fill: "#9d9d9d", fontSize: 12 }} />
                    <Tooltip contentStyle={{ background: "#252526", border: "1px solid #3c3c3c", fontSize: "0.82rem" }} />
                    <Bar dataKey="avg" radius={[4, 4, 0, 0]}>
                      {langChartData.map((entry) => (
                        <Cell key={entry.lang} fill={COLORS[entry.lang] || "#0e9efd"} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}
        </>
      )}

      {/* Benchmark */}
      <div className="page-content" style={{ paddingTop: 0 }}>
        <div className="card">
          <h3 style={{ marginBottom: "12px" }}>GraalVM vs HTTP Benchmark</h3>
          <div style={{ display: "flex", gap: "10px", alignItems: "flex-end", flexWrap: "wrap", marginBottom: "14px" }}>
            <div className="form-group" style={{ margin: 0 }}>
              <label>Language</label>
              <select className="form-control" value={benchLang} onChange={(e) => setBenchLang(e.target.value)}>
                <option value="python">Python</option>
                <option value="js">JavaScript</option>
                <option value="java">Java</option>
              </select>
            </div>
            <div className="form-group" style={{ margin: 0 }}>
              <label>Iterations (1-50)</label>
              <input type="number" className="form-control" min={1} max={50} value={benchIter}
                onChange={(e) => setBenchIter(Number(e.target.value))} style={{ width: "90px" }} />
            </div>
            <button className="btn btn-primary" onClick={handleBenchmark} disabled={benchLoading}>
              {benchLoading ? "Running…" : "▶ Run Benchmark"}
            </button>
          </div>

          {bench && !bench.error && (
            <table className="data-table">
              <thead>
                <tr>
                  <th>Target</th>
                  <th>Avg (ms)</th>
                  <th>Min (ms)</th>
                  <th>P95 (ms)</th>
                  <th>Success</th>
                  <th>Note</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td><span className="badge badge-success">Direct GraalVM</span></td>
                  <td>{bench.directGraalVm.averageTimeMs.toFixed(2)}</td>
                  <td>{bench.directGraalVm.minTimeMs.toFixed(2)}</td>
                  <td>{bench.directGraalVm.p95TimeMs.toFixed(2)}</td>
                  <td>{bench.directGraalVm.successCount}/{benchIter}</td>
                  <td style={{ fontSize: "0.75rem", color: "var(--text-muted)" }}>In-JVM, no network</td>
                </tr>
                <tr>
                  <td><span className="badge badge-info">HTTP Service</span></td>
                  <td>{bench.httpMicroservice.available ? bench.httpMicroservice.averageTimeMs.toFixed(2) : "N/A"}</td>
                  <td>{bench.httpMicroservice.available ? bench.httpMicroservice.minTimeMs.toFixed(2) : "N/A"}</td>
                  <td>{bench.httpMicroservice.available ? bench.httpMicroservice.p95TimeMs.toFixed(2) : "N/A"}</td>
                  <td>{bench.httpMicroservice.available ? bench.httpMicroservice.successCount : "—"}</td>
                  <td style={{ fontSize: "0.75rem", color: "var(--text-muted)" }}>{bench.httpMicroservice.error || "Incl. HTTP overhead"}</td>
                </tr>
              </tbody>
            </table>
          )}
          {bench?.error && <div style={{ color: "var(--danger)", marginTop: "8px" }}>{bench.error}</div>}
          {bench && <div style={{ marginTop: "10px", fontSize: "0.75rem", color: "var(--text-muted)" }}>{bench.measurementNote}</div>}
        </div>
      </div>
    </>
  );
}
