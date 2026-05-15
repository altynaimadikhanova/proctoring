import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { ShieldCheck, MonitorCheck, Users, BarChart3, ChevronRight } from "lucide-react";

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: "", password: "" });
  const [error, setError] = useState("");

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    try {
      await login(form.email, form.password);
      navigate("/");
    } catch (err) {
      setError(err.response?.data?.message || "Login failed");
    }
  };

  return (
    <div className="auth-shell auth-split">
      <section className="auth-hero">
        <div className="auth-hero-inner">
          <div className="auth-brand">
            <ShieldCheck size={18} />
            <div>
              <strong>ProctorGuard AI</strong>
              <p>Intelligent exam monitoring</p>
            </div>
          </div>
          <h1>Secure exams with fair evaluation.</h1>
          <p className="auth-subtext">
            AI-driven proctoring combines browser controls and camera analysis to keep online exams trusted.
          </p>
          <div className="auth-feature-list">
            <div className="auth-feature">
              <MonitorCheck size={16} />
              <span>Live browser protection</span>
            </div>
            <div className="auth-feature">
              <Users size={16} />
              <span>Identity and face checks</span>
            </div>
            <div className="auth-feature">
              <BarChart3 size={16} />
              <span>Risk score and PDF reports</span>
            </div>
          </div>
        </div>
      </section>

      <section className="auth-panel">
        <form className="auth-card" onSubmit={submit}>
          <div className="auth-card-icon">
            <ShieldCheck size={18} />
          </div>
          <h2>Sign In</h2>
          <p className="muted">Enter your account details to continue.</p>
          <input placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <input type="password" placeholder="Password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
          {error && <p className="error">{error}</p>}
          <button className="btn">
            Login <ChevronRight size={16} />
          </button>
          <p className="auth-link">Need an account? <Link to="/register">Register</Link></p>
        </form>
      </section>
    </div>
  );
}
