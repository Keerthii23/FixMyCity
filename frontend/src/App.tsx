import { Link, Navigate, Route, Routes } from "react-router-dom";
import DashboardPage from "./pages/DashboardPage";
import LoginPage from "./pages/LoginPage";
import MyIssuesPage from "./pages/MyIssuesPage";
import RegisterPage from "./pages/RegisterPage";
import ReportIssuePage from "./pages/ReportIssuePage";
import ProfilePage from "./pages/ProfilePage";
import NotificationsPage from "./pages/NotificationsPage";
import EmployeeIssuesPage from "./pages/EmployeeIssuesPage";
import DepartmentIssuesPage from "./pages/DepartmentIssuesPage";
import AdminDashboardPage from "./pages/AdminDashboardPage";

function LandingPage() {
  return (
    <main className="app-shell">
      <header className="site-header">
        <Link className="brand" to="/" aria-label="FixMyCity home">
          <span className="brand-mark" aria-hidden="true">F</span><span>FixMyCity</span>
        </Link>
        <span className="header-label">Civic issue reporting</span>
      </header>
      <section className="hero" aria-labelledby="hero-title">
        <p className="eyebrow">A better city starts with a report</p>
        <h1 id="hero-title">See an issue?<br /><span>Make it heard.</span></h1>
        <p className="hero-copy">Report local civic problems, track progress, and help your community become safer, cleaner, and more connected.</p>
        <div className="hero-actions">
          <Link className="primary-link" to="/register">Create an account</Link>
          <Link className="secondary-link" to="/login">Sign in</Link>
        </div>
      </section>
      <footer className="site-footer">FixMyCity · Building better communities together</footer>
    </main>
  );
}

function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/dashboard" element={<DashboardPage />} />
      <Route path="/profile" element={<ProfilePage />} />
      <Route path="/notifications" element={<NotificationsPage />} />
      <Route path="/employee/issues" element={<EmployeeIssuesPage />} />
      <Route path="/department/issues" element={<DepartmentIssuesPage />} />
      <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
      <Route path="/issues/new" element={<ReportIssuePage />} />
      <Route path="/issues/mine" element={<MyIssuesPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
export default App;
