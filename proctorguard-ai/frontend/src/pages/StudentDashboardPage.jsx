import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/client";
import { useAuth } from "../context/AuthContext";
import { Clock3, Play, ShieldCheck, AlertTriangle } from "lucide-react";

export default function StudentDashboardPage() {
  const { user } = useAuth();
  const [exams, setExams] = useState([]);
  const [sessions, setSessions] = useState([]);

  useEffect(() => {
    api.get("/api/exams").then((res) => setExams(res.data)).catch(() => setExams([]));
    api.get("/api/sessions").then((res) => setSessions(res.data)).catch(() => setSessions([]));
  }, []);

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Student Dashboard</h2>
          <p className="muted">Welcome back, {user?.fullName}. Stay ready for monitored sessions.</p>
        </div>
        <div className="stats-inline">
          <div className="stat-pill">
            <span>Active Exams</span>
            <strong>{exams.length}</strong>
          </div>
          <div className="stat-pill">
            <span>My Sessions</span>
            <strong>{sessions.length}</strong>
          </div>
        </div>
      </div>
      <div className="grid">
        <div className="card">
          <h3>Available Exams</h3>
          <div className="exam-card-list">
            {exams.map((exam) => (
              <div key={exam.id} className="exam-card">
                <div className="exam-card-head">
                  <strong>{exam.title}</strong>
                  <span className="exam-chip">
                    <ShieldCheck size={13} /> Proctored
                  </span>
                </div>
                <div className="exam-meta">
                  <span><Clock3 size={13} /> {exam.durationMinutes} min</span>
                  <span><AlertTriangle size={13} /> Violations tracked</span>
                </div>
                <Link className="btn small exam-start" to={`/exam-rules/${exam.id}`}>
                  <Play size={14} /> Start Exam
                </Link>
              </div>
            ))}
          </div>
          {exams.length === 0 && (
            <p className="muted">No active exams right now.</p>
          )}
        </div>
        <div className="card">
          <h3>My Sessions</h3>
          {sessions.map((session) => (
            <div key={session.id} className="session-item">
              <strong>{session.exam?.title}</strong>
              <span>{session.status} | Cheating Score: {session.cheatingScore}</span>
            </div>
          ))}
          {sessions.length === 0 && <p className="muted">No sessions yet.</p>}
        </div>
      </div>
    </div>
  );
}
