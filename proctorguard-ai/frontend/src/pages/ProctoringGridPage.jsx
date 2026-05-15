import { useEffect, useState } from "react";
import api from "../api/client";

export default function ProctoringGridPage() {
  const [sessions, setSessions] = useState([]);
  const [recentViolations, setRecentViolations] = useState([]);

  useEffect(() => {
    api.get("/api/teacher/dashboard").then((res) => {
      setSessions(res.data.sessions || []);
      setRecentViolations(res.data.recentViolations || []);
    }).catch(() => {
      setSessions([]);
      setRecentViolations([]);
    });
  }, []);

  const lastViolationBySession = (sessionId) => recentViolations.find((v) => v.session?.id === sessionId);

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Proctoring Grid</h2>
          <p className="muted">Live student monitoring with risk-focused highlighting.</p>
        </div>
      </div>
      <div className="card-grid">
        {sessions.map((s) => {
          const last = lastViolationBySession(s.id);
          const risk = s.cheatingScore > 60 || last?.severity === "HIGH";
          return (
            <div key={s.id} className={`student-card ${risk ? "risk" : ""}`}>
              <h4>{s.student?.fullName}</h4>
              <p className="muted">{s.exam?.title}</p>
              <div className="metric-list compact">
                <div className="metric-row"><span>Status</span><strong>{s.status}</strong></div>
                <div className="metric-row"><span>Cheating Score</span><strong>{s.cheatingScore}</strong></div>
                <div className="metric-row"><span>Last Violation</span><strong>{last ? `${last.violationType}` : "None"}</strong></div>
              </div>
              <p>Camera: <span className="ok">MOCK LIVE</span></p>
            </div>
          );
        })}
        {sessions.length === 0 && <div className="card"><p className="muted">No active sessions.</p></div>}
      </div>
    </div>
  );
}
