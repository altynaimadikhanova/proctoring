import { useEffect, useState } from "react";
import api from "../api/client";

export default function ReportsPage() {
  const [sessions, setSessions] = useState([]);

  useEffect(() => {
    api.get("/api/sessions").then((res) => setSessions(res.data)).catch(() => setSessions([]));
  }, []);

  const openReport = (sessionId) => {
    const token = localStorage.getItem("pg_token");
    const url = `${import.meta.env.VITE_API_BASE_URL || "http://localhost:8080"}/api/reports/${sessionId}/pdf`;
    fetch(url, { headers: { Authorization: `Bearer ${token}` } })
      .then((res) => {
        if (!res.ok) {
          throw new Error("Failed to download report");
        }
        return res.blob();
      })
      .then((blob) => {
        const objectUrl = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = objectUrl;
        link.download = `session-${sessionId}-report.pdf`;
        link.click();
        URL.revokeObjectURL(objectUrl);
      })
      .catch(() => {});
  };

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Reports</h2>
          <p className="muted">Download finalized integrity reports for completed sessions.</p>
        </div>
      </div>
      <div className="card">
        {sessions.map((s) => (
          <div key={s.id} className="row">
            <span>{s.exam?.title} | {s.student?.fullName} | {s.status} | Score {s.cheatingScore}</span>
            <button className="btn small" onClick={() => openReport(s.id)}>Download PDF</button>
          </div>
        ))}
        {sessions.length === 0 && <p className="muted">No sessions found.</p>}
      </div>
    </div>
  );
}
