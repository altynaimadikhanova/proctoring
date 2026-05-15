import { useEffect, useState } from "react";
import api from "../api/client";

export default function AdminAuditLogsPage() {
  const [users, setUsers] = useState([]);
  const [logs, setLogs] = useState([]);
  const [violations, setViolations] = useState([]);

  useEffect(() => {
    api.get("/api/admin/users").then((res) => setUsers(res.data)).catch(() => setUsers([]));
    api.get("/api/admin/audit-logs").then((res) => setLogs(res.data)).catch(() => setLogs([]));
    api.get("/api/admin/violations").then((res) => setViolations(res.data)).catch(() => setViolations([]));
  }, []);

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Admin Audit Logs</h2>
          <p className="muted">Full visibility across users, audit events, and all violations.</p>
        </div>
      </div>
      <div className="grid">
        <div className="card">
          <h3>Users</h3>
          {users.map((u) => (
            <p key={u.id}>{u.fullName} ({u.role}) - {u.email}</p>
          ))}
          {users.length === 0 && <p className="muted">No users found.</p>}
        </div>
        <div className="card">
          <h3>Audit Logs</h3>
          {logs.map((l) => (
            <p key={l.id}>[{l.timestamp}] {l.action} - {l.details}</p>
          ))}
          {logs.length === 0 && <p className="muted">No logs found.</p>}
        </div>
        <div className="card">
          <h3>Violations</h3>
          {violations.map((v) => (
            <p key={v.id}>{v.violationType} ({v.severity}) - session {v.session?.id}</p>
          ))}
          {violations.length === 0 && <p className="muted">No violations found.</p>}
        </div>
      </div>
    </div>
  );
}
