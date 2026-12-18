function App() {
  return (
    <main className="app-shell">
      <header className="site-header">
        <a className="brand" href="/" aria-label="FixMyCity home">
          <span className="brand-mark" aria-hidden="true">F</span>
          <span>FixMyCity</span>
        </a>
        <span className="header-label">Civic issue reporting</span>
      </header>
      <section className="hero" aria-labelledby="hero-title">
        <p className="eyebrow">A better city starts with a report</p>
        <h1 id="hero-title">See an issue?<br /><span>Make it heard.</span></h1>
        <p className="hero-copy">
          Report local civic problems, track progress, and help your community
          become safer, cleaner, and more connected.
        </p>
        <div className="hero-actions">
          <a className="primary-link" href="/register">Create an account</a>
          <a className="secondary-link" href="/login">Sign in</a>
        </div>
      </section>
      <footer className="site-footer">FixMyCity · Building better communities together</footer>
    </main>
  );
}

export default App;
