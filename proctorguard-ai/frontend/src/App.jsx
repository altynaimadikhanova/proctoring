import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./context/AuthContext";
import NavBar from "./components/NavBar";
import ProtectedRoute from "./components/ProtectedRoute";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import StudentDashboardPage from "./pages/StudentDashboardPage";
import ExamRulesPage from "./pages/ExamRulesPage";
import FaceVerificationPage from "./pages/FaceVerificationPage";
import ExamPage from "./pages/ExamPage";
import TeacherDashboardPage from "./pages/TeacherDashboardPage";
import ProctoringGridPage from "./pages/ProctoringGridPage";
import ReportsPage from "./pages/ReportsPage";
import AdminAuditLogsPage from "./pages/AdminAuditLogsPage";

function HomeRoute() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (user.role === "STUDENT") return <StudentDashboardPage />;
  return <TeacherDashboardPage />;
}

export default function App() {
  return (
    <>
      <NavBar />
      <Routes>
        <Route path="/" element={<HomeRoute />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route
          path="/exam-rules/:examId"
          element={<ProtectedRoute roles={["STUDENT"]}><ExamRulesPage /></ProtectedRoute>}
        />
        <Route
          path="/face-verification/:examId"
          element={<ProtectedRoute roles={["STUDENT"]}><FaceVerificationPage /></ProtectedRoute>}
        />
        <Route
          path="/exam/:examId"
          element={<ProtectedRoute roles={["STUDENT"]}><ExamPage /></ProtectedRoute>}
        />
        <Route
          path="/teacher"
          element={<ProtectedRoute roles={["TEACHER", "ADMIN"]}><TeacherDashboardPage /></ProtectedRoute>}
        />
        <Route
          path="/proctoring-grid"
          element={<ProtectedRoute roles={["TEACHER", "ADMIN"]}><ProctoringGridPage /></ProtectedRoute>}
        />
        <Route
          path="/reports"
          element={<ProtectedRoute roles={["STUDENT", "TEACHER", "ADMIN"]}><ReportsPage /></ProtectedRoute>}
        />
        <Route
          path="/admin/audit-logs"
          element={<ProtectedRoute roles={["ADMIN"]}><AdminAuditLogsPage /></ProtectedRoute>}
        />
      </Routes>
    </>
  );
}
