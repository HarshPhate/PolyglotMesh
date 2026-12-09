import React, { useEffect, useState } from "react";
import { getHistory } from "../services/api";

function fmt(ts) {
  if (!ts) return "-";
  return new Date(ts).toLocaleString();
}

export default function HistoryPage() {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    getHistory(50)
      .then((r) => setHistory(r.data.recentHistory || []))
      .catch(() => setHistory([]))
      .finally(() => setLoading(false));
  }, []);

  return (
    <>
      <div className="page-header">
        <h1>Execution History</h1>
        <p>Last 50 code executions persisted in MongoDB</p>
      </div>
      <div className="page-content">
        {loading && <div className="state-msg">Loading history…</div>}
        {!loading && history.length === 0 && (
          <div className="state-msg">No executions yet. Run some code in the Editor!</div>
        )}
        {!loading && history.length > 0 && (
          <table className="data-table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Language</th>
                <th>Status</th>
                <th>Time (ms)</th>
                <th>Isolation</th>
                <th>Output / Error</th>
              </tr>
            </thead>
            <tbody>
              {history.map((rec) => (
                <tr key={rec.id || rec.requestId}>
                  <td style={{ whiteSpace: "nowrap" }}>{fmt(rec.executedAt)}</td>
                  <td><span className="badge badge-info">{rec.language}</span></td>
                  <td>
                    {rec.cancelled
                      ? <span className="badge" style={{ background: "rgba(210,153,34,0.15)", color: "var(--warning)" }}>cancelled</span>
                      : rec.success
                        ? <span className="badge badge-success">ok</span>
                        : <span className="badge badge-error">error</span>}
                  </td>
                  <td>{rec.executionTimeMs}</td>
                  <td style={{ fontSize: "0.75rem", color: "var(--text-muted)" }}>{rec.isolationMode}</td>
                  <td style={{ fontFamily: "var(--font-mono)", fontSize: "0.78rem", maxWidth: "360px", color: rec.success ? "var(--success)" : "var(--danger)" }}>
                    {rec.success ? rec.outputPreview || "(no output)" : rec.error || rec.errorType}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}
