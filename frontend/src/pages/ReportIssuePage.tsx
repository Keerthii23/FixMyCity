import { useEffect, useState, type FormEvent } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { createIssue, getIssueCategories, type IssueCategory } from "../services/issueService";

function ReportIssuePage() {
  const { accessToken, user } = useAuth();
  const navigate = useNavigate();
  const [categories, setCategories] = useState<IssueCategory[]>([]);
  const [categoryId, setCategoryId] = useState("");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [latitude, setLatitude] = useState("");
  const [longitude, setLongitude] = useState("");
  const [address, setAddress] = useState("");
  const [landmark, setLandmark] = useState("");
  const [locationMessage, setLocationMessage] = useState("");
  const [loadingCategories, setLoadingCategories] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getIssueCategories()
      .then((items) => { if (active) setCategories(items); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoadingCategories(false); });
    return () => { active = false; };
  }, []);

  if (!user || !accessToken) return <Navigate to="/login" replace />;

  function useCurrentLocation() {
    setLocationMessage("");
    if (!navigator.geolocation) {
      setLocationMessage("Location is not available in this browser. Enter the details manually.");
      return;
    }
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        setLatitude(coords.latitude.toFixed(6));
        setLongitude(coords.longitude.toFixed(6));
        setLocationMessage("Coordinates captured. Add the street address below.");
      },
      () => setLocationMessage("Location permission was unavailable. You can enter the location manually."),
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 }
    );
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!accessToken) return;
    setError("");
    const hasLocation = Boolean(latitude || longitude || address.trim() || landmark.trim());
    if (hasLocation && (!latitude || !longitude || !address.trim())) {
      setError("Provide latitude, longitude, and address together, or leave the location section empty.");
      return;
    }
    const location = hasLocation ? {
      latitude: Number(latitude),
      longitude: Number(longitude),
      address: address.trim(),
      ...(landmark.trim() ? { landmark: landmark.trim() } : {})
    } : undefined;

    setSubmitting(true);
    try {
      await createIssue(accessToken, {
        title: title.trim(),
        description: description.trim(),
        categoryId: Number(categoryId),
        ...(location ? { location } : {})
      });
      navigate("/dashboard", { state: { notice: "Your civic issue has been submitted." } });
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-card report-card" aria-labelledby="report-title">
        <Link className="brand auth-brand" to="/dashboard">FixMyCity</Link>
        <p className="eyebrow">Make your community better</p>
        <h1 id="report-title" className="auth-title">Report a civic issue</h1>
        <p className="auth-copy">Describe the problem clearly. Your account will be attached to this report automatically.</p>
        <form className="auth-form" onSubmit={handleSubmit}>
          <label htmlFor="issueTitle">Issue title</label>
          <input id="issueTitle" required minLength={5} maxLength={120} value={title}
            onChange={(event) => setTitle(event.target.value)} placeholder="e.g. Broken street light" />
          <label htmlFor="issueCategory">Category</label>
          <select id="issueCategory" required value={categoryId} disabled={loadingCategories || categories.length === 0}
            onChange={(event) => setCategoryId(event.target.value)}>
            <option value="">Select a category</option>
            {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
          </select>
          <label htmlFor="issueDescription">Description</label>
          <textarea id="issueDescription" required minLength={10} maxLength={5000} rows={5}
            value={description} onChange={(event) => setDescription(event.target.value)}
            placeholder="Explain what happened and where the issue is located." />
          <fieldset className="location-fieldset">
            <legend>Issue location <span>(optional)</span></legend>
            <p className="field-hint">Adding a location helps the relevant civic team find the problem.</p>
            <button className="secondary-link location-button" type="button" onClick={useCurrentLocation}>Use my current location</button>
            {locationMessage && <p className="field-hint" role="status">{locationMessage}</p>}
            <div className="location-grid">
              <div><label htmlFor="latitude">Latitude</label><input id="latitude" type="number" min="-90" max="90" step="0.000001" value={latitude} onChange={(event) => setLatitude(event.target.value)} /></div>
              <div><label htmlFor="longitude">Longitude</label><input id="longitude" type="number" min="-180" max="180" step="0.000001" value={longitude} onChange={(event) => setLongitude(event.target.value)} /></div>
            </div>
            <label htmlFor="issueAddress">Street address</label>
            <input id="issueAddress" maxLength={255} value={address} onChange={(event) => setAddress(event.target.value)} placeholder="Street, area, city" />
            <label htmlFor="issueLandmark">Nearby landmark</label>
            <input id="issueLandmark" maxLength={120} value={landmark} onChange={(event) => setLandmark(event.target.value)} placeholder="e.g. Near the public library" />
          </fieldset>
          {loadingCategories && <p className="field-hint">Loading categories…</p>}
          {!loadingCategories && categories.length === 0 && <p className="field-hint">No issue categories are available right now.</p>}
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="primary-link auth-submit" type="submit" disabled={submitting || loadingCategories || categories.length === 0}>
            {submitting ? "Submitting report…" : "Submit issue"}
          </button>
        </form>
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}
export default ReportIssuePage;
