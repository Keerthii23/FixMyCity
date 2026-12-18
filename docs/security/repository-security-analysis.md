# Repository Security Analysis

The repository runs CodeQL for Java/Kotlin and JavaScript/TypeScript on pull requests and pushes to main, with a weekly scheduled scan. The analysis uses source extraction for this multi-project repository and uploads findings to GitHub code scanning.

Dependency Review is intentionally not enabled in CI yet because GitHub reports that the repository dependency graph is disabled. Enable the repository dependency graph in GitHub Settings > Code security and analysis before adding the Dependency Review action. The workflow is not allowed to fail every pull request on a repository-level prerequisite that has not been configured.

These workflows complement, rather than replace, application-level authorization tests, secret scanning, dependency updates, and manual security review.
