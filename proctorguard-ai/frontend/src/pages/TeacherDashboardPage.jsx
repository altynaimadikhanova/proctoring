import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/client";

export default function TeacherDashboardPage() {
  const [data, setData] = useState({ sessions: [], recentViolations: [] });

  useEffect(() => {
    api.get("/api/teacher/dashboard")
      .then((res) => setData(res.data))
      .catch(() => setData({ sessions: [], recentViolations: [] }));
  }, []);

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Teacher Dashboard</h2>
          <p className="muted">Monitor live sessions, integrity risk, and recent violations in one place.</p>
        </div>
      </div>
      <div className="grid">
        <div className="card">
          <h3>Overview</h3>
          <div className="metric-list">
            <div className="metric-row"><span>Active Exams</span><strong>{data.activeExams || 0}</strong></div>
            <div className="metric-row"><span>Active Sessions</span><strong>{data.activeSessions || 0}</strong></div>
          </div>
          <Link className="btn small" to="/proctoring-grid">Open Proctoring Grid</Link>
        </div>
        <div className="card">
          <h3>Student Sessions</h3>
          {data.sessions?.map((s) => (
            <div key={s.id} className="session-item">
              <strong>{s.student?.fullName}</strong>
              <span>{s.exam?.title} | {s.status} | Score {s.cheatingScore}</span>
            </div>
          ))}
          {!data.sessions?.length && <p className="muted">No sessions yet.</p>}
        </div>
        <div className="card">
          <h3>Recent Violations</h3>
          {data.recentViolations?.map((v) => (
            <div key={v.id} className="session-item">
              <strong>{v.violationType}</strong>
              <span>{v.severity} | session {v.session?.id}</span>
            </div>
          ))}
          {!data.recentViolations?.length && <p className="muted">No recent violations.</p>}
        </div>
      </div>
    </div>
  );
}
