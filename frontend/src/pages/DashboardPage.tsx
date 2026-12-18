import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

function DashboardPage() {
  const { user, signOut } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return (
    <main className="auth-shell">
      <section className="auth-card dashboard-card">
        <Link className="brand auth-brand" to="/">FixMyCity</Link>
        <p className="eyebrow">{user.role === "EMPLOYEE" ? "Employee workspace" : user.role === "DEPARTMENT_ADMIN" ? "Department workspace" : user.role === "SYSTEM_ADMIN" ? "Administration workspace" : "Citizen workspace"}</p>
        <h1 className="auth-title">Welcome, {user.fullName}</h1>
        <p className="auth-copy">You are signed in as {user.email}.</p>
        <p className="role-label">Account role: {user.role}</p>
        <div className="dashboard-actions">
          <Link className="primary-link" to="/issues/new">Report a civic issue</Link>
          <Link className="secondary-link" to="/issues/mine">View my reports</Link>
          <Link className="secondary-link" to="/profile">Edit profile</Link>
          <Link className="secondary-link" to="/notifications">Notifications</Link>
          {user.role === "EMPLOYEE" && <Link className="secondary-link" to="/employee/issues">My assigned issues</Link>}
          {user.role === "DEPARTMENT_ADMIN" && <Link className="secondary-link" to="/department/issues">Department issue queue</Link>}
          {(user.role === "SYSTEM_ADMIN" || user.role === "DEPARTMENT_ADMIN") && <Link className="secondary-link" to="/admin/dashboard">View admin dashboard</Link>}
        </div>
        <button className="secondary-link signout-button" type="button" onClick={signOut}>Sign out</button>
      </section>
    </main>
  );
}
export default DashboardPage;
