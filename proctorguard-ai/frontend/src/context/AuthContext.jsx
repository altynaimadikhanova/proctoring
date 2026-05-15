import { createContext, useContext, useMemo, useState } from "react";
import api from "../api/client";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem("pg_user");
    return raw ? JSON.parse(raw) : null;
  });

  const login = async (email, password) => {
    const { data } = await api.post("/api/auth/login", { email, password });
    localStorage.setItem("pg_token", data.token);
    const current = {
      fullName: data.fullName,
      email: data.email,
      role: data.role
    };
    localStorage.setItem("pg_user", JSON.stringify(current));
    setUser(current);
  };

  const register = async (payload) => {
    const { data } = await api.post("/api/auth/register", payload);
    localStorage.setItem("pg_token", data.token);
    const current = {
      fullName: data.fullName,
      email: data.email,
      role: data.role
    };
    localStorage.setItem("pg_user", JSON.stringify(current));
    setUser(current);
  };

  const logout = () => {
    localStorage.removeItem("pg_token");
    localStorage.removeItem("pg_user");
    setUser(null);
  };

  const value = useMemo(() => ({ user, setUser, login, register, logout }), [user]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return ctx;
}
