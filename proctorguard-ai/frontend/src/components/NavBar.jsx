import { LayoutDashboard, LogOut, ShieldCheck, FileText, Users, UserCog } from "lucide-react";
import { NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function NavBar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const onLogout = () => {
    logout();
    navigate("/login");
  };

  if (!user) return null;

  return (
    <header className="nav">
      <div className="nav-brand">
        <ShieldCheck size={18} />
        <span>ProctorGuard AI</span>
      </div>
      <nav>
        <NavLink to="/" className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}>
          <LayoutDashboard size={15} />
          <span>Dashboard</span>
        </NavLink>
        {user.role !== "STUDENT" && (
          <NavLink to="/teacher" className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}>
            <Users size={15} />
            <span>Teacher</span>
          </NavLink>
        )}
        {user.role === "ADMIN" && (
          <NavLink to="/admin/audit-logs" className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}>
            <UserCog size={15} />
            <span>Admin</span>
          </NavLink>
        )}
        <NavLink to="/reports" className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}>
          <FileText size={15} />
          <span>Reports</span>
        </NavLink>
        <span className="role-chip">{user.role}</span>
        <button className="btn ghost icon-btn" onClick={onLogout} title="Logout">
          <LogOut size={15} />
          <span>Logout</span>
        </button>
      </nav>
    </header>
  );
}
