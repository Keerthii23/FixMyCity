import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage, register } from "../services/authService";

function RegisterPage() {
  const navigate = useNavigate();
  const { authenticate } = useAuth();
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      const response = await register({ fullName: fullName.trim(), email: email.trim(), password });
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
      <section className="auth-card" aria-labelledby="register-title">
        <Link className="brand auth-brand" to="/">FixMyCity</Link>
        <p className="eyebrow">Join your community</p>
        <h1 id="register-title" className="auth-title">Create your account</h1>
        <p className="auth-copy">Create a citizen account to report and track local civic issues.</p>
        <form className="auth-form" onSubmit={handleSubmit}>
          <label htmlFor="fullName">Full name</label>
          <input id="fullName" name="fullName" autoComplete="name" required maxLength={100}
            value={fullName} onChange={(event) => setFullName(event.target.value)} />
          <label htmlFor="registerEmail">Email address</label>
          <input id="registerEmail" name="email" type="email" autoComplete="email" required maxLength={254}
            value={email} onChange={(event) => setEmail(event.target.value)} />
          <label htmlFor="registerPassword">Password</label>
          <input id="registerPassword" name="password" type="password" autoComplete="new-password"
            required minLength={12} maxLength={72} value={password}
            onChange={(event) => setPassword(event.target.value)} />
          <p className="field-hint">Use at least 12 characters.</p>
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="primary-link auth-submit" type="submit" disabled={submitting}>
            {submitting ? "Creating account…" : "Create account"}
          </button>
        </form>
        <p className="auth-switch">Already registered? <Link to="/login">Sign in</Link></p>
      </section>
    </main>
  );
}

export default RegisterPage;
