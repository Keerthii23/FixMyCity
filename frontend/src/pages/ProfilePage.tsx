import { useState, type FormEvent } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage, updateProfile } from "../services/authService";

function ProfilePage() {
  const { user, accessToken, updateUser } = useAuth();
  const [fullName, setFullName] = useState(user?.fullName ?? "");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [submitting, setSubmitting] = useState(false);

  if (!user || !accessToken) return <Navigate to="/login" replace />;
  const token = accessToken;

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const normalizedName = fullName.trim();
    setError("");
    setSuccess("");
    if (normalizedName.length < 2 || normalizedName.length > 100) {
      setError("Your name must contain between 2 and 100 characters.");
      return;
    }
    setSubmitting(true);
    try {
      const updatedUser = await updateProfile(token, normalizedName);
      updateUser(updatedUser);
      setFullName(updatedUser.fullName);
      setSuccess("Your profile has been updated.");
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-card" aria-labelledby="profile-title">
        <Link className="brand auth-brand" to="/dashboard">FixMyCity</Link>
        <p className="eyebrow">Account settings</p>
        <h1 id="profile-title" className="auth-title">Your profile</h1>
        <p className="auth-copy">Update the display name shown in your FixMyCity account.</p>
        <form className="auth-form" onSubmit={handleSubmit}>
          <label htmlFor="profileFullName">Full name</label>
          <input id="profileFullName" name="fullName" type="text" autoComplete="name"
            minLength={2} maxLength={100} required value={fullName}
            onChange={(event) => setFullName(event.target.value)} />
          <label htmlFor="profileEmail">Email address</label>
          <input id="profileEmail" type="email" value={user.email} readOnly />
          <p className="auth-copy">Your email address and account role cannot be changed here.</p>
          {error && <p className="form-error" role="alert">{error}</p>}
          {success && <p className="form-success" role="status">{success}</p>}
          <button className="primary-link auth-submit" type="submit" disabled={submitting}>
            {submitting ? "Saving…" : "Save changes"}
          </button>
        </form>
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}
export default ProfilePage;
