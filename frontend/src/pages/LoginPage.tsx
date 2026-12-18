import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage, login } from "../services/authService";

function LoginPage() {
  const navigate = useNavigate();
  const { authenticate } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      const response = await login({ email: email.trim(), password });
      authenticate(response);
      navigate("/dashboard");
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-card" aria-labelledby="login-title">
        <Link className="brand auth-brand" to="/">FixMyCity</Link>
        <p className="eyebrow">Welcome back</p>
        <h1 id="login-title" className="auth-title">Sign in</h1>
        <p className="auth-copy">Sign in to follow the civic issues you have reported.</p>
        <form className="auth-form" onSubmit={handleSubmit}>
          <label htmlFor="loginEmail">Email address</label>
          <input id="loginEmail" name="email" type="email" autoComplete="email" required
            value={email} onChange={(event) => setEmail(event.target.value)} />
          <label htmlFor="loginPassword">Password</label>
          <input id="loginPassword" name="password" type="password" autoComplete="current-password" required
            value={password} onChange={(event) => setPassword(event.target.value)} />
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="primary-link auth-submit" type="submit" disabled={submitting}>
            {submitting ? "Signing in…" : "Sign in"}
          </button>
        </form>
        <p className="auth-switch">New to FixMyCity? <Link to="/register">Create an account</Link></p>
      </section>
    </main>
  );
}

export default LoginPage;
